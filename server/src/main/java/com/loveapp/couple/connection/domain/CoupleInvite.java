package com.loveapp.couple.connection.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "couple_invites")
public class CoupleInvite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inviter_id", nullable = false)
    private Long inviterId;

    /** 원본 토큰은 저장하지 않는다. SHA-256 hex만 보관 (스펙 3.2). */
    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "short_code_hash", nullable = false)
    private String shortCodeHash;

    @Column(nullable = false)
    private String status = "PENDING";

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "accepted_by")
    private Long acceptedBy;

    @Column(name = "accepted_at")
    private OffsetDateTime acceptedAt;

    protected CoupleInvite() {}

    public CoupleInvite(Long inviterId, String tokenHash, String shortCodeHash, OffsetDateTime expiresAt) {
        this.inviterId = inviterId;
        this.tokenHash = tokenHash;
        this.shortCodeHash = shortCodeHash;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public Long getInviterId() { return inviterId; }
    public String getStatus() { return status; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }

    public boolean isPending() { return "PENDING".equals(status); }

    public boolean isExpired(OffsetDateTime now) {
        return now.isAfter(expiresAt);
    }

    public void accept(Long userId, OffsetDateTime now) {
        this.status = "ACCEPTED";
        this.acceptedBy = userId;
        this.acceptedAt = now;
    }

    public void cancel() {
        this.status = "CANCELLED";
    }

    public void expire() {
        this.status = "EXPIRED";
    }
}
