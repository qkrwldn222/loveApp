package com.loveapp.couple.media.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {
    List<MediaAsset> findByIdInAndCoupleIdAndStatus(List<Long> ids, Long coupleId, String status);

    java.util.Optional<MediaAsset> findByStorageKey(String storageKey);
}
