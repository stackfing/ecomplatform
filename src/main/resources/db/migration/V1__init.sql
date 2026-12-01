CREATE TABLE product (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    shopify_id VARCHAR(40) NOT NULL,
    title VARCHAR(500) NOT NULL,
    description LONGTEXT,
    sku VARCHAR(120),
    price DECIMAL(14,2) NOT NULL DEFAULT 0,
    gross_margin DECIMAL(14,2),
    currency VARCHAR(8) NOT NULL DEFAULT 'USD',
    inventory INT NOT NULL DEFAULT 0,
    status VARCHAR(40) NOT NULL,
    brand VARCHAR(255),
    gtin VARCHAR(100),
    mpn VARCHAR(100),
    image_url VARCHAR(1000),
    seo_title VARCHAR(500),
    seo_description TEXT,
    feed_title VARCHAR(500),
    feed_description TEXT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_product_shopify_id UNIQUE (shopify_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(80) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(30) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT uk_account_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE agent_client (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    last_heartbeat DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_agent_token UNIQUE (token_hash),
    CONSTRAINT uk_agent_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE prompt_template (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    purpose VARCHAR(100) NOT NULL,
    version VARCHAR(40) NOT NULL,
    body TEXT NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT uk_prompt_purpose_version UNIQUE (purpose, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE content_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(500) NOT NULL,
    type VARCHAR(40) NOT NULL,
    target_keyword VARCHAR(500),
    target_page VARCHAR(1000),
    product_id BIGINT,
    prompt_template_id BIGINT NOT NULL,
    prompt_snapshot TEXT NOT NULL,
    requested_models JSON NOT NULL,
    generation_round INT NOT NULL DEFAULT 1,
    status VARCHAR(40) NOT NULL,
    selected_variant_id BIGINT,
    selection_reason TEXT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    approved_at DATETIME(6),
    published_at DATETIME(6),
    INDEX idx_content_status (status),
    CONSTRAINT fk_content_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT fk_content_prompt FOREIGN KEY (prompt_template_id) REFERENCES prompt_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE job (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version BIGINT NOT NULL DEFAULT 0,
    claim_token VARCHAR(36),
    type VARCHAR(80) NOT NULL,
    payload JSON NOT NULL,
    status VARCHAR(20) NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 3,
    idempotency_key VARCHAR(160) NOT NULL,
    target_model VARCHAR(100),
    assigned_agent_id BIGINT,
    lease_until DATETIME(6),
    next_attempt_at DATETIME(6) NOT NULL,
    last_error TEXT,
    created_at DATETIME(6) NOT NULL,
    started_at DATETIME(6),
    completed_at DATETIME(6),
    CONSTRAINT uk_job_idempotency UNIQUE (idempotency_key),
    INDEX idx_job_poll (status, type, next_attempt_at),
    INDEX idx_job_model_poll (status, type, target_model, next_attempt_at),
    INDEX idx_job_lease (status, type, lease_until),
    CONSTRAINT fk_job_agent FOREIGN KEY (assigned_agent_id) REFERENCES agent_client(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE content_variant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    content_item_id BIGINT NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    generation_round INT NOT NULL,
    body LONGTEXT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_variant_content_round (content_item_id, generation_round),
    CONSTRAINT fk_variant_content FOREIGN KEY (content_item_id) REFERENCES content_item(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE model_run (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    content_item_id BIGINT NOT NULL,
    generation_round INT NOT NULL,
    variant_id BIGINT NOT NULL,
    job_id BIGINT NOT NULL,
    agent_client_id BIGINT,
    model_name VARCHAR(100) NOT NULL,
    prompt_template_version VARCHAR(80) NOT NULL,
    input_hash VARCHAR(64) NOT NULL,
    duration_ms BIGINT NOT NULL,
    token_count BIGINT NOT NULL,
    cost DECIMAL(14,6) NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_model_run_job UNIQUE (job_id),
    INDEX idx_run_content (content_item_id),
    INDEX idx_run_variant (variant_id),
    CONSTRAINT fk_run_content FOREIGN KEY (content_item_id) REFERENCES content_item(id),
    CONSTRAINT fk_run_variant FOREIGN KEY (variant_id) REFERENCES content_variant(id),
    CONSTRAINT fk_run_job FOREIGN KEY (job_id) REFERENCES job(id),
    CONSTRAINT fk_run_agent FOREIGN KEY (agent_client_id) REFERENCES agent_client(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE evaluation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    variant_id BIGINT NOT NULL,
    evaluator_type VARCHAR(30) NOT NULL,
    evaluator_name VARCHAR(100) NOT NULL,
    human_score DOUBLE NOT NULL,
    seo_score DOUBLE NOT NULL,
    geo_score DOUBLE NOT NULL,
    readability_score DOUBLE NOT NULL,
    compliance_score DOUBLE NOT NULL,
    total_score DOUBLE NOT NULL,
    compliant TINYINT(1) NOT NULL,
    comments TEXT,
    score_snapshot JSON NOT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_evaluation_variant (variant_id, evaluator_type),
    CONSTRAINT fk_evaluation_variant FOREIGN KEY (variant_id) REFERENCES content_variant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE keyword (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    phrase VARCHAR(500) NOT NULL,
    target_page VARCHAR(1000),
    search_engine VARCHAR(40) NOT NULL,
    language VARCHAR(8) NOT NULL,
    status VARCHAR(30) NOT NULL,
    CONSTRAINT uk_keyword_page_engine UNIQUE (phrase(191), target_page(191), search_engine)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE keyword_rank (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    keyword_id BIGINT NOT NULL,
    search_engine VARCHAR(40) NOT NULL,
    checked_date DATE NOT NULL,
    rank_position INT,
    indexed TINYINT(1) NOT NULL,
    clicks BIGINT NOT NULL,
    impressions BIGINT NOT NULL,
    CONSTRAINT uk_rank_keyword_engine_date UNIQUE (keyword_id, search_engine, checked_date),
    CONSTRAINT fk_rank_keyword FOREIGN KEY (keyword_id) REFERENCES keyword(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE feed_issue (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    platform VARCHAR(30) NOT NULL,
    issue_type VARCHAR(80) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    detected_at DATETIME(6) NOT NULL,
    resolved_at DATETIME(6),
    INDEX idx_feed_status (status, detected_at),
    INDEX idx_feed_product_issue (product_id, platform, issue_type, status),
    CONSTRAINT fk_feed_product FOREIGN KEY (product_id) REFERENCES product(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE schedule_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_type VARCHAR(80) NOT NULL,
    cron_expression VARCHAR(80) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    payload JSON,
    last_run_at DATETIME(6),
    next_run_at DATETIME(6),
    CONSTRAINT uk_schedule_type UNIQUE (task_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    actor VARCHAR(100) NOT NULL,
    action VARCHAR(120) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(100),
    detail TEXT,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE qc_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    type VARCHAR(30) NOT NULL,
    phrase VARCHAR(300) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    message VARCHAR(500)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO prompt_template (purpose, version, body, enabled) VALUES
('ARTICLE', '1.0', 'Write original English content for an English-speaking market.\nTopic: {{topic}}\nTarget keywords: {{keyword}}\nTarget page for a contextual internal link: {{targetPage}}\nReturn clean HTML with one h1, descriptive h2 sections, a concise definition, a comparison table when useful, sourced factual claims, an FAQ, and natural language. Do not invent facts, sources, reviews, or credentials.', 1);

INSERT INTO schedule_config (task_type, cron_expression, enabled) VALUES
('SHOPIFY_SYNC', '0 0 * * * *', 0),
('FEED_SCAN', '0 0 2 * * *', 0);

INSERT INTO qc_rule (type, phrase, message) VALUES
('BANNED_WORD', '100% safe', 'Avoid absolute safety claims'),
('BANNED_WORD', 'guaranteed cure', 'Unsubstantiated medical claim'),
('BANNED_WORD', 'risk-free investment', 'Financial compliance risk'),
('BANNED_WORD', '<script', 'Executable markup is not allowed'),
('BANNED_WORD', 'javascript:', 'Executable links are not allowed'),
('BANNED_WORD', 'onerror=', 'Inline event handlers are not allowed'),
('BANNED_WORD', 'onload=', 'Inline event handlers are not allowed'),
('AI_PHRASE', 'as an ai language model', 'Remove model self-reference'),
('AI_PHRASE', 'in today''s fast-paced world', 'Replace the generic opening with specific information'),
('AI_PHRASE', 'delve into', 'Prefer direct, natural wording');
