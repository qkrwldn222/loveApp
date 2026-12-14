package com.loveapp.couple.media.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StorageQuotaRepository extends JpaRepository<StorageQuota, StorageQuota.Pk> {

    /** 커플 양쪽 동시 업로드를 직렬화하는 잠금 (스펙 22.2). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM StorageQuota q WHERE q.scope = :scope AND q.scopeId = :scopeId")
    Optional<StorageQuota> lockByScope(@Param("scope") String scope, @Param("scopeId") Long scopeId);

    /**
     * 행이 없으면 생성. ON CONFLICT DO NOTHING이라 동시 생성 경합에서도 예외가 없어
     * 트랜잭션이 rollback-only로 오염되지 않는다.
     */
    @org.springframework.data.jpa.repository.Modifying
    @Query(value = """
            INSERT INTO storage_quotas (scope, scope_id, used_bytes, reserved_bytes, version)
            VALUES (:scope, :scopeId, 0, 0, 0)
            ON CONFLICT (scope, scope_id) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(@Param("scope") String scope, @Param("scopeId") Long scopeId);
}
