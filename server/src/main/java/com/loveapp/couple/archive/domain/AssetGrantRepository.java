package com.loveapp.couple.archive.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssetGrantRepository extends JpaRepository<AssetGrant, Long> {

    boolean existsByAssetIdAndArchiveIdAndRevokedAtIsNull(Long assetId, Long archiveId);

    @Modifying
    @Query("UPDATE AssetGrant g SET g.revokedAt = CURRENT_TIMESTAMP WHERE g.archiveId = :archiveId AND g.revokedAt IS NULL")
    void revokeAllByArchiveId(@Param("archiveId") Long archiveId);
}
