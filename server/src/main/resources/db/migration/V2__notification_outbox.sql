-- Push는 outbox pattern으로 비동기화한다 (스펙 12.3).
-- 로컬에서는 실제 APNs/FCM 대신 이 테이블을 조회해 발송 내용을 검증한다 (TESTING.md).
-- payload에는 민감정보(답변 내용, 토큰, 초대코드)를 넣지 않는다 — 스펙 8장.

CREATE TABLE notification_outbox (
    id           BIGSERIAL PRIMARY KEY,
    recipient_id BIGINT      NOT NULL REFERENCES users(id),
    couple_id    BIGINT,
    type         VARCHAR(40) NOT NULL,          -- COUPLE_CONNECTED / SURVEY_REQUESTED / ...
    title        VARCHAR(100) NOT NULL,
    body         VARCHAR(200) NOT NULL,
    payload_json TEXT,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',   -- PENDING / SENT / FAILED
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at      TIMESTAMPTZ
);
CREATE INDEX idx_outbox_pending ON notification_outbox(status, created_at);
CREATE INDEX idx_outbox_recipient ON notification_outbox(recipient_id, created_at);
