import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

/** Manual smoke test against a running local instance; credentials are read from a file. */
public class LiveSmokeTest {
    private static final HttpClient CLIENT = HttpClient.newBuilder().cookieHandler(new CookieManager())
            .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static String baseUrl;
    private static String csrf;

    public static void main(String[] args) throws Exception {
        if (args.length < 3 || args.length > 4) throw new IllegalArgumentException("Usage: LiveSmokeTest <baseUrl> <username> <password-file> [webhook-secret-file]");
        baseUrl = args[0].replaceAll("/$", "");
        String password = Files.readString(Path.of(args[2])).trim();
        login(args[1], password);
        long suffix = System.currentTimeMillis();
        if (args.length == 4) testWebhook(Files.readString(Path.of(args[3])).trim(), suffix);
        for (String page : new String[]{"/", "/products", "/seo", "/contents", "/contents?filter=review", "/contents?filter=products", "/feed", "/system", "/css/app.css"}) {
            expect(request("GET", page, null, true).statusCode() == 200, "Page failed: " + page);
        }

        HttpResponse<String> feedScan = request("POST", "/api/feed/scan", "", true);
        expect(feedScan.statusCode() == 200, "Feed scan could not be queued: " + feedScan.body());
        long feedJobId = numberField(feedScan.body(), "id");
        boolean feedCompleted = false;
        Pattern feedStatus = Pattern.compile("<td>" + feedJobId + "</td><td>FEED_SCAN</td>.*?<td>(?:<span[^>]*>)?COMPLETED(?:</span>)?</td>", Pattern.DOTALL);
        for (int i = 0; i < 40 && !feedCompleted; i++) {
            Thread.sleep(250);
            feedCompleted = feedStatus.matcher(request("GET", "/system", null, true).body()).find();
        }
        expect(feedCompleted, "Feed job did not complete");

        String model = "smoke-model-" + suffix;
        String contentJson = "{\"title\":" + json("Smoke Test " + suffix)
                + ",\"type\":\"BLOG\",\"targetKeyword\":\"smoke test\""
                + ",\"targetPage\":\"https://example.com/smoke\",\"models\":[" + json(model) + "]}";
        HttpResponse<String> created = request("POST", "/api/contents", contentJson, true);
        expect(created.statusCode() == 201, "Create content failed: " + created.statusCode() + " " + created.body());
        long contentId = numberField(created.body(), "id");

        String agentJson = "{\"name\":" + json("smoke-agent-" + suffix) + ",\"modelName\":" + json(model) + "}";
        HttpResponse<String> agent = request("POST", "/api/agents", agentJson, true);
        expect(agent.statusCode() == 200, "Register agent failed: " + agent.statusCode() + " " + agent.body());
        String token = stringField(agent.body(), "token");

        HttpResponse<String> claim = agentRequest("POST", "/api/agent/jobs/claim", token, null);
        expect(claim.statusCode() == 200, "Claim failed: " + claim.statusCode() + " " + claim.body());
        long jobId = numberField(claim.body(), "jobId");
        String claimToken = stringField(claim.body(), "claimToken");
        expect(claim.body().contains("Smoke Test"), "Prompt did not include topic");

        String body = "<h1>Smoke test</h1><p>A smoke test is a focused verification. According to the test report, 100% of the checks passed.</p>"
                + "<h2>Comparison</h2><table><tr><th>Check</th><th>Result</th></tr><tr><td>API</td><td>Pass</td></tr></table>"
                + "<h2>FAQ</h2><p>Is this persistent?</p><p>Yes, the result is stored in MySQL.</p>"
                + "<p><a href=\"https://example.com/smoke\">Read the smoke test guide</a>.</p>";
        String resultJson = "{\"claimToken\":" + json(claimToken) + ",\"body\":" + json(body)
                + ",\"durationMs\":1200,\"tokenCount\":250,\"cost\":0}";
        HttpResponse<String> result = agentRequest("POST", "/api/agent/jobs/" + jobId + "/result", token, resultJson);
        expect(result.statusCode() == 200, "Result failed: " + result.statusCode() + " " + result.body());
        HttpResponse<String> retry = agentRequest("POST", "/api/agent/jobs/" + jobId + "/result", token, resultJson);
        expect(retry.statusCode() == 200 && numberField(retry.body(), "id") == numberField(result.body(), "id"),
                "Idempotent result retry failed: " + retry.statusCode() + " " + retry.body());

        HttpResponse<String> detail = request("GET", "/api/contents/" + contentId, null, true);
        expect(detail.statusCode() == 200 && detail.body().contains("\"status\":\"FINALIZED\""),
                "Automatic finalization failed: " + detail.statusCode() + " " + detail.body());
        HttpResponse<String> approved = request("POST", "/api/contents/" + contentId + "/approve", "", true);
        expect(approved.statusCode() == 200 && approved.body().contains("\"status\":\"APPROVED\""),
                "Approval failed: " + approved.statusCode() + " " + approved.body());
        expect(request("GET", "/contents/" + contentId, null, true).statusCode() == 200, "Comparison page failed");
        expect(request("GET", "/system", null, true).statusCode() == 200, "Scorecard page failed");

        System.out.println("SMOKE TEST PASSED; contentId=" + contentId + "; jobId=" + jobId + "; feedJobId=" + feedJobId);
    }

