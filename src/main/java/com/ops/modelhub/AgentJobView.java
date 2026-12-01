package com.ops.modelhub;

import java.time.Instant;

public record AgentJobView(long jobId, String claimToken, long contentItemId, int generationRound, String model,
                           String title, String type, String targetKeyword, String targetPage,
                           String prompt, Instant leaseUntil) {
}
