package com.loveapp.couple.date.domain;

import jakarta.persistence.*;

/** 추천 실행 기록 — 버전·입력 snapshot으로 재현 가능 (스펙 9.2). API로 노출하지 않는다. */
@Entity
@Table(name = "date_recommendation_runs")
public class RecommendationRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(nullable = false)
    private Integer version;

    @Column(name = "algorithm_version", nullable = false)
    private String algorithmVersion;

    @Column(name = "input_snapshot", nullable = false)
    private String inputSnapshot;

    protected RecommendationRun() {}

    public RecommendationRun(Long sessionId, Integer version, String algorithmVersion, String inputSnapshot) {
        this.sessionId = sessionId;
        this.version = version;
        this.algorithmVersion = algorithmVersion;
        this.inputSnapshot = inputSnapshot;
    }

    public Long getId() { return id; }
    public Integer getVersion() { return version; }
}
