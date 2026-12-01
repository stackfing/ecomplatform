package com.ops.modelhub;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ops.core.audit.AuditService;
import com.ops.core.job.Job;
import com.ops.core.job.JobService;
import com.ops.core.job.JobTerminalFailureEvent;
import com.ops.qc.QcResult;
import com.ops.qc.QcService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ModelhubService {
    private final ContentItemRepository contentRepository;
    private final ContentVariantRepository variantRepository;
    private final ModelRunRepository runRepository;
    private final EvaluationRepository evaluationRepository;
    private final PromptTemplateRepository promptRepository;
    private final AgentService agentService;
    private final JobService jobService;
    private final ScoringService scoringService;
    private final QcService qcService;
    private final AuditService auditService;
    private final ModelhubProperties properties;
    private final ObjectMapper objectMapper;

    public ModelhubService(ContentItemRepository contentRepository, ContentVariantRepository variantRepository,
                           ModelRunRepository runRepository, EvaluationRepository evaluationRepository,
                           PromptTemplateRepository promptRepository, AgentService agentService,
                           JobService jobService, ScoringService scoringService, QcService qcService,
                           AuditService auditService, ModelhubProperties properties, ObjectMapper objectMapper) {
        this.contentRepository = contentRepository;
        this.variantRepository = variantRepository;
        this.runRepository = runRepository;
        this.evaluationRepository = evaluationRepository;
        this.promptRepository = promptRepository;
        this.agentService = agentService;
        this.jobService = jobService;
        this.scoringService = scoringService;
        this.qcService = qcService;
        this.auditService = auditService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ContentItem create(CreateContentRequest request) {
        List<String> models = request.models() == null ? List.of() : request.models().stream()
                .map(String::trim).filter(model -> !model.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new)).stream().toList();
        if (models.isEmpty()) throw new IllegalArgumentException("At least one model is required");
        ContentType type = request.type() == null ? ContentType.BLOG : request.type();
        PromptTemplate prompt = request.promptTemplateId() == null
                ? promptRepository.findFirstByPurposeAndEnabledTrueOrderByVersionDesc("ARTICLE")
                        .orElseThrow(() -> new IllegalStateException("No enabled ARTICLE prompt template"))
                : promptRepository.findById(request.promptTemplateId())
                        .filter(PromptTemplate::isEnabled).orElseThrow(() -> new IllegalArgumentException("Prompt template is disabled or missing"));
        ContentItem content = new ContentItem();
        content.setTitle(request.title().trim());
        content.setType(type);
        content.setTargetKeyword(trimToNull(request.targetKeyword()));
        content.setTargetPage(trimToNull(request.targetPage()));
        content.setProductId(request.productId());
        content.setPromptTemplateId(prompt.getId());
        content.setPromptSnapshot(prompt.getBody());
        content.setRequestedModels(toJson(models));
        contentRepository.save(content);
        dispatchRound(content, models);
        auditService.record("admin", "CONTENT_CREATED", "content_item", content.getId().toString(), "models=" + models);
        return content;
    }

    public Optional<AgentJobView> claim(String authorization) {
        AgentClient agent = agentService.authenticate(authorization);
        Optional<Job> claimed = jobService.claimModelJob(agent.getModelName(), agent.getId(),
                Duration.ofMinutes(properties.leaseMinutes()));
        if (claimed.isEmpty()) return Optional.empty();
        Job job = claimed.get();
        ModelJobPayload payload = jobService.payload(job, ModelJobPayload.class);
        ContentItem content = get(payload.contentItemId());
        return Optional.of(new AgentJobView(job.getId(), job.getClaimToken(), content.getId(), content.getGenerationRound(),
                agent.getModelName(), content.getTitle(), content.getType().name(), content.getTargetKeyword(),
                content.getTargetPage(), renderPrompt(content), job.getLeaseUntil()));
    }

    @Transactional
    public ContentVariant submitResult(String authorization, Long jobId, ModelResultRequest request) {
        AgentClient agent = agentService.authenticate(authorization);
        Job job = jobService.getForUpdate(jobId);
        if (!JobService.MODEL_GENERATE.equals(job.getType()) || !agent.getId().equals(job.getAssignedAgentId())
                || !java.util.Objects.equals(job.getClaimToken(), request.claimToken())) {
            throw new IllegalStateException("Job is not assigned to this agent claim");
        }
        ModelJobPayload payload = jobService.payload(job, ModelJobPayload.class);
        ContentItem content = contentRepository.findLockedById(payload.contentItemId()).orElseThrow();
        // The first consistent read happens after both locks, so MySQL cannot use a pre-lock snapshot.
        Optional<ModelRun> previous = runRepository.findByJobId(jobId);
        if (previous.isPresent()) return variantRepository.findById(previous.get().getVariantId()).orElseThrow();
        if (job.getStatus() != com.ops.core.job.JobStatus.RUNNING) {
            throw new IllegalStateException("Job claim is no longer active");
        }
        if (content.getGenerationRound() != payload.generationRound()) {
            throw new IllegalStateException("Result belongs to an expired generation round");
        }
        ContentVariant variant = new ContentVariant();
        variant.setContentItemId(content.getId());
        variant.setModelName(agent.getModelName());
        variant.setGenerationRound(content.getGenerationRound());
        variant.setBody(request.body());
        variantRepository.save(variant);

        ModelRun run = new ModelRun();
        run.setContentItemId(content.getId());
        run.setGenerationRound(content.getGenerationRound());
        run.setVariantId(variant.getId());
        run.setJobId(jobId);
        run.setAgentClientId(agent.getId());
        run.setModelName(agent.getModelName());
        run.setPromptTemplateVersion(promptRepository.findById(content.getPromptTemplateId()).orElseThrow().getVersion());
        run.setInputHash(AgentService.hash(renderPrompt(content)));
        run.setDurationMs(request.durationMs());
        run.setTokenCount(request.tokenCount());
        run.setCost(request.cost() == null ? java.math.BigDecimal.ZERO : request.cost());
        runRepository.save(run);
        jobService.completeModelJob(jobId, agent.getId(), request.claimToken());

        Evaluation evaluation = scoringService.score(content, variant, variantRepository.findRecentlyPublishedBodies());
        evaluationRepository.save(evaluation);
        finalizeIfReady(content);
        auditService.record(agent.getName(), "MODEL_RESULT", "content_variant", variant.getId().toString(),
                "round=" + variant.getGenerationRound());
        return variant;
    }

    @Transactional
    public void selectVariant(Long contentId, Long variantId, String actor, String reason) {
        ContentItem content = contentRepository.findLockedById(contentId).orElseThrow();
        if (content.getStatus() == ContentStatus.PUBLISHING) throw new IllegalStateException("Cannot change the variant while publication is running");
        ContentVariant variant = getVariant(variantId);
        if (!variant.getContentItemId().equals(contentId)) throw new IllegalArgumentException("Variant belongs to another content item");
        Evaluation evaluation = evaluationRepository.findFirstByVariantIdAndEvaluatorTypeOrderByIdDesc(
                variantId, Evaluation.EvaluatorType.AUTOMATIC).orElseThrow(() -> new IllegalStateException("Variant has not been scored"));
        if (!evaluation.isCompliant()) throw new IllegalStateException("A compliance-failed variant cannot be selected");
        content.setSelectedVariantId(variantId);
        content.setStatus(ContentStatus.FINALIZED);
        content.setSelectionReason("Manual selection by " + actor + ": " + (reason == null ? "no reason supplied" : reason));
        auditService.record(actor, "CONTENT_MANUAL_SELECT", "content_item", contentId.toString(), "variant=" + variantId);
    }

    @Transactional
    public void approve(Long contentId, String actor) {
        ContentItem content = contentRepository.findLockedById(contentId).orElseThrow();
        if (content.getStatus() == ContentStatus.APPROVED) return;
        if (content.getStatus() != ContentStatus.FINALIZED) throw new IllegalStateException("Only finalized content can be approved");
        ContentVariant selected = selectedVariant(content);
        QcResult qc = qcService.inspect(selected.getBody(), variantRepository.findRecentlyPublishedBodies());
        if (!qc.compliant() || qc.duplicateRatio() >= 0.85) {
            throw new IllegalStateException("Selected content does not pass publication QC: " + String.join("; ", qc.findings()));
        }
        content.setStatus(ContentStatus.APPROVED);
        content.setApprovedAt(Instant.now());
        auditService.record(actor, "CONTENT_APPROVED", "content_item", contentId.toString(), "QC passed");
    }

    @Transactional
    public void beginPublication(Long contentId, Long variantId) {
        ContentItem content = contentRepository.findLockedById(contentId).orElseThrow();
        if (content.getStatus() != ContentStatus.APPROVED || !content.getSelectedVariantId().equals(variantId)) {
            throw new IllegalStateException("The approved variant must be selected before publication");
        }
        content.setStatus(ContentStatus.PUBLISHING);
    }

    @Transactional
    public void publicationFailed(Long contentId, Long variantId, String reason) {
        ContentItem content = contentRepository.findLockedById(contentId).orElseThrow();
        if (content.getStatus() == ContentStatus.PUBLISHING && content.getSelectedVariantId().equals(variantId)) {
            content.setStatus(ContentStatus.APPROVED);
            content.setSelectionReason("Publication failed and can be queued again: " + reason);
        }
    }

    @Transactional
    public void markPublished(Long contentId, Long variantId) {
        ContentItem content = get(contentId);
        if (content.getStatus() == ContentStatus.PUBLISHED && content.getSelectedVariantId().equals(variantId)) return;
        if (content.getStatus() != ContentStatus.PUBLISHING || !content.getSelectedVariantId().equals(variantId)) {
            throw new IllegalStateException("The publishing variant must still be selected before completion");
        }
        content.setStatus(ContentStatus.PUBLISHED);
        content.setPublishedAt(Instant.now());
        auditService.record("admin", "CONTENT_PUBLISHED", "content_item", contentId.toString(), null);
    }

    private void finalizeIfReady(ContentItem lockedContent) {
        List<String> models = models(lockedContent);
        long returned = runRepository.countDistinctByContentItemIdAndGenerationRound(lockedContent.getId(), lockedContent.getGenerationRound());
        if (returned < models.size()) return;
        lockedContent.setStatus(ContentStatus.SCORING);
        List<ContentVariant> variants = variantRepository.findByContentItemIdAndGenerationRound(
                lockedContent.getId(), lockedContent.getGenerationRound());
        List<ScoredVariant> scored = variants.stream().map(variant -> {
            Evaluation evaluation = evaluationRepository.findFirstByVariantIdAndEvaluatorTypeOrderByIdDesc(
                    variant.getId(), Evaluation.EvaluatorType.AUTOMATIC).orElseThrow();
            ModelRun run = runRepository.findByContentItemIdOrderByIdDesc(lockedContent.getId()).stream()
                    .filter(candidate -> candidate.getVariantId().equals(variant.getId())).findFirst().orElseThrow();
            return new ScoredVariant(variant, evaluation, run);
        }).toList();
        if (lockedContent.getType() == ContentType.BRAND_OPINION) {
            lockedContent.setStatus(ContentStatus.REVIEW_REQUIRED);
            lockedContent.setSelectionReason("Brand/opinion content requires user selection");
            return;
        }
        List<ScoredVariant> eligible = scored.stream().filter(item -> item.evaluation().isCompliant()).toList();
        Optional<ScoredVariant> winner = eligible.stream().max(Comparator
                .comparingDouble((ScoredVariant item) -> item.evaluation().getTotalScore())
                .thenComparingDouble(item -> item.evaluation().getHumanScore())
                .thenComparingDouble(item -> item.evaluation().getSeoScore())
                .thenComparing(Comparator.comparing((ScoredVariant item) -> item.run().getCost()).reversed()));
        if (winner.isPresent() && winner.get().evaluation().getTotalScore() >= properties.minimumScore()) {
            ScoredVariant selected = winner.get();
            lockedContent.setSelectedVariantId(selected.variant().getId());
            lockedContent.setStatus(ContentStatus.FINALIZED);
            lockedContent.setSelectionReason("Automatic highest score; round=" + lockedContent.getGenerationRound()
                    + "; evaluation=" + selected.evaluation().getId() + "; tie-break=human,SEO,cost");
            auditService.record("system", "CONTENT_AUTO_FINALIZED", "content_item", lockedContent.getId().toString(),
                    lockedContent.getSelectionReason());
            return;
        }
        if (lockedContent.getGenerationRound() < properties.maxAutomaticRounds()) {
            lockedContent.setGenerationRound(lockedContent.getGenerationRound() + 1);
            lockedContent.setStatus(ContentStatus.GENERATING);
            lockedContent.setSelectionReason("All versions were below threshold or non-compliant; automatic rerun");
            dispatchRound(lockedContent, models);
        } else {
            lockedContent.setStatus(ContentStatus.NEEDS_ATTENTION);
            lockedContent.setSelectionReason("No eligible version reached " + properties.minimumScore() + " after all automatic rounds");
            auditService.record("system", "CONTENT_NEEDS_ATTENTION", "content_item", lockedContent.getId().toString(),
                    lockedContent.getSelectionReason());
        }
    }

    private void dispatchRound(ContentItem content, List<String> models) {
        for (String model : models) {
            ModelJobPayload payload = new ModelJobPayload(content.getId(), content.getGenerationRound());
            jobService.enqueueModelJob(payload, "content:" + content.getId() + ":round:" + content.getGenerationRound() + ":model:" + model, model);
        }
    }

    private String renderPrompt(ContentItem content) {
        return content.getPromptSnapshot().replace("{{topic}}", nullToEmpty(content.getTitle()))
                .replace("{{keyword}}", nullToEmpty(content.getTargetKeyword()))
                .replace("{{targetPage}}", nullToEmpty(content.getTargetPage()));
    }

    public ContentDetail detail(Long id) {
        ContentItem content = get(id);
        List<ModelRun> runs = runRepository.findByContentItemIdOrderByIdDesc(id);
        Map<Long, ModelRun> byVariant = runs.stream().collect(Collectors.toMap(ModelRun::getVariantId, Function.identity(), (a, b) -> a));
        List<VariantScoreView> versions = variantRepository.findByContentItemIdOrderByIdDesc(id).stream().map(variant ->
                new VariantScoreView(variant, evaluationRepository.findFirstByVariantIdAndEvaluatorTypeOrderByIdDesc(
                        variant.getId(), Evaluation.EvaluatorType.AUTOMATIC).orElse(null), byVariant.get(variant.getId()))).toList();
        return new ContentDetail(content, versions);
    }

    public ContentItem get(Long id) { return contentRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Content not found: " + id)); }
    public ContentVariant getVariant(Long id) { return variantRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Variant not found: " + id)); }
    public ContentVariant selectedVariant(ContentItem content) {
        if (content.getSelectedVariantId() == null) throw new IllegalStateException("No variant has been finalized");
        return getVariant(content.getSelectedVariantId());
    }
    public List<ContentItem> recent() { return contentRepository.findTop100ByOrderByCreatedAtDesc(); }
    public List<PromptTemplate> prompts() { return promptRepository.findAll(); }
    public List<ModelScoreProjection> scorecard() { return runRepository.scorecard(); }
    public long count() { return contentRepository.count(); }
    public long countByTypes(Collection<ContentType> types) { return contentRepository.countByTypeIn(types); }
    public long countByStatuses(Collection<ContentStatus> statuses) { return contentRepository.countByStatusIn(statuses); }

    @EventListener
    @Transactional
    public void onTerminalFailure(JobTerminalFailureEvent event) {
        Job job = event.job();
        if (!JobService.MODEL_GENERATE.equals(job.getType())) return;
        ModelJobPayload payload = jobService.payload(job, ModelJobPayload.class);
        contentRepository.findLockedById(payload.contentItemId()).ifPresent(content -> {
            if (content.getGenerationRound() == payload.generationRound()
                    && (content.getStatus() == ContentStatus.GENERATING || content.getStatus() == ContentStatus.SCORING)) {
                content.setStatus(ContentStatus.NEEDS_ATTENTION);
                content.setSelectionReason("Model job " + job.getId() + " exhausted its execution leases");
            }
        });
    }

    private List<String> models(ContentItem content) {
        try {
            return objectMapper.readValue(content.getRequestedModels(), new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Invalid requested model list", e);
        }
    }
    private String toJson(Object value) {
        try { return objectMapper.writeValueAsString(value); }
        catch (JsonProcessingException e) { throw new IllegalArgumentException(e); }
    }
    private static String trimToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static String nullToEmpty(String value) { return value == null ? "" : value; }
    private record ModelJobPayload(Long contentItemId, int generationRound) {}
    private record ScoredVariant(ContentVariant variant, Evaluation evaluation, ModelRun run) {}
}
