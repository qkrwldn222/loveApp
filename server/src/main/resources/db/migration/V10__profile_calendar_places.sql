-- 기초 기능 다지기: 생일·커버·캘린더 약속·장소 평가 (사용자 방향 확정 2026-09-16)

-- 생일: 커플 간 공유되는 공개 정보 (D-day·만 나이 표시용)
ALTER TABLE user_profiles ADD COLUMN birthday DATE;

-- 홈 커버(배경) 사진 — 커플 공동 꾸미기 요소
ALTER TABLE couples ADD COLUMN cover_asset_id BIGINT REFERENCES media_assets(id);

-- 캘린더 약속: 등록 → 날짜가 지나면 '기록 남기기'로 Memory에 자연 전환
CREATE TABLE couple_events (
    id         BIGSERIAL PRIMARY KEY,
    couple_id  BIGINT       NOT NULL REFERENCES couples(id),
    title      VARCHAR(100) NOT NULL,
    event_on   DATE         NOT NULL,
    memo       VARCHAR(300),
    created_by BIGINT       NOT NULL REFERENCES users(id),
    memory_id  BIGINT REFERENCES memories(id),   -- 기록 완료 시 연결
    status     VARCHAR(20)  NOT NULL DEFAULT 'PLANNED',  -- PLANNED / RECORDED / CANCELLED
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_events_couple_date ON couple_events(couple_id, event_on);

-- 추억(다녀온 장소)에 대한 개인 평가 — 소감(개인 메모)과 함께 추천 학습에 반영
CREATE TABLE memory_ratings (
    memory_id BIGINT NOT NULL REFERENCES memories(id),
    user_id   BIGINT NOT NULL REFERENCES users(id),
    rating    INT    NOT NULL CHECK (rating BETWEEN 1 AND 5),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (memory_id, user_id)
);

-- 장소에 데이트 카테고리 매핑 저장 (검색 provider 분류 → 추천 카테고리)
ALTER TABLE places ADD COLUMN date_category VARCHAR(40);
