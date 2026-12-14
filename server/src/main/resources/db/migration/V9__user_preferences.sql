-- 테마 개인 설정 (스펙 37장). 개인 전용 — couple 엔티티에 넣지 않는다.
CREATE TABLE user_preferences (
    user_id    BIGINT      PRIMARY KEY REFERENCES users(id),
    theme_id   VARCHAR(20) NOT NULL DEFAULT 'warm',
    revision   BIGINT      NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
