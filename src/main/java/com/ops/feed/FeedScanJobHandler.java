package com.ops.feed;

import com.ops.core.job.Job;
import com.ops.core.job.JobHandler;
import org.springframework.stereotype.Component;

@Component
public class FeedScanJobHandler implements JobHandler {
    public static final String TYPE = "FEED_SCAN";
    private final FeedService feedService;
    public FeedScanJobHandler(FeedService feedService) { this.feedService = feedService; }
    @Override public String jobType() { return TYPE; }
    @Override public void handle(Job job) { feedService.scanAll(); }
}
