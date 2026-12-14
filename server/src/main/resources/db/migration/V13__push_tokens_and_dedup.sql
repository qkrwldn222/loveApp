-- 푸시 실구현 (2026-09-17)
-- 1) 기기 푸시 토큰: Expo push token (ExponentPushToken[...]) 사용자당 여러 기기 허용
CREATE TABLE push_tokens (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL REFERENCES users(id),
    token      VARCHAR(200) NOT NULL,
    platform   VARCHAR(10) NOT NULL,            -- IOS / ANDROID
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_push_token UNIQUE (token)
);
CREATE INDEX idx_push_tokens_user ON push_tokens (user_id);

-- 2) outbox 중복 발송 방지: 스케줄러 재실행/재시작에도 같은 알림을 두 번 넣지 않는다
ALTER TABLE notification_outbox ADD COLUMN dedup_key VARCHAR(120);
CREATE UNIQUE INDEX uq_outbox_dedup ON notification_outbox (dedup_key) WHERE dedup_key IS NOT NULL;
