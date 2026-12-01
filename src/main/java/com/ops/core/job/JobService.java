package com.ops.core.job;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class JobService {
    public static final String MODEL_GENERATE = "MODEL_GENERATE";
    private static final Duration INTERNAL_LEASE = Duration.ofMinutes(30);
    private final JobRepository repository;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public JobService(JobRepository repository, ObjectMapper objectMapper, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Job enqueue(String type, Object payload, String idempotencyKey, int maxRetries) {
        return enqueueInternal(type, payload, idempotencyKey, maxRetries, null);
    }

    @Transactional
    public Job enqueueModelJob(Object payload, String idempotencyKey, String targetModel) {
        return enqueueInternal(MODEL_GENERATE, payload, idempotencyKey, 3, targetModel);
    }

    private Job enqueueInternal(String type, Object payload, String key, int maxRetries, String targetModel) {
        repository.insertIdempotent(type, toJson(payload), maxRetries, key, targetModel, Instant.now());
        return repository.findByIdempotencyKey(key).orElseThrow();
    }

    @Transactional
    public Optional<Job> claimNextInternalJob() {
        return repository.findNextInternalJobId(Instant.now()).map(id -> {
            Job job = get(id);
            job.setStatus(JobStatus.RUNNING);
            job.setStartedAt(Instant.now());
            job.setLeaseUntil(Instant.now().plus(INTERNAL_LEASE));
            job.setClaimToken(UUID.randomUUID().toString());
            job.incrementRetryCount();
            return job;
        });
    }

    @Transactional
    public Optional<Job> claimModelJob(String model, Long agentId, Duration lease) {
        return repository.findNextModelJobId(model, Instant.now()).map(id -> {
            Job job = get(id);
            job.setStatus(JobStatus.RUNNING);
            job.setAssignedAgentId(agentId);
            job.setLeaseUntil(Instant.now().plus(lease));
            job.setClaimToken(UUID.randomUUID().toString());
            job.setStartedAt(Instant.now());
            job.incrementRetryCount();
            return job;
        });
    }

    @Transactional
    public void complete(Long id, String claimToken) {
        Job job = getForUpdate(id);
        if (!validClaim(job, claimToken)) return;
        job.setStatus(JobStatus.COMPLETED);
        job.setCompletedAt(Instant.now());
        job.setLastError(null);
    }

    @Transactional
    public void completeModelJob(Long id, Long agentId, String claimToken) {
        Job job = getForUpdate(id);
        if (job.getStatus() == JobStatus.COMPLETED && job.getClaimToken().equals(claimToken)
                && agentId.equals(job.getAssignedAgentId())) return;
        if (!validClaim(job, claimToken) || !agentId.equals(job.getAssignedAgentId())) {
            throw new IllegalStateException("Job is not locked by this agent claim");
        }
        job.setStatus(JobStatus.COMPLETED);
        job.setCompletedAt(Instant.now());
        job.setLastError(null);
    }

    @Transactional
    public void fail(Long id, String claimToken, Throwable error) {
        Job job = getForUpdate(id);
        if (!validClaim(job, claimToken)) return;
        job.setLastError(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage());
        job.setLeaseUntil(null);
        if (job.getRetryCount() >= job.getMaxRetries()) {
            job.setStatus(JobStatus.FAILED);
            job.setCompletedAt(Instant.now());
            eventPublisher.publishEvent(new JobTerminalFailureEvent(job, job.getLastError()));
        } else {
            job.setStatus(JobStatus.PENDING);
            job.setClaimToken(null);
            job.setAssignedAgentId(null);
            job.setNextAttemptAt(Instant.now().plus(Duration.ofSeconds(Math.min(300, (long) Math.pow(2, job.getRetryCount())))));
        }
    }

    @Transactional
    public List<Job> recoverExpiredJobs(Instant now) {
        List<Job> recovered = repository.findByStatusAndLeaseUntilBefore(JobStatus.RUNNING, now);
        for (Job job : recovered) {
            job.setAssignedAgentId(null);
            job.setLeaseUntil(null);
            job.setClaimToken(null);
            job.setLastError("Execution lease expired");
            if (job.getRetryCount() >= job.getMaxRetries()) {
                job.setStatus(JobStatus.FAILED);
                job.setCompletedAt(now);
                eventPublisher.publishEvent(new JobTerminalFailureEvent(job, "Execution lease expired"));
            } else {
                job.setStatus(JobStatus.PENDING);
            }
        }
        return recovered;
    }

    public Job get(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Job not found: " + id));
    }

    @Transactional
    public Job getForUpdate(Long id) {
        return repository.findLockedById(id).orElseThrow(() -> new EntityNotFoundException("Job not found: " + id));
    }

    public List<Job> recentJobs() { return repository.findTop100ByOrderByCreatedAtDesc(); }
    public long runningCount() { return repository.countByStatus(JobStatus.RUNNING); }

    public <T> T payload(Job job, Class<T> type) {
        try {
            return objectMapper.readValue(job.getPayload(), type);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid job payload", e);
        }
    }

    private boolean validClaim(Job job, String claimToken) {
        return job.getStatus() == JobStatus.RUNNING && job.getClaimToken() != null && job.getClaimToken().equals(claimToken);
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Cannot serialize job payload", e);
        }
    }
}
