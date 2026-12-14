package com.loveapp.couple.archive.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArchiveSnapshotRepository extends JpaRepository<ArchiveSnapshot, Long> {

    List<ArchiveSnapshot> findByOwnerUserIdAndStatusOrderByIdDesc(Long ownerUserId, String status);

    /** 항상 소유자 본인 조건으로만 — archive ID를 알아도 타인은 조회 불가 (스펙 13.1-5). */
    Optional<ArchiveSnapshot> findByIdAndOwnerUserIdAndStatus(Long id, Long ownerUserId, String status);
}
