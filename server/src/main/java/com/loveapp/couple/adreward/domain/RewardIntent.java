package com.loveapp.couple.adreward.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/** 보상형 광고 intent (스펙 23.3): 사용자·커플·세션·후보버전에 귀속된 일회성. */
@Entity
@Table(name = "reward_intents")
public class RewardIntent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "candidate_version", nullable = false)
    private Integer candidateVersion;

    @Column(nullable = false)
    private String state = "PENDING";   // PENDING/GRANTED/CONSUMED/EXPIRED

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    protected RewardIntent() {}

    public RewardIntent(Long userId, Long coupleId, Long sessionId, Integer candidateVersion,
                        OffsetDateTime expiresAt) {
        this.userId = userId;
        this.coupleId = coupleId;
        this.sessionId = sessionId;
        this.candidateVersion = candidateVersion;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getSessionId() { return sessionId; }
    public String getState() { return state; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }

    public boolean isPending() { return "PENDING".equals(state); }
    public boolean isGranted() { return "GRANTED".equals(state); }
    public boolean isExpired(OffsetDateTime now) { return now.isAfter(expiresAt); }

    public void grant() { this.state = "GRANTED"; }
    public void consume() { this.state = "CONSUMED"; }
    public void expire() { this.state = "EXPIRED"; }
}
