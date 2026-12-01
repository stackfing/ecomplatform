package com.ops.core.job;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {
    Optional<Job> findByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT j FROM Job j WHERE j.id = :id")
    Optional<Job> findLockedById(@Param("id") Long id);

    @Modifying
    @Query(value = "INSERT INTO job (type, payload, status, retry_count, max_retries, idempotency_key, target_model, next_attempt_at, created_at, version) " +
            "VALUES (:type, CAST(:payload AS JSON), 'PENDING', 0, :maxRetries, :key, :targetModel, :now, :now, 0) " +
            "ON DUPLICATE KEY UPDATE id = id", nativeQuery = true)
    int insertIdempotent(@Param("type") String type, @Param("payload") String payload,
                         @Param("maxRetries") int maxRetries, @Param("key") String key,
                         @Param("targetModel") String targetModel, @Param("now") Instant now);

    @Query(value = "SELECT id FROM job WHERE status = 'PENDING' AND type <> 'MODEL_GENERATE' " +
            "AND next_attempt_at <= :now ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED", nativeQuery = true)
    Optional<Long> findNextInternalJobId(@Param("now") Instant now);

    @Query(value = "SELECT id FROM job WHERE status = 'PENDING' AND type = 'MODEL_GENERATE' " +
            "AND target_model = :model AND next_attempt_at <= :now ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    Optional<Long> findNextModelJobId(@Param("model") String model, @Param("now") Instant now);

    List<Job> findTop100ByOrderByCreatedAtDesc();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Job> findByStatusAndLeaseUntilBefore(JobStatus status, Instant instant);
    long countByStatus(JobStatus status);
}
