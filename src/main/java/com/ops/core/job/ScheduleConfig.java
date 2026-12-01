package com.ops.core.job;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "schedule_config", uniqueConstraints = @UniqueConstraint(name = "uk_schedule_type", columnNames = "task_type"))
public class ScheduleConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "task_type", nullable = false, length = 80)
    private String taskType;
    @Column(name = "cron_expression", nullable = false, length = 80)
    private String cronExpression;
    @Column(nullable = false)
    private boolean enabled = true;
    @Column(columnDefinition = "json")
    private String payload;
    @Column(name = "last_run_at")
    private Instant lastRunAt;
    @Column(name = "next_run_at")
    private Instant nextRunAt;

    public Long getId() { return id; }
    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }
    public String getCronExpression() { return cronExpression; }
    public void setCronExpression(String cronExpression) { this.cronExpression = cronExpression; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    public Instant getLastRunAt() { return lastRunAt; }
    public void setLastRunAt(Instant lastRunAt) { this.lastRunAt = lastRunAt; }
    public Instant getNextRunAt() { return nextRunAt; }
    public void setNextRunAt(Instant nextRunAt) { this.nextRunAt = nextRunAt; }
}
