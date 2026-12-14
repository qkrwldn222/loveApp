package com.loveapp.couple.date.domain;

import jakarta.persistence.*;

/** 비공개 추천 피드백 (스펙 4.7). 상대에게 어떤 API로도 노출하지 않는다. */
@Entity
@Table(name = "recommendation_feedback")
public class RecommendationFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "fit_score", nullable = false)
    private String fitScore;          // PERFECT / GOOD / NEUTRAL / NOT_FOR_ME

    @Column(name = "adjustment_tags")
    private String adjustmentTags;    // JSON 배열

    protected RecommendationFeedback() {}

    public RecommendationFeedback(Long planId, Long userId, String fitScore, String adjustmentTags) {
        this.planId = planId;
        this.userId = userId;
        this.fitScore = fitScore;
        this.adjustmentTags = adjustmentTags;
    }

    public String getFitScore() { return fitScore; }

    public void update(String fitScore, String adjustmentTags) {
        this.fitScore = fitScore;
        this.adjustmentTags = adjustmentTags;
    }
}