    private static void testWebhook(String secret, long suffix) throws Exception {
        long shopifyId = 9000000000000000L + suffix;
        String title = "Smoke Product " + suffix;
        String payload = "{\"id\":" + shopifyId + ",\"title\":" + json(title)
                + ",\"body_html\":\"<p>Initial product description</p>\",\"status\":\"active\",\"vendor\":\"Smoke Brand\""
                + ",\"variants\":[{\"sku\":\"SMOKE-" + suffix + "\",\"price\":\"19.99\",\"inventory_quantity\":3,\"barcode\":\"1234567890123\"}]"
                + ",\"image\":{\"src\":\"https://example.com/product.jpg\"}}";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = Base64.getEncoder().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        HttpRequest.Builder invalid = HttpRequest.newBuilder(URI.create(baseUrl + "/api/webhooks/shopify/products"))
                .header("Content-Type", "application/json").header("X-Shopify-Hmac-Sha256", "invalid")
                .POST(HttpRequest.BodyPublishers.ofString(payload));
        expect(CLIENT.send(invalid.build(), HttpResponse.BodyHandlers.ofString()).statusCode() == 401, "Invalid webhook was accepted");
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/webhooks/shopify/products"))
                .header("Content-Type", "application/json").header("X-Shopify-Hmac-Sha256", signature)
                .POST(HttpRequest.BodyPublishers.ofString(payload));
        expect(CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode() == 200, "Valid webhook failed");
        expect(CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode() == 200, "Repeated webhook failed");
        HttpResponse<String> products = request("GET", "/api/products", null, true);
        expect(products.statusCode() == 200 && products.body().contains(title), "Webhook product was not persisted");
    }

    private static void login(String username, String password) throws Exception {
        HttpResponse<String> page = request("GET", "/login", null, false);
        expect(page.statusCode() == 200, "Login page unavailable");
        Matcher input = Pattern.compile("<input[^>]+name=\"_csrf\"[^>]*>").matcher(page.body());
        expect(input.find(), "CSRF input not found");
        Matcher value = Pattern.compile("value=\"([^\"]+)\"").matcher(input.group());
        expect(value.find(), "CSRF value not found");
        csrf = value.group(1);
        String form = "username=" + URLEncoder.encode(username, StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8)
                + "&_csrf=" + URLEncoder.encode(csrf, StandardCharsets.UTF_8);
        HttpResponse<String> response = request("POST", "/login", form, false, "application/x-www-form-urlencoded");
        expect(response.statusCode() == 200 && !response.uri().getPath().equals("/login"), "Login failed: " + response.uri());
        Matcher refreshedInput = Pattern.compile("<input[^>]+name=\"_csrf\"[^>]*>").matcher(response.body());
        expect(refreshedInput.find(), "Post-login CSRF input not found");
        Matcher refreshedValue = Pattern.compile("value=\"([^\"]+)\"").matcher(refreshedInput.group());
        expect(refreshedValue.find(), "Post-login CSRF value not found");
        csrf = refreshedValue.group(1);
    }

    private static HttpResponse<String> request(String method, String path, String body, boolean authenticated) throws Exception {
        return request(method, path, body, authenticated, "application/json");
    }

    private static HttpResponse<String> request(String method, String path, String body, boolean authenticated, String contentType) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(15));
        if (authenticated) builder.header("X-CSRF-TOKEN", csrf);
        if (body != null) builder.header("Content-Type", contentType);
        HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body);
        return CLIENT.send(builder.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> agentRequest(String method, String path, String token, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json");
        return CLIENT.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static long numberField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + field + "\":(\\d+)").matcher(json);
        expect(matcher.find(), "Missing numeric field " + field);
        return Long.parseLong(matcher.group(1));
    }

    private static String stringField(String json, String field) {
        Matcher matcher = Pattern.compile("\"" + field + "\":\"([^\"]+)\"").matcher(json);
        expect(matcher.find(), "Missing string field " + field);
        return matcher.group(1);
    }

    private static String json(String value) {
        StringBuilder result = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '\"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (c < 32) result.append(String.format("\\u%04x", (int) c));
                    else result.append(c);
                }
            }
        }
        return result.append('"').toString();
    }

    private static void expect(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
