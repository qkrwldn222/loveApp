package com.loveapp.couple.archive.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/** 불변 asset에 대한 archive별 접근 grant (스펙 22.4). */
@Entity
@Table(name = "asset_grants")
public class AssetGrant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asset_id", nullable = false)
    private Long assetId;

    @Column(name = "archive_id", nullable = false)
    private Long archiveId;

    @Column(name = "revoked_at")
    private OffsetDateTime revokedAt;

    protected AssetGrant() {}

    public AssetGrant(Long assetId, Long archiveId) {
        this.assetId = assetId;
        this.archiveId = archiveId;
    }

    public void revoke() {
        this.revokedAt = OffsetDateTime.now();
    }
}
