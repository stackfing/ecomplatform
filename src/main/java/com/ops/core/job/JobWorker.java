package com.ops.core.job;

import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class JobWorker {
    private final JobService jobService;
    private final TaskExecutor executor;
    private final Map<String, JobHandler> handlers;

    public JobWorker(JobService jobService, TaskExecutor jobExecutor, List<JobHandler> handlers) {
        this.jobService = jobService;
        this.executor = jobExecutor;
        this.handlers = handlers.stream().collect(Collectors.toMap(JobHandler::jobType, Function.identity()));
    }

    @Scheduled(fixedDelay = 1000)
    public void poll() {
        for (int i = 0; i < 20; i++) {
            var claimed = jobService.claimNextInternalJob();
            if (claimed.isEmpty()) return;
            Job job = claimed.get();
            try {
                executor.execute(() -> execute(job.getId(), job.getClaimToken()));
            } catch (RuntimeException rejection) {
                jobService.fail(job.getId(), job.getClaimToken(), rejection);
                return;
            }
        }
    }

    void execute(Long jobId, String claimToken) {
        Job job = jobService.get(jobId);
        if (job.getStatus() != JobStatus.RUNNING || !claimToken.equals(job.getClaimToken())) return;
        try {
            JobHandler handler = handlers.get(job.getType());
            if (handler == null) throw new IllegalStateException("No handler for job type " + job.getType());
            handler.handle(job);
            jobService.complete(jobId, claimToken);
        } catch (Exception error) {
            jobService.fail(jobId, claimToken, error);
        }
    }
}
