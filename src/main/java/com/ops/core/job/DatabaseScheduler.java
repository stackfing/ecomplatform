package com.ops.core.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Service
public class DatabaseScheduler {
    private final ScheduleConfigRepository repository;
    private final JobService jobService;

    public DatabaseScheduler(ScheduleConfigRepository repository, JobService jobService) {
        this.repository = repository;
        this.jobService = jobService;
    }

    @Scheduled(fixedDelay = 15000)
    @Transactional
    public void pollSchedules() {
        Instant now = Instant.now();
        for (ScheduleConfig schedule : repository.findAll()) {
            if (!schedule.isEnabled()) continue;
            CronExpression cron = CronExpression.parse(schedule.getCronExpression());
            if (schedule.getNextRunAt() == null) {
                schedule.setNextRunAt(cron.next(now.atZone(ZoneOffset.UTC)).toInstant());
                continue;
            }
            if (!schedule.getNextRunAt().isAfter(now)) {
                Instant due = schedule.getNextRunAt();
                jobService.enqueue(schedule.getTaskType(), Map.of("scheduledAt", due.toString()),
                        "schedule:" + schedule.getTaskType() + ":" + due, 3);
                schedule.setLastRunAt(due);
                schedule.setNextRunAt(cron.next(now.atZone(ZoneOffset.UTC)).toInstant());
            }
        }
    }

    public List<ScheduleConfig> all() { return repository.findAll(); }
}
