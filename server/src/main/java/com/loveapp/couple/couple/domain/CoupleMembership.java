package com.loveapp.couple.couple.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "couple_memberships")
public class CoupleMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String role = "MEMBER";

    @Column(name = "joined_at", nullable = false, updatable = false, insertable = false)
    private OffsetDateTime joinedAt;

    @Column(name = "left_at")
    private OffsetDateTime leftAt;

    protected CoupleMembership() {}

    public CoupleMembership(Long coupleId, Long userId) {
        this.coupleId = coupleId;
        this.userId = userId;
    }

    public Long getCoupleId() { return coupleId; }
    public Long getUserId() { return userId; }
    public boolean isActive() { return leftAt == null; }

    public void leave(OffsetDateTime at) {
        this.leftAt = at;
    }
}
