package com.loveapp.couple.entitlement.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlanPolicyRepository extends JpaRepository<PlanPolicy, Long> {
    Optional<PlanPolicy> findTopByCodeOrderByVersionDesc(String code);
}
