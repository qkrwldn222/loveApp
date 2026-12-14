package com.loveapp.couple.billing.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subscriber_user_id", nullable = false)
    private Long subscriberUserId;

    @Column(nullable = false)
    private String platform;

    @Column(name = "original_transaction_id", nullable = false)
    private String originalTransactionId;

    @Column(nullable = false)
    private String status;         // PENDING/ACTIVE/GRACE/ON_HOLD/EXPIRED/REVOKED

    @Column(name = "valid_until", nullable = false)
    private OffsetDateTime validUntil;

    @Column(name = "auto_renew", nullable = false)
    private Boolean autoRenew = true;

    @Column(name = "verified_at", nullable = false)
    private OffsetDateTime verifiedAt = OffsetDateTime.now();

    protected Subscription() {}

    public Subscription(Long subscriberUserId, String platform, String originalTransactionId,
                        String status, OffsetDateTime validUntil) {
        this.subscriberUserId = subscriberUserId;
        this.platform = platform;
        this.originalTransactionId = originalTransactionId;
        this.status = status;
        this.validUntil = validUntil;
    }

    public Long getId() { return id; }
    public Long getSubscriberUserId() { return subscriberUserId; }
    public String getPlatform() { return platform; }
    public String getStatus() { return status; }
    public OffsetDateTime getValidUntil() { return validUntil; }
    public Boolean getAutoRenew() { return autoRenew; }

    /** ACTIVE/GRACE + 유효기간 내 = 혜택 유지 (스펙 21.1 표). */
    public boolean benefitsActive(OffsetDateTime now) {
        return ("ACTIVE".equals(status) || "GRACE".equals(status)) && now.isBefore(validUntil);
    }

    public void refresh(String status, OffsetDateTime validUntil, boolean autoRenew) {
        this.status = status;
        this.validUntil = validUntil;
        this.autoRenew = autoRenew;
        this.verifiedAt = OffsetDateTime.now();
    }
}
