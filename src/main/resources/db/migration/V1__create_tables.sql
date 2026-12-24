-- ---------- Students ----------

CREATE TABLE users (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    google_sub        VARCHAR(255) NOT NULL,
    email             VARCHAR(320) NOT NULL,
    full_name         VARCHAR(255),
    phone_e164        VARCHAR(16),
    phone_verified_at DATETIME(6),
    status            VARCHAR(20)  NOT NULL,
    created_at        DATETIME(6)  NOT NULL,
    CONSTRAINT uk_users_google_sub UNIQUE (google_sub),
    CONSTRAINT uk_users_phone_e164 UNIQUE (phone_e164),
    CONSTRAINT ck_users_status CHECK (status IN ('ONBOARDING', 'ACTIVE', 'BLOCKED'))
);

CREATE TABLE user_profiles (
    user_id           BIGINT       NOT NULL PRIMARY KEY,
    dob               DATE         NOT NULL,
    gender            VARCHAR(20)  NOT NULL,
    category          VARCHAR(20)  NOT NULL,
    state_code        VARCHAR(10)  NOT NULL,
    district          VARCHAR(100) NOT NULL,
    is_pwbd           BOOLEAN      NOT NULL DEFAULT FALSE,
    is_ex_serviceman  BOOLEAN      NOT NULL DEFAULT FALSE,
    updated_at        DATETIME(6)  NOT NULL,
    CONSTRAINT fk_user_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_user_profiles_gender CHECK (gender IN ('MALE', 'FEMALE', 'TRANSGENDER')),
    CONSTRAINT ck_user_profiles_category CHECK (category IN ('GEN', 'EWS', 'OBC_NCL', 'OBC_CL', 'SC', 'ST'))
);

CREATE TABLE user_qualifications (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    level         VARCHAR(20)  NOT NULL,
    discipline    VARCHAR(150),
    institution   VARCHAR(255),
    passing_year  INT,
    percentage    DECIMAL(5, 2),
    status        VARCHAR(20)  NOT NULL,
    CONSTRAINT fk_user_qualifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_user_qualifications_level CHECK (level IN ('10TH', '12TH', 'ITI', 'DIPLOMA', 'UG', 'PG', 'PHD')),
    CONSTRAINT ck_user_qualifications_percentage CHECK (percentage BETWEEN 0 AND 100),
    CONSTRAINT ck_user_qualifications_status CHECK (status IN ('PURSUING', 'COMPLETED'))
);
CREATE INDEX idx_user_qualifications_level_status ON user_qualifications (level, status);

-- Granting consent again adds a new row, so the history is kept.
CREATE TABLE consents (
    id              BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT      NOT NULL,
    purpose         VARCHAR(30) NOT NULL,
    notice_version  VARCHAR(20) NOT NULL,
    granted_at      DATETIME(6) NOT NULL,
    withdrawn_at    DATETIME(6),
    CONSTRAINT fk_consents_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_consents_purpose CHECK (purpose IN ('PROFILE', 'EMAIL_ALERTS', 'WHATSAPP_ALERTS'))
);
CREATE INDEX idx_consents_user_purpose ON consents (user_id, purpose);

-- ---------- Jobs ----------

CREATE TABLE admins (
    id     BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email  VARCHAR(320) NOT NULL,
    role   VARCHAR(20)  NOT NULL,
    CONSTRAINT uk_admins_email UNIQUE (email),
    CONSTRAINT ck_admins_role CHECK (role IN ('OWNER', 'EDITOR'))
);

-- Phase 2: notification files fetched from government sites.
CREATE TABLE source_documents (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    url         VARCHAR(2048) NOT NULL,
    file_hash   VARCHAR(64)   NOT NULL,
    extracted   JSON,
    status      VARCHAR(20)   NOT NULL,
    fetched_at  DATETIME(6)   NOT NULL,
    CONSTRAINT uk_source_documents_file_hash UNIQUE (file_hash),
    CONSTRAINT ck_source_documents_status CHECK (status IN ('FETCHED', 'EXTRACTED', 'APPROVED', 'REJECTED'))
);

