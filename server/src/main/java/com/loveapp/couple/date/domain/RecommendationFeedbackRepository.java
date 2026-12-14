package com.loveapp.couple.date.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecommendationFeedbackRepository extends JpaRepository<RecommendationFeedback, Long> {

    /** 본인 것만 — userId 조건 없는 조회를 만들지 않는다 (스펙 13.1). */
    Optional<RecommendationFeedback> findByPlanIdAndUserId(Long planId, Long userId);
}
