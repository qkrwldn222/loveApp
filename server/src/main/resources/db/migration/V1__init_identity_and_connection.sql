-- Phase 1: 사용자·기기·커플·연결 (스펙 9장)
-- 규칙: 사용자별 활성 membership 최대 1개, 커플별 활성 membership 정확히 2개(애플리케이션+부분 제약),
--       초대는 token_hash만 저장, 24h 만료, 1회 사용.

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',       -- ACTIVE / DELETED
    email           VARCHAR(320),
    auth_provider   VARCHAR(20)  NOT NULL,                        -- APPLE / GOOGLE / EMAIL / DEV
    provider_subject VARCHAR(255),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_provider UNIQUE (auth_provider, provider_subject)
);

CREATE TABLE user_profiles (
    user_id         BIGINT PRIMARY KEY REFERENCES users(id),
    display_name    VARCHAR(50) NOT NULL,
    avatar_asset_id BIGINT,
    timezone        VARCHAR(50) NOT NULL DEFAULT 'Asia/Seoul',
    locale          VARCHAR(10) NOT NULL DEFAULT 'ko-KR',
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE devices (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES users(id),
    platform     VARCHAR(10) NOT NULL,                            -- IOS / ANDROID
    push_token   VARCHAR(512),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_devices_user ON devices(user_id);

CREATE TABLE couples (
    id         BIGSERIAL PRIMARY KEY,
    status     VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',             -- ACTIVE / ENDED
    started_on DATE,
    ended_at   TIMESTAMPTZ,
    name       VARCHAR(50),
    version    BIGINT      NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE couple_memberships (
    id        BIGSERIAL PRIMARY KEY,
    couple_id BIGINT      NOT NULL REFERENCES couples(id),
    user_id   BIGINT      NOT NULL REFERENCES users(id),
    role      VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    joined_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    left_at   TIMESTAMPTZ
);
-- 스펙 9.2: 사용자별 left_at IS NULL인 membership은 최대 1개
CREATE UNIQUE INDEX uq_membership_active_user
    ON couple_memberships(user_id) WHERE left_at IS NULL;
CREATE INDEX idx_membership_couple ON couple_memberships(couple_id);

CREATE TABLE couple_invites (
    id              BIGSERIAL PRIMARY KEY,
    inviter_id      BIGINT       NOT NULL REFERENCES users(id),
    token_hash      VARCHAR(64)  NOT NULL,                        -- SHA-256 hex; 원본 토큰 저장 금지
    short_code_hash VARCHAR(64)  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',      -- PENDING / ACCEPTED / CANCELLED / EXPIRED
    expires_at      TIMESTAMPTZ  NOT NULL,
    accepted_by     BIGINT REFERENCES users(id),
    accepted_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_invite_token_hash ON couple_invites(token_hash);
CREATE INDEX idx_invite_code_hash ON couple_invites(short_code_hash);
-- 초대자별 유효(PENDING) 초대 1개: 새 초대 발급 시 기존 폐기(애플리케이션)를 DB에서도 보강
CREATE UNIQUE INDEX uq_invite_pending_inviter
    ON couple_invites(inviter_id) WHERE status = 'PENDING';

CREATE TABLE blocks (
    blocker_id BIGINT      NOT NULL REFERENCES users(id),
    blocked_id BIGINT      NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (blocker_id, blocked_id)
);

CREATE TABLE anniversaries (
    id              BIGSERIAL PRIMARY KEY,
    couple_id       BIGINT      NOT NULL REFERENCES couples(id),
    title           VARCHAR(100) NOT NULL,
    date            DATE        NOT NULL,
    recurrence_type VARCHAR(20) NOT NULL DEFAULT 'NONE',          -- NONE / YEARLY
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_anniversaries_couple ON anniversaries(couple_id);

CREATE TABLE audit_events (
    id          BIGSERIAL PRIMARY KEY,
    actor_id    BIGINT,
    couple_id   BIGINT,
    action      VARCHAR(60) NOT NULL,
    target_type VARCHAR(40),
    target_id   BIGINT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_couple ON audit_events(couple_id, occurred_at);
