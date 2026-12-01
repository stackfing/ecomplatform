package com.ops.core.job;

import com.ops.core.audit.AuditService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class JobRecoveryScheduler {
    private final JobService jobService;
    private final AuditService auditService;
    public JobRecoveryScheduler(JobService jobService, AuditService auditService) {
        this.jobService = jobService;
        this.auditService = auditService;
    }
    @Scheduled(fixedDelay = 30000)
    public void recover() {
        List<Job> recovered = jobService.recoverExpiredJobs(Instant.now());
        if (!recovered.isEmpty()) auditService.record("system", "JOB_LEASES_RECOVERED", "job", null, "count=" + recovered.size());
    }
}
