package com.ops.core.job;

public interface JobHandler {
    String jobType();
    void handle(Job job);
}
