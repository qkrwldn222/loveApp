-- OUR FILM 1단계 (스펙 28~29, 32): 사진 기반 자동 회고.
-- 원본을 수정하지 않고 EDL(edit decision list)로 장면 계획을 저장한다.
-- EDL에는 asset_id만 두고 signed URL은 영구 저장하지 않는다 (스펙 32.1).

CREATE TABLE film_projects (
    id               BIGSERIAL PRIMARY KEY,
    couple_id        BIGINT       NOT NULL REFERENCES couples(id),
    creator_id       BIGINT       NOT NULL REFERENCES users(id),
    title            VARCHAR(100) NOT NULL,
    current_revision INT          NOT NULL DEFAULT 1,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',   -- ACTIVE / DELETED
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_film_projects_couple ON film_projects(couple_id, created_at);

-- revision은 불변. 수정은 새 revision 추가로만 한다 (스펙 29.2 — 1.1 편집 대비).
CREATE TABLE film_revisions (
    id               BIGSERIAL PRIMARY KEY,
    project_id       BIGINT      NOT NULL REFERENCES film_projects(id),
    revision         INT         NOT NULL,
    edl_json         TEXT        NOT NULL,
    template_version VARCHAR(20) NOT NULL DEFAULT 'basic-v1',
    created_by       BIGINT      NOT NULL REFERENCES users(id),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_film_revision UNIQUE (project_id, revision)
);
