package com.loveapp.couple.notification.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/** 기기 푸시 토큰 (Expo push token). 사용자당 여러 기기 허용, 토큰 자체가 unique. */
@Entity
@Table(name = "push_tokens")
public class PushToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String token;

    @Column(nullable = false)
    private String platform;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    protected PushToken() {}

    public PushToken(Long userId, String token, String platform) {
        this.userId = userId;
        this.token = token;
        this.platform = platform;
    }

    /** 같은 토큰이 다른 계정으로 로그인하면 소유자를 옮긴다. */
    public void reassign(Long userId, String platform) {
        this.userId = userId;
        this.platform = platform;
        this.updatedAt = OffsetDateTime.now();
    }

    public Long getUserId() { return userId; }
    public String getToken() { return token; }
    public String getPlatform() { return platform; }
}
