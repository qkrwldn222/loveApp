-- Phase 5: 상품 정책·구독·보상 (스펙 20~24)
-- 원칙: users.is_premium 단일 플래그 금지 — 결제자(subscriber)와 혜택 커플(beneficiary)을 분리한다 (스펙 20.2).

-- 정책 원본: 불변 버전 (스펙 24.1)
CREATE TABLE plan_policies (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(20) NOT NULL,             -- FREE / PREMIUM
    version      INT         NOT NULL,
    effective_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    limits_json  TEXT        NOT NULL,
    features_json TEXT       NOT NULL,
    CONSTRAINT uq_policy_version UNIQUE (code, version)
);

CREATE TABLE subscriptions (
    id                      BIGSERIAL PRIMARY KEY,
    subscriber_user_id      BIGINT      NOT NULL REFERENCES users(id),
    platform                VARCHAR(20) NOT NULL,          -- IOS / ANDROID / DEV
    original_transaction_id VARCHAR(100) NOT NULL,
    status                  VARCHAR(20) NOT NULL,          -- PENDING/ACTIVE/GRACE/ON_HOLD/EXPIRED/REVOKED
    valid_until             TIMESTAMPTZ NOT NULL,
    auto_renew              BOOLEAN     NOT NULL DEFAULT true,
    verified_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- 영수증 탈취·재귀속 차단: 거래는 한 계정에만 귀속 (스펙 21.1)
    CONSTRAINT uq_subscription_txn UNIQUE (platform, original_transaction_id)
);
CREATE INDEX idx_subscriptions_user ON subscriptions(subscriber_user_id, status);

-- 구독당 활성 커플 연결 1개 (스펙 24.1)
CREATE TABLE subscription_beneficiaries (
    id              BIGSERIAL PRIMARY KEY,
    subscription_id BIGINT      NOT NULL REFERENCES subscriptions(id),
    couple_id       BIGINT      NOT NULL REFERENCES couples(id),
    starts_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    ends_at         TIMESTAMPTZ
);
CREATE UNIQUE INDEX uq_beneficiary_active_sub
    ON subscription_beneficiaries(subscription_id) WHERE ends_at IS NULL;
CREATE INDEX idx_beneficiary_couple ON subscription_beneficiaries(couple_id);

CREATE TABLE purchase_intents (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users(id),
    couple_id  BIGINT      NOT NULL REFERENCES couples(id),
    product_id VARCHAR(60) NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'PENDING',   -- PENDING / COMPLETED / EXPIRED
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 스토어 서버 알림 멱등 처리 (스펙 21.1): event_id unique, 순서 역전 대비
CREATE TABLE billing_events (
    id           BIGSERIAL PRIMARY KEY,
    provider     VARCHAR(20)  NOT NULL,
    event_id     VARCHAR(120) NOT NULL UNIQUE,
    payload_json TEXT,
    received_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    processed_at TIMESTAMPTZ
);

-- 보상형 광고 (스펙 23.3): 세션·후보버전 귀속 일회성 intent
CREATE TABLE reward_intents (
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT      NOT NULL REFERENCES users(id),
    couple_id         BIGINT      NOT NULL REFERENCES couples(id),
    session_id        BIGINT      NOT NULL REFERENCES date_sessions(id),
    candidate_version INT         NOT NULL,
    state             VARCHAR(20) NOT NULL DEFAULT 'PENDING',  -- PENDING/GRANTED/CONSUMED/EXPIRED
    expires_at        TIMESTAMPTZ NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- 커플 두 명이 동시에 시청해도 세션 보상 1개 (스펙 23.3-4)
CREATE UNIQUE INDEX uq_reward_granted_session
    ON reward_intents(session_id) WHERE state IN ('GRANTED');

CREATE TABLE reward_transactions (
    id                      BIGSERIAL PRIMARY KEY,
    provider_transaction_id VARCHAR(120) NOT NULL UNIQUE,
    intent_id               BIGINT      NOT NULL REFERENCES reward_intents(id),
    granted_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    consumed_at             TIMESTAMPTZ
);

-- ── 정책 시드 (스펙 20.1 제안값 — 출시 전 검증 대상) ──────

INSERT INTO plan_policies (code, version, limits_json, features_json) VALUES
 ('FREE', 1,
  '{"storageLimitBytes":1000000000,"monthlyUploadLimitBytes":500000000,"photoMaxBytes":5000000,"rerollLimit":1,"batchPhotoLimit":10}',
  '{"adsDisabled":false,"photoOriginalAllowed":false,"videoEnabled":false}'),
 ('PREMIUM', 1,
  '{"storageLimitBytes":20000000000,"monthlyUploadLimitBytes":5000000000,"photoMaxBytes":25000000,"rerollLimit":4,"batchPhotoLimit":30}',
  '{"adsDisabled":true,"photoOriginalAllowed":true,"videoEnabled":false}');
