package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/** 오늘의 한 장 — (couple_id, photo_on) PK가 하루 한 장을 DB에서 강제한다 (스펙 4.10). */
@Entity
@Table(name = "daily_photos")
@IdClass(DailyPhoto.Pk.class)
public class DailyPhoto {

    @Id
    @Column(name = "couple_id")
    private Long coupleId;

    @Id
    @Column(name = "photo_on")
    private LocalDate photoOn;

    @Column(name = "asset_id", nullable = false)
    private Long assetId;

    @Column(name = "memory_id")
    private Long memoryId;

    @Column(name = "chosen_by", nullable = false)
    private Long chosenBy;

    protected DailyPhoto() {}

    public DailyPhoto(Long coupleId, LocalDate photoOn, Long assetId, Long memoryId, Long chosenBy) {
        this.coupleId = coupleId;
        this.photoOn = photoOn;
        this.assetId = assetId;
        this.memoryId = memoryId;
        this.chosenBy = chosenBy;
    }

    public void replace(Long assetId, Long memoryId, Long chosenBy) {
        this.assetId = assetId;
        this.memoryId = memoryId;
        this.chosenBy = chosenBy;
    }

    public static class Pk implements Serializable {
        private Long coupleId;
        private LocalDate photoOn;

        public Pk() {}

        public Pk(Long coupleId, LocalDate photoOn) {
            this.coupleId = coupleId;
            this.photoOn = photoOn;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Pk pk)) return false;
            return Objects.equals(coupleId, pk.coupleId) && Objects.equals(photoOn, pk.photoOn);
        }

        @Override
        public int hashCode() {
            return Objects.hash(coupleId, photoOn);
        }
    }
}
