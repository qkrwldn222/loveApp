package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.Objects;

/** 다녀온 곳에 대한 개인 평가 (1~5) — 비공개, 추천 학습 전용. */
@Entity
@Table(name = "memory_ratings")
@IdClass(MemoryRating.Pk.class)
public class MemoryRating {

    @Id
    @Column(name = "memory_id")
    private Long memoryId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private Integer rating;

    protected MemoryRating() {}

    public MemoryRating(Long memoryId, Long userId, Integer rating) {
        this.memoryId = memoryId;
        this.userId = userId;
        this.rating = rating;
    }

    public Integer getRating() { return rating; }

    public void change(int rating) {
        this.rating = rating;
    }

    public static class Pk implements Serializable {
        private Long memoryId;
        private Long userId;

        public Pk() {}

        public Pk(Long memoryId, Long userId) {
            this.memoryId = memoryId;
            this.userId = userId;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Pk pk)) return false;
            return Objects.equals(memoryId, pk.memoryId) && Objects.equals(userId, pk.userId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(memoryId, userId);
        }
    }
}
