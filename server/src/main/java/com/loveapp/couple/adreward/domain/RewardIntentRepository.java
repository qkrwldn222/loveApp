package com.loveapp.couple.adreward.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RewardIntentRepository extends JpaRepository<RewardIntent, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RewardIntent r WHERE r.id = :id")
    Optional<RewardIntent> lockById(@Param("id") Long id);

    /** 세션의 소비 가능 크레딧 (GRANTED) — 잠금으로 이중 소비 방지. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RewardIntent r WHERE r.sessionId = :sessionId AND r.state = 'GRANTED'")
    List<RewardIntent> lockGrantedBySession(@Param("sessionId") Long sessionId);

    boolean existsBySessionIdAndStateIn(Long sessionId, List<String> states);
}