CREATE TABLE jobs (
    id                    BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organisation          VARCHAR(255)  NOT NULL,
    advt_no               VARCHAR(100)  NOT NULL,
    title                 VARCHAR(255)  NOT NULL,
    apply_start           DATE,
    apply_end             DATE,
    exam_date             DATE,
    official_url          VARCHAR(2048) NOT NULL,
    notification_pdf_url  VARCHAR(2048),
    how_to_apply          TEXT,
    documents_required    TEXT,
    status                VARCHAR(20)   NOT NULL,
    source_document_id    BIGINT,
    created_by            BIGINT        NOT NULL,
    CONSTRAINT uk_jobs_organisation_advt_no UNIQUE (organisation, advt_no),
    CONSTRAINT fk_jobs_source_document FOREIGN KEY (source_document_id) REFERENCES source_documents (id),
    CONSTRAINT fk_jobs_created_by FOREIGN KEY (created_by) REFERENCES admins (id),
    CONSTRAINT ck_jobs_apply_dates CHECK (apply_end >= apply_start),
    CONSTRAINT ck_jobs_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED'))
);
CREATE INDEX idx_jobs_status_apply_end ON jobs (status, apply_end);

-- NULL state_code = all India. NULL pay fields = not stated.
CREATE TABLE job_posts (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    job_id          BIGINT       NOT NULL,
    post_name       VARCHAR(255) NOT NULL,
    vacancies       INT,
    min_age         INT,
    max_age         INT,
    age_as_on       DATE,
    gender_allowed  VARCHAR(20)  NOT NULL,
    state_code      VARCHAR(10),
    salary_min      INT,
    salary_max      INT,
    pay_level       VARCHAR(20),
    CONSTRAINT fk_job_posts_job FOREIGN KEY (job_id) REFERENCES jobs (id) ON DELETE CASCADE,
    CONSTRAINT ck_job_posts_vacancies CHECK (vacancies >= 0),
    CONSTRAINT ck_job_posts_age_range CHECK (max_age >= min_age),
    CONSTRAINT ck_job_posts_age_as_on CHECK ((min_age IS NULL AND max_age IS NULL) OR age_as_on IS NOT NULL),
    CONSTRAINT ck_job_posts_gender CHECK (gender_allowed IN ('ANY', 'MALE', 'FEMALE')),
    CONSTRAINT ck_job_posts_salary CHECK (salary_max >= salary_min)
);

-- A student needs to match any one row. NULL discipline = any.
CREATE TABLE post_qualifications (
    id              BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    post_id         BIGINT      NOT NULL,
    level           VARCHAR(20) NOT NULL,
    discipline      VARCHAR(150),
    min_percentage  DECIMAL(5, 2),
    CONSTRAINT fk_post_qualifications_post FOREIGN KEY (post_id) REFERENCES job_posts (id) ON DELETE CASCADE,
    CONSTRAINT ck_post_qualifications_level CHECK (level IN ('10TH', '12TH', 'ITI', 'DIPLOMA', 'UG', 'PG', 'PHD')),
    CONSTRAINT ck_post_qualifications_percentage CHECK (min_percentage BETWEEN 0 AND 100)
);

CREATE TABLE post_age_relaxations (
    post_id      BIGINT      NOT NULL,
    applies_to   VARCHAR(20) NOT NULL,
    extra_years  INT         NOT NULL,
    CONSTRAINT pk_post_age_relaxations PRIMARY KEY (post_id, applies_to),
    CONSTRAINT fk_post_age_relaxations_post FOREIGN KEY (post_id) REFERENCES job_posts (id) ON DELETE CASCADE,
    CONSTRAINT ck_post_age_relaxations_applies_to CHECK (applies_to IN ('OBC_NCL', 'SC', 'ST', 'PWBD', 'EX_SERVICEMAN')),
    CONSTRAINT ck_post_age_relaxations_years CHECK (extra_years > 0)
);

