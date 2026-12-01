package com.ops.core.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {
    private final AuditLogRepository repository;
    public AuditService(AuditLogRepository repository) { this.repository = repository; }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String actor, String action, String entityType, String entityId, String detail) {
        repository.save(new AuditLog(actor, action, entityType, entityId, detail));
    }
    public List<AuditLog> recent() { return repository.findTop100ByOrderByCreatedAtDesc(); }
}
