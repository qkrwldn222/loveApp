package com.loveapp.couple.user.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/** 개인 화면 설정 (스펙 37장). 상대에게 영향을 주지 않는다. */
@Entity
@Table(name = "user_preferences")
public class UserPreference {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "theme_id", nullable = false)
    private String themeId = "warm";

    @Column(nullable = false)
    private Long revision = 0L;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    protected UserPreference() {}

    public UserPreference(Long userId, String themeId) {
        this.userId = userId;
        this.themeId = themeId;
    }

    public String getThemeId() { return themeId; }
    public Long getRevision() { return revision; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    public void changeTheme(String themeId) {
        this.themeId = themeId;
        this.revision++;
        this.updatedAt = OffsetDateTime.now();
    }
}
