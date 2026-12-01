package com.ops.core.integration;

import com.ops.core.audit.AuditService;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;

@Component
public class ExternalApiExecutor {
    private final IntegrationProperties properties;
    private final AuditService auditService;
    private final Map<String, Long> nextAllowedAt = new ConcurrentHashMap<>();

    public ExternalApiExecutor(IntegrationProperties properties, AuditService auditService) {
        this.properties = properties;
        this.auditService = auditService;
    }

    public <T> T execute(String service, String operation, Supplier<T> call) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= properties.maxAttempts(); attempt++) {
            throttle(service);
            try {
                T result = call.get();
                auditService.record("system", "API_SUCCESS", service, operation, "attempt=" + attempt);
                return result;
            } catch (RuntimeException error) {
                last = error;
                if (!retryable(error) || attempt == properties.maxAttempts()) break;
                LockSupport.parkNanos(Math.min(5_000_000_000L, (1L << attempt) * 250_000_000L));
            }
        }
        auditService.record("system", "API_FAILURE", service, operation, last == null ? "unknown" : last.getMessage());
        throw last == null ? new IllegalStateException("External API failed") : last;
    }

    private boolean retryable(RuntimeException error) {
        if (error instanceof RestClientResponseException response) {
            return response.getStatusCode().value() == 429 || response.getStatusCode().is5xxServerError();
        }
        return !(error instanceof IllegalArgumentException);
    }

    private void throttle(String service) {
        long now = System.nanoTime();
        long allowed = nextAllowedAt.merge(service, now, (previous, ignored) -> previous);
        if (allowed > now) LockSupport.parkNanos(allowed - now);
        nextAllowedAt.put(service, Math.max(now, allowed) + properties.minIntervalMs() * 1_000_000L);
    }
}
