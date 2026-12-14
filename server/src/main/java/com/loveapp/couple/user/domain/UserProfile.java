package com.loveapp.couple.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(nullable = false)
    private String timezone = "Asia/Seoul";

    @Column(nullable = false)
    private String locale = "ko-KR";

    private LocalDate birthday;

    @Column(name = "avatar_asset_id")
    private Long avatarAssetId;

    protected UserProfile() {}

    public UserProfile(Long userId, String displayName) {
        this.userId = userId;
        this.displayName = displayName;
    }

    public Long getUserId() { return userId; }
    public String getDisplayName() { return displayName; }
    public LocalDate getBirthday() { return birthday; }
    public Long getAvatarAssetId() { return avatarAssetId; }

    /** null 필드는 변경하지 않는다. */
    public void update(String displayName, LocalDate birthday, Long avatarAssetId) {
        if (displayName != null && !displayName.isBlank()) this.displayName = displayName.trim();
        if (birthday != null) this.birthday = birthday;
        if (avatarAssetId != null) this.avatarAssetId = avatarAssetId;
    }
}
