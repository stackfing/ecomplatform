# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Current state

The project now contains a Java 17 / Spring Boot 3.3.5 modular monolith with Maven, MySQL 8 migrations, Thymeleaf pages, and unit tests. `req.md` remains the Chinese-language product design; `README.md` documents implemented behavior and known integration gaps. Do not describe unimplemented later phases or unverified external integrations as working.

## Commands

- `mvn spring-boot:run` — run locally with MySQL configuration from `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
- `mvn test` — run unit tests; these do not require MySQL.
- `mvn -Dtest=ScoringServiceTest test` — run one test class.
- `mvn -Dtest=ScoringServiceTest#storesDimensionsAndSnapshot test` — run one test method.
- `mvn clean verify` — run the full verification lifecycle.
- `mvn clean package` — build the single executable jar.
- `java scripts/LiveSmokeTest.java <baseUrl> <username> <password-file> [webhook-secret-file]` — run authenticated live smoke tests; creates identifiable smoke-test records.

If `mvn` is not on PATH in this workspace, use `.tools/maven/apache-maven-3.9.9/bin/mvn.cmd`; `.tools` is intentionally gitignored.

Flyway owns schema changes in `src/main/resources/db/migration`; JPA uses `validate`, not automatic DDL.

## Hard technical constraints

- Build one modular Java monolith backed by one MySQL instance, deployed as a single jar.
- Do not add Redis, message brokers, Elasticsearch, n8n, a separate frontend project, or object storage. Java libraries, including server-side template rendering, are allowed.
- Use a MySQL `job` table plus Java thread pools for asynchronous work, with status, retries, and idempotency keys. Use in-application scheduling backed by MySQL configuration, process-local caching, and MySQL FULLTEXT/indexes.
- Store original creative files on the application server's local disk; MySQL stores metadata and paths. The design explicitly accepts single-machine capacity and backup limitations.
- External platforms such as Shopify, Meta, Google, Search Console, and WeChat are API integrations, not additional infrastructure components.

## Business boundaries

- Shopify serves English-speaking markets; its SEO keyword library, GEO question library, and site content are English.
- The only social-media channel in scope is WeChat Official Accounts, with Chinese content. This is a separate content line from Shopify, sharing only `modelhub` and `qc`.
- Advertising covers Meta and Google. Google is limited to standard Shopping and PMax; creative production is Meta-only.
- Every externally published item must pass `qc`. Personal/brand opinion pieces must use the user's own opinions and require user selection rather than automatic finalization.
- Rewrite content for each channel/account rather than publishing near-duplicates. Use only official platform APIs and permitted publishing workflows.

## Module architecture

Implemented packages live under `src/main/java/com/ops`: `core`, `shopify`, `seo`, `feed`, `qc`, `modelhub`, and the server-rendered `web` adapter. `creative`, `geo`, `media`, and full `analytics` remain later-phase work. Modules communicate through service interfaces and MySQL; a module must not directly modify another module's tables. Preserve these boundaries even though v1 remains a monolith.

- `core`: accounts/permissions, configuration, scheduling, the job queue, audit logs, and shared external-API concerns (rate limiting, retries, token refresh).
- `shopify`: Admin API and webhook synchronization for products, inventory, orders, and customers; owns the product master data.
- `seo`: keywords, page optimization, blog pipeline, site checks, and Search Console feedback.
- `geo`: AI-visibility sampling and citations, citation-friendly content, entity consistency, and `llms.txt` generation.
- `feed`: Google Merchant Center optimization and diagnostics; optimized product data can also feed Meta catalogs.
- `creative`: Meta asset metadata/workflow, performance ingestion, fatigue detection, and derivative-production tasks.
- `media`: channel-adapter interface with only a WeChat Official Accounts adapter initially.
- `analytics`: cross-channel reporting and recommendations by product, content, account, and creative.
- `qc`: AI-writing/human-quality checks, advertising/platform compliance, and duplicate detection; it is a mandatory publication gate.
- `modelhub`: dispatch of writing tasks to local execution clients, version collection, scoring, comparison, and selection. Models run on user machines, not inside the Java service.

## Cross-module workflows

### Model collaboration

`modelhub` is pull-based: local Codex/Antigravity clients authenticate, poll, and lock jobs; the server never connects inbound to those machines. Every claim returns a one-use `claimToken`; results must present it, and expired claims cannot overwrite reassigned work. Expired claims are released for retry. Each model returns a `content_variant` plus a `model_run` recording its model, prompt-template version, timing, cost, and status. Prompt templates are versioned so runs remain reproducible.

Scoring stores per-dimension results from automatic metrics and judge models: human/AI-writing quality, SEO, GEO citability, readability/factual risk, and compliance. Compliance failures are disqualified. For ordinary content, the highest-scoring eligible variant is finalized automatically; if all scores fall below the configurable threshold, rerun and notify instead. Break ties by human/AI-writing quality, then SEO, then lower cost. Preserve all versions, scoring snapshots, and selection reasons so the user can override or roll back. The UI needs a task board, side-by-side version comparison, and per-model scorecards.

### Publication and optimization loops

- SEO: keyword → target page → generated/optimized content → `qc` → human review → Shopify writeback → indexing/ranking feedback → further optimization.
- Feed: Shopify product sync → Merchant Center optimization/checks → issue list → fixes/writeback; Shopping/PMax performance is read-only input to `analytics`.
- Meta creative: ingest/tag/review → daily performance sync → fatigue alerts and derivative tasks.
- WeChat: topic → `modelhub` selection → HTML formatting → publishing according to account permissions → analytics feedback. Fully automatic publishing is limited to eligible verified enterprise/individual-business accounts; personal/unverified accounts only receive drafts for manual publication.

Every external API call requires rate limiting, retries, idempotency, and audit logging.

## Delivery scope

Implement phases in order; each must have an acceptable result, and later phases must not start early.

1. **MVP:** `core`, Shopify sync, SEO keywords/page production, Feed diagnostics, and basic `modelhub` pull/return/comparison/scoring. Complete the product → SEO/Feed optimization → model-generated selection → writeback → data-feedback chain.
2. `creative`, including Meta performance, fatigue, and derivative rules.
3. `geo` monitoring and content-improvement loop.
4. WeChat distribution and full `analytics` recommendations.
