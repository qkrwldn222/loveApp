package com.loveapp.couple.media.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/** 커플 단위 저장공간 원장. 판정식: used + reserved + requested <= limit (스펙 22.2). */
@Entity
@Table(name = "storage_quotas")
@IdClass(StorageQuota.Pk.class)
public class StorageQuota {

    @Id
    private String scope;

    @Id
    @Column(name = "scope_id")
    private Long scopeId;

    @Column(name = "used_bytes", nullable = false)
    private Long usedBytes = 0L;

    @Column(name = "reserved_bytes", nullable = false)
    private Long reservedBytes = 0L;

    @Column(nullable = false)
    private Long version = 0L;

    protected StorageQuota() {}

    public StorageQuota(String scope, Long scopeId) {
        this.scope = scope;
        this.scopeId = scopeId;
    }

    public Long getUsedBytes() { return usedBytes; }
    public Long getReservedBytes() { return reservedBytes; }

    public void reserve(long bytes) {
        this.reservedBytes += bytes;
        this.version++;
    }

    /** 확정: 예약 해제 + 실제 bytes 사용량 증가 (같은 트랜잭션, 스펙 22.2). */
    public void confirm(long reservedToRelease, long actualBytes) {
        this.reservedBytes = Math.max(0, this.reservedBytes - reservedToRelease);
        this.usedBytes += actualBytes;
        this.version++;
    }

    public void release(long bytes) {
        this.reservedBytes = Math.max(0, this.reservedBytes - bytes);
        this.version++;
    }

    public static class Pk implements Serializable {
        private String scope;
        private Long scopeId;

        public Pk() {}

        public Pk(String scope, Long scopeId) {
            this.scope = scope;
            this.scopeId = scopeId;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Pk pk)) return false;
            return Objects.equals(scope, pk.scope) && Objects.equals(scopeId, pk.scopeId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(scope, scopeId);
        }
    }
}
