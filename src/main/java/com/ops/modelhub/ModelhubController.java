package com.ops.modelhub;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ModelhubController {
    private final ModelhubService modelhubService;
    private final AgentService agentService;

    public ModelhubController(ModelhubService modelhubService, AgentService agentService) {
        this.modelhubService = modelhubService;
        this.agentService = agentService;
    }

    @PostMapping("/contents")
    public ResponseEntity<ContentItem> create(@Valid @RequestBody CreateContentRequest request) {
        ContentItem content = modelhubService.create(request);
        return ResponseEntity.created(URI.create("/contents/" + content.getId())).body(content);
    }

    @GetMapping("/contents")
    public List<ContentItem> contents() { return modelhubService.recent(); }

    @GetMapping("/contents/{id}")
    public ContentDetail detail(@PathVariable Long id) { return modelhubService.detail(id); }

    @PostMapping("/contents/{id}/select")
    public ContentDetail select(@PathVariable Long id, @RequestParam Long variantId,
                                @RequestParam(required = false) String reason,
                                @AuthenticationPrincipal UserDetails user) {
        modelhubService.selectVariant(id, variantId, user.getUsername(), reason);
        return modelhubService.detail(id);
    }

    @PostMapping("/contents/{id}/approve")
    public ContentDetail approve(@PathVariable Long id, @AuthenticationPrincipal UserDetails user) {
        modelhubService.approve(id, user.getUsername());
        return modelhubService.detail(id);
    }

    @PostMapping("/agents")
    public AgentRegistrationResponse registerAgent(@Valid @RequestBody AgentRegistrationRequest request) {
        return agentService.register(request);
    }

    @GetMapping("/agents")
    public List<AgentView> agents() {
        return agentService.all().stream().map(agent -> new AgentView(agent.getId(), agent.getName(),
                agent.getModelName(), agent.isEnabled(), agent.getLastHeartbeat())).toList();
    }

    @GetMapping("/models/scorecard")
    public List<ModelScoreProjection> scorecard() { return modelhubService.scorecard(); }

    @PostMapping("/agent/jobs/claim")
    public ResponseEntity<AgentJobView> claim(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return modelhubService.claim(authorization).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/agent/jobs/{jobId}/result")
    public ContentVariant result(@RequestHeader(value = "Authorization", required = false) String authorization,
                                 @PathVariable Long jobId, @Valid @RequestBody ModelResultRequest request) {
        return modelhubService.submitResult(authorization, jobId, request);
    }

    public record AgentView(Long id, String name, String modelName, boolean enabled, java.time.Instant lastHeartbeat) {}
}
