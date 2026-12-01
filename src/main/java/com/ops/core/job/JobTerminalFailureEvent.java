package com.ops.core.job;

public record JobTerminalFailureEvent(Job job, String reason) {
}
