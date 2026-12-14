-- Phase 2: 미디어 업로드(예약→전송→검증→확정), quota 원장, Memory/장소/오늘의 한 장 (스펙 9장, 22장)

-- ── 미디어 ────────────────────────────────────────────────

CREATE TABLE media_assets (
    id           BIGSERIAL PRIMARY KEY,
    owner_id     BIGINT      NOT NULL REFERENCES users(id),
    couple_id    BIGINT      NOT NULL REFERENCES couples(id),
    storage_key  VARCHAR(255) NOT NULL UNIQUE,
    mime_type    VARCHAR(100) NOT NULL,
    size_bytes   BIGINT      NOT NULL,
    checksum     VARCHAR(64),
    status       VARCHAR(20) NOT NULL DEFAULT 'READY',      -- READY / DELETED
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_assets_couple ON media_assets(couple_id, created_at);

CREATE TABLE upload_intents (
    id             BIGSERIAL PRIMARY KEY,
    uploader_id    BIGINT      NOT NULL REFERENCES users(id),
    couple_id      BIGINT      NOT NULL REFERENCES couples(id),
    storage_key    VARCHAR(255) NOT NULL UNIQUE,
    content_type   VARCHAR(100) NOT NULL,
    expected_bytes BIGINT      NOT NULL,
    reserved_bytes BIGINT      NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'RESERVED', -- RESERVED / COMPLETED / CANCELLED / EXPIRED
    expires_at     TIMESTAMPTZ NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_upload_intents_couple ON upload_intents(couple_id, status);

-- 판정식 used + reserved + requested <= limit 을 위해 행 단위 잠금 대상 (스펙 22.2)
CREATE TABLE storage_quotas (
    scope      VARCHAR(20) NOT NULL,          -- COUPLE
    scope_id   BIGINT      NOT NULL,
    used_bytes     BIGINT  NOT NULL DEFAULT 0,
    reserved_bytes BIGINT  NOT NULL DEFAULT 0,
    version    BIGINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (scope, scope_id)
);

-- 월 업로드량·사용량 변화의 멱등 원장. operation_id unique로 재시도 중복 차감 방지 (스펙 22.1)
CREATE TABLE usage_ledger (
    id           BIGSERIAL PRIMARY KEY,
    scope        VARCHAR(20) NOT NULL,
    scope_id     BIGINT      NOT NULL,
    month        VARCHAR(7)  NOT NULL,        -- 'YYYY-MM' (UTC)
    operation_id VARCHAR(80) NOT NULL UNIQUE,
    delta_bytes  BIGINT      NOT NULL,
    kind         VARCHAR(20) NOT NULL,        -- UPLOAD / DELETE
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_ledger_month ON usage_ledger(scope, scope_id, month, kind);

-- ── 장소·Memory ───────────────────────────────────────────

CREATE TABLE places (
    id                BIGSERIAL PRIMARY KEY,
    provider          VARCHAR(20) NOT NULL DEFAULT 'MANUAL',  -- MANUAL / NAVER / KAKAO (adapter)
    provider_place_id VARCHAR(100),
    name              VARCHAR(100) NOT NULL,
    lat               DOUBLE PRECISION,
    lng               DOUBLE PRECISION,
    category          VARCHAR(50),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE memories (
    id           BIGSERIAL PRIMARY KEY,
    couple_id    BIGINT      NOT NULL REFERENCES couples(id),
    date_plan_id BIGINT,                                     -- Phase 3에서 FK 연결
    title        VARCHAR(100) NOT NULL,
    occurred_on  DATE        NOT NULL,
    caption      VARCHAR(500),                               -- 공동 캡션
    visibility   VARCHAR(20) NOT NULL DEFAULT 'COUPLE',
    status       VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',   -- PUBLISHED / DELETED
    created_by   BIGINT      NOT NULL REFERENCES users(id),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_memories_couple_date ON memories(couple_id, occurred_on);

CREATE TABLE memory_assets (
    memory_id BIGINT NOT NULL REFERENCES memories(id),
    asset_id  BIGINT NOT NULL REFERENCES media_assets(id),
    sequence  INT    NOT NULL DEFAULT 0,
    PRIMARY KEY (memory_id, asset_id)
);

CREATE TABLE memory_places (
    memory_id BIGINT NOT NULL REFERENCES memories(id),
    place_id  BIGINT NOT NULL REFERENCES places(id),
    sequence  INT    NOT NULL DEFAULT 0,
    PRIMARY KEY (memory_id, place_id)
);

-- 작성자별 개인 메모: visibility=PRIVATE이면 작성자 본인만 조회 (스펙 4.8)
CREATE TABLE memory_notes (
    id         BIGSERIAL PRIMARY KEY,
    memory_id  BIGINT      NOT NULL REFERENCES memories(id),
    author_id  BIGINT      NOT NULL REFERENCES users(id),
    body       VARCHAR(1000) NOT NULL,
    visibility VARCHAR(20) NOT NULL DEFAULT 'PRIVATE',       -- PRIVATE / COUPLE
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_memory_notes ON memory_notes(memory_id);

-- 오늘의 한 장: 하루에 한 장만 (스펙 4.10) — DB가 unique로 강제
CREATE TABLE daily_photos (
    couple_id BIGINT NOT NULL REFERENCES couples(id),
    photo_on  DATE   NOT NULL,
    asset_id  BIGINT NOT NULL REFERENCES media_assets(id),
    memory_id BIGINT REFERENCES memories(id),
    chosen_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (couple_id, photo_on)
);
