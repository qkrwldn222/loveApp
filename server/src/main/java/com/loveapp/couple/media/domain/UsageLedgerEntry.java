package com.loveapp.couple.media.domain;

import jakarta.persistence.*;

/** 멱등 사용량 원장. operation_id unique로 재시도 중복 차감을 막는다 (스펙 22.1). */
@Entity
@Table(name = "usage_ledger")
public class UsageLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String scope;

    @Column(name = "scope_id", nullable = false)
    private Long scopeId;

    @Column(nullable = false)
    private String month;

    @Column(name = "operation_id", nullable = false)
    private String operationId;

    @Column(name = "delta_bytes", nullable = false)
    private Long deltaBytes;

    @Column(nullable = false)
    private String kind;

    protected UsageLedgerEntry() {}

    public UsageLedgerEntry(String scope, Long scopeId, String month,
                            String operationId, Long deltaBytes, String kind) {
        this.scope = scope;
        this.scopeId = scopeId;
        this.month = month;
        this.operationId = operationId;
        this.deltaBytes = deltaBytes;
        this.kind = kind;
    }
}
