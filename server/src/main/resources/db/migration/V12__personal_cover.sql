-- 꾸미기 공유 범위 (사용자 방향 2026-09-16):
-- 커버는 기본 공유(couples.cover_asset_id)이고, 개인 오버라이드를 두면 내 화면에만 적용된다.
-- 내 화면 커버 = personal_cover가 있으면 그것, 없으면 공유 커버.
CREATE TABLE user_couple_settings (
    user_id                 BIGINT NOT NULL REFERENCES users(id),
    couple_id               BIGINT NOT NULL REFERENCES couples(id),
    personal_cover_asset_id BIGINT REFERENCES media_assets(id),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, couple_id)
);
