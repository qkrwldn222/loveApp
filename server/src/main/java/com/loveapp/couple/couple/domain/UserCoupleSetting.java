package com.loveapp.couple.couple.domain;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;

/** 커플 공간에 대한 개인 꾸미기 설정 — 상대 화면에 영향을 주지 않는다. */
@Entity
@Table(name = "user_couple_settings")
@IdClass(UserCoupleSetting.Pk.class)
public class UserCoupleSetting {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "couple_id")
    private Long coupleId;

    @Column(name = "personal_cover_asset_id")
    private Long personalCoverAssetId;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    protected UserCoupleSetting() {}

    public UserCoupleSetting(Long userId, Long coupleId, Long personalCoverAssetId) {
        this.userId = userId;
        this.coupleId = coupleId;
        this.personalCoverAssetId = personalCoverAssetId;
    }

    public Long getPersonalCoverAssetId() { return personalCoverAssetId; }

    public void changeCover(Long assetId) {
        this.personalCoverAssetId = assetId;
        this.updatedAt = OffsetDateTime.now();
    }

    public static class Pk implements Serializable {
        private Long userId;
        private Long coupleId;

        public Pk() {}

        public Pk(Long userId, Long coupleId) {
            this.userId = userId;
            this.coupleId = coupleId;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Pk pk)) return false;
            return Objects.equals(userId, pk.userId) && Objects.equals(coupleId, pk.coupleId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, coupleId);
        }
    }
}
