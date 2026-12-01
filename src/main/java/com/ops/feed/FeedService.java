package com.ops.feed;

import com.ops.core.job.Job;
import com.ops.core.job.JobService;
import com.ops.shopify.Product;
import com.ops.shopify.ProductService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FeedService {
    private final FeedIssueRepository repository;
    private final ProductService productService;
    private final JobService jobService;

    public FeedService(FeedIssueRepository repository, ProductService productService, JobService jobService) {
        this.repository = repository;
        this.productService = productService;
        this.jobService = jobService;
    }

    public Job requestScan() {
        return jobService.enqueue(FeedScanJobHandler.TYPE, java.util.Map.of(), "manual:feed-scan:" + System.currentTimeMillis(), 3);
    }

    @Transactional
    public int scanAll() {
        int issueCount = 0;
        for (Product product : productService.all()) {
            List<FeedProblem> problems = FeedDiagnostics.inspect(product);
            Set<String> currentTypes = problems.stream().map(FeedProblem::type).collect(Collectors.toSet());
            for (FeedProblem problem : problems) {
                FeedIssue issue = repository.findByProductIdAndPlatformAndIssueTypeAndStatus(
                        product.getId(), "GOOGLE", problem.type(), "OPEN").orElseGet(FeedIssue::new);
                issue.setProductId(product.getId());
                issue.setPlatform("GOOGLE");
                issue.setIssueType(problem.type());
                issue.setSeverity(problem.severity());
                issue.setMessage(problem.message());
                issue.setStatus("OPEN");
                issue.setResolvedAt(null);
                repository.save(issue);
                issueCount++;
            }
            for (FeedIssue previous : repository.findByProductIdAndPlatformAndStatus(product.getId(), "GOOGLE", "OPEN")) {
                if (!currentTypes.contains(previous.getIssueType())) {
                    previous.setStatus("RESOLVED");
                    previous.setResolvedAt(Instant.now());
                }
            }
        }
        return issueCount;
    }

    @Transactional
    public void optimizeProduct(Long productId) {
        Product product = productService.get(productId);
        productService.optimizeFeedData(productId, FeedDiagnostics.optimizedTitle(product), product.getDescription());
    }

    @Transactional
    public void resolve(Long issueId) {
        FeedIssue issue = repository.findById(issueId).orElseThrow(() -> new EntityNotFoundException("Feed issue not found"));
        issue.setStatus("RESOLVED");
        issue.setResolvedAt(Instant.now());
    }

    public List<FeedIssue> openIssues() { return repository.findTop200ByStatusOrderByDetectedAtDesc("OPEN"); }
    public long openCount() { return repository.countByStatus("OPEN"); }
}
