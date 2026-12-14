package com.loveapp.couple.date.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DatePlanRepository extends JpaRepository<DatePlan, Long> {
    Optional<DatePlan> findBySessionId(Long sessionId);
}
