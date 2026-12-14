package com.loveapp.couple.memory.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemoryAssetRepository extends JpaRepository<MemoryAsset, MemoryAsset.Pk> {

    @Modifying
    @Query("DELETE FROM MemoryAsset a WHERE a.memoryId = :memoryId")
    void deleteByMemoryId(@Param("memoryId") Long memoryId);

    /**
     * 이 memory에만 속한 고아 asset — 다른 PUBLISHED memory도, 오늘의 한 장도
     * 참조하지 않는 asset만 골라낸다 (삭제 시 quota 회복 대상).
     */
    @Query(value = """
            SELECT ma.asset_id FROM memory_assets ma
             WHERE ma.memory_id = :memoryId
               AND NOT EXISTS (SELECT 1 FROM memory_assets o
                                 JOIN memories m ON m.id = o.memory_id AND m.status = 'PUBLISHED'
                                WHERE o.asset_id = ma.asset_id AND o.memory_id <> :memoryId)
               AND NOT EXISTS (SELECT 1 FROM daily_photos d WHERE d.asset_id = ma.asset_id)
            """, nativeQuery = true)
    java.util.List<Long> findOrphanAssetIds(@Param("memoryId") Long memoryId);
}
