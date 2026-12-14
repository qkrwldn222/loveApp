package com.loveapp.couple.billing.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/** 공동 혜택 연결 — 한 구독이 동시에 두 커플을 지원할 수 없다 (스펙 21.2). */
@Entity
@Table(name = "subscription_beneficiaries")
public class SubscriptionBeneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subscription_id", nullable = false)
    private Long subscriptionId;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "ends_at")
    private OffsetDateTime endsAt;

    protected SubscriptionBeneficiary() {}

    public SubscriptionBeneficiary(Long subscriptionId, Long coupleId) {
        this.subscriptionId = subscriptionId;
        this.coupleId = coupleId;
    }

    public Long getSubscriptionId() { return subscriptionId; }
    public Long getCoupleId() { return coupleId; }
    public boolean isActive() { return endsAt == null; }

    public void detach() {
        this.endsAt = OffsetDateTime.now();
    }
}
