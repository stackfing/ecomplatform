package com.ops.core.job;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class JobServiceTest {
    private final JobRepository repository = mock(JobRepository.class);
    private final JobService service = new JobService(repository, new ObjectMapper(), mock(ApplicationEventPublisher.class));

    @Test
    void idempotencyUsesAtomicDatabaseInsert() {
        Job existing = new Job();
        existing.setType("FEED_SCAN");
        when(repository.findByIdempotencyKey("same")).thenReturn(Optional.of(existing));
        Job result = service.enqueue("FEED_SCAN", Map.of(), "same", 3);
        assertThat(result).isSameAs(existing);
        verify(repository).insertIdempotent(eq("FEED_SCAN"), eq("{}"), eq(3), eq("same"), isNull(), any(Instant.class));
        verify(repository, never()).save(any());
    }

    @Test
    void localModelJobsPassTargetModelToAtomicInsert() {
        Job stored = new Job();
        stored.setType(JobService.MODEL_GENERATE);
        stored.setTargetModel("codex");
        when(repository.findByIdempotencyKey("unique")).thenReturn(Optional.of(stored));
        Job job = service.enqueueModelJob(Map.of("contentItemId", 1), "unique", "codex");
        assertThat(job.getTargetModel()).isEqualTo("codex");
        verify(repository).insertIdempotent(eq(JobService.MODEL_GENERATE), contains("contentItemId"),
                eq(3), eq("unique"), eq("codex"), any(Instant.class));
    }

    @Test
    void staleClaimCannotFailAReassignedJob() {
        Job job = new Job();
        job.setStatus(JobStatus.RUNNING);
        job.setClaimToken("new-claim");
        when(repository.findLockedById(1L)).thenReturn(Optional.of(job));
        service.fail(1L, "old-claim", new RuntimeException("old worker"));
        assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
        assertThat(job.getLastError()).isNull();
    }
}
