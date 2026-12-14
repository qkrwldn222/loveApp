package com.loveapp.couple.adreward.domain;

import jakarta.persistence.*;

/** SSV 거래 기록 — provider_transaction_id unique로 이중 지급을 막는다 (스펙 23.3). */
@Entity
@Table(name = "reward_transactions")
public class RewardTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "provider_transaction_id", nullable = false)
    private String providerTransactionId;

    @Column(name = "intent_id", nullable = false)
    private Long intentId;

    protected RewardTransaction() {}

    public RewardTransaction(String providerTransactionId, Long intentId) {
        this.providerTransactionId = providerTransactionId;
        this.intentId = intentId;
    }
}
