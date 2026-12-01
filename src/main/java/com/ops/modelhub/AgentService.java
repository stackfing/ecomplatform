package com.ops.modelhub;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
public class AgentService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final AgentClientRepository repository;

    public AgentService(AgentClientRepository repository) { this.repository = repository; }

    @Transactional
    public AgentRegistrationResponse register(AgentRegistrationRequest request) {
        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        AgentClient client = new AgentClient();
        client.setName(request.name().trim());
        client.setModelName(request.modelName().trim());
        client.setTokenHash(hash(token));
        repository.save(client);
        return new AgentRegistrationResponse(client.getId(), client.getName(), client.getModelName(), token);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AgentClient authenticate(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        }
        AgentClient client = repository.findByTokenHashAndEnabledTrue(hash(authorization.substring(7).trim()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid agent token"));
        client.setLastHeartbeat(Instant.now());
        return client;
    }

    public List<AgentClient> all() { return repository.findAll(); }

    public static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
