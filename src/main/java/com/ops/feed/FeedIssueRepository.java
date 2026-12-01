package com.ops.feed;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeedIssueRepository extends JpaRepository<FeedIssue, Long> {
    List<FeedIssue> findByProductIdAndPlatformAndStatus(Long productId, String platform, String status);
    Optional<FeedIssue> findByProductIdAndPlatformAndIssueTypeAndStatus(Long productId, String platform, String issueType, String status);
    List<FeedIssue> findTop200ByStatusOrderByDetectedAtDesc(String status);
    long countByStatus(String status);
}