-- ANY = the fee applies to every category or gender. Amount is in rupees.
CREATE TABLE job_fees (
    job_id    BIGINT      NOT NULL,
    category  VARCHAR(20) NOT NULL,
    gender    VARCHAR(20) NOT NULL,
    amount    INT         NOT NULL,
    CONSTRAINT pk_job_fees PRIMARY KEY (job_id, category, gender),
    CONSTRAINT fk_job_fees_job FOREIGN KEY (job_id) REFERENCES jobs (id) ON DELETE CASCADE,
    CONSTRAINT ck_job_fees_category CHECK (category IN ('ANY', 'GEN', 'EWS', 'OBC_NCL', 'OBC_CL', 'SC', 'ST')),
    CONSTRAINT ck_job_fees_gender CHECK (gender IN ('ANY', 'MALE', 'FEMALE', 'TRANSGENDER')),
    CONSTRAINT ck_job_fees_amount CHECK (amount >= 0)
);

-- A row means the student applied.
CREATE TABLE user_jobs (
    user_id     BIGINT      NOT NULL,
    job_id      BIGINT      NOT NULL,
    applied_at  DATETIME(6) NOT NULL,
    CONSTRAINT pk_user_jobs PRIMARY KEY (user_id, job_id),
    CONSTRAINT fk_user_jobs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_jobs_job FOREIGN KEY (job_id) REFERENCES jobs (id)
);

-- ---------- Alerts ----------

CREATE TABLE message_templates (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    channel          VARCHAR(20)  NOT NULL,
    name             VARCHAR(100) NOT NULL,
    category         VARCHAR(20)  NOT NULL,
    approval_status  VARCHAR(20)  NOT NULL,
    body             TEXT         NOT NULL,
    CONSTRAINT uk_message_templates_channel_name UNIQUE (channel, name),
    CONSTRAINT ck_message_templates_channel CHECK (channel IN ('EMAIL', 'WHATSAPP')),
    CONSTRAINT ck_message_templates_category CHECK (category IN ('UTILITY', 'MARKETING')),
    CONSTRAINT ck_message_templates_approval CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE TABLE campaigns (
    id               BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    job_id           BIGINT      NOT NULL,
    created_by       BIGINT      NOT NULL,
    audience_filter  JSON,
    scheduled_at     DATETIME(6),
    status           VARCHAR(20) NOT NULL,
    CONSTRAINT fk_campaigns_job FOREIGN KEY (job_id) REFERENCES jobs (id),
    CONSTRAINT fk_campaigns_created_by FOREIGN KEY (created_by) REFERENCES admins (id),
    CONSTRAINT ck_campaigns_status CHECK (status IN ('DRAFT', 'QUEUED', 'SENDING', 'DONE', 'CANCELLED'))
);

-- The unique key stops the same alert going to a student twice.
CREATE TABLE notifications (
    id                   BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    campaign_id          BIGINT      NOT NULL,
    user_id              BIGINT      NOT NULL,
    template_id          BIGINT      NOT NULL,
    channel              VARCHAR(20) NOT NULL,
    status               VARCHAR(20) NOT NULL,
    provider_message_id  VARCHAR(255),
    error                TEXT,
    attempts             INT         NOT NULL DEFAULT 0,
    sent_at              DATETIME(6),
    CONSTRAINT uk_notifications_campaign_user_channel UNIQUE (campaign_id, user_id, channel),
    CONSTRAINT fk_notifications_campaign FOREIGN KEY (campaign_id) REFERENCES campaigns (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_template FOREIGN KEY (template_id) REFERENCES message_templates (id),
    CONSTRAINT ck_notifications_channel CHECK (channel IN ('EMAIL', 'WHATSAPP')),
    CONSTRAINT ck_notifications_status CHECK (status IN ('QUEUED', 'SENT', 'DELIVERED', 'READ', 'FAILED', 'SKIPPED'))
);
CREATE INDEX idx_notifications_status ON notifications (status);
CREATE INDEX idx_notifications_provider_message ON notifications (provider_message_id);

CREATE TABLE audit_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    admin_id    BIGINT       NOT NULL,
    action      VARCHAR(50)  NOT NULL,
    entity      VARCHAR(50)  NOT NULL,
    entity_id   BIGINT,
    created_at  DATETIME(6)  NOT NULL,
    CONSTRAINT fk_audit_logs_admin FOREIGN KEY (admin_id) REFERENCES admins (id)
);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity, entity_id);
