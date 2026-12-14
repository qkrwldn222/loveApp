package com.loveapp.couple.date.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecommendationRunRepository extends JpaRepository<RecommendationRun, Long> {
    Optional<RecommendationRun> findTopBySessionIdOrderByVersionDesc(Long sessionId);
}
