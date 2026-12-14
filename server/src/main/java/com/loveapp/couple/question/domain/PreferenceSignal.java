package com.loveapp.couple.question.domain;

import jakarta.persistence.*;

/** 개인 취향 신호 (스펙 4.2). 원값을 API로 노출하지 않는다 — 추천 내부 전용. */
@Entity
@Table(name = "preference_signals")
public class PreferenceSignal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(nullable = false)
    private String dimension;

    @Column(nullable = false)
    private Double value;

    @Column(nullable = false)
    private Double weight = 1.0;

    @Column(nullable = false)
    private String source;      // QUESTION / FEEDBACK

    protected PreferenceSignal() {}

    public PreferenceSignal(Long userId, Long coupleId, String dimension,
                            Double value, Double weight, String source) {
        this.userId = userId;
        this.coupleId = coupleId;
        this.dimension = dimension;
        this.value = value;
        this.weight = weight;
        this.source = source;
    }
}
