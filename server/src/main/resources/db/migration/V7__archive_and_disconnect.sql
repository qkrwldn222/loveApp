-- Phase 4: 연결 종료와 Archive (스펙 5장, 22.4)
-- 물리적 대용량 복제 대신 불변 asset + 사용자별 접근 grant를 사용한다 (스펙 5.2).

CREATE TABLE archive_snapshots (
    id               BIGSERIAL PRIMARY KEY,
    source_couple_id BIGINT      NOT NULL REFERENCES couples(id),
    owner_user_id    BIGINT      NOT NULL REFERENCES users(id),
    title            VARCHAR(100) NOT NULL,          -- "OO와의 기록" 등 소유자 관점 제목
    started_on       DATE,
    ended_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',   -- ACTIVE / DELETED
    generated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- 같은 관계에 대해 사용자당 snapshot 1개
    CONSTRAINT uq_archive_per_user UNIQUE (source_couple_id, owner_user_id)
);
CREATE INDEX idx_archives_owner ON archive_snapshots(owner_user_id, status);

-- asset 접근 grant: 모든 grant가 해제되고 보존 사유가 없어야 객체를 삭제한다 (스펙 22.4)
CREATE TABLE asset_grants (
    id         BIGSERIAL PRIMARY KEY,
    asset_id   BIGINT      NOT NULL REFERENCES media_assets(id),
    archive_id BIGINT      NOT NULL REFERENCES archive_snapshots(id),
    granted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at TIMESTAMPTZ,
    CONSTRAINT uq_asset_grant UNIQUE (asset_id, archive_id)
);
CREATE INDEX idx_grants_archive ON asset_grants(archive_id);
