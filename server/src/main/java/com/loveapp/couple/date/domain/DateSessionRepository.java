package com.loveapp.couple.date.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DateSessionRepository extends JpaRepository<DateSession, Long> {

    Optional<DateSession> findByIdAndCoupleId(Long id, Long coupleId);

    /** 동시 설문 제출·투표를 세션 행 잠금으로 직렬화한다 (스펙 14.1 snapshot 고정). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM DateSession s WHERE s.id = :id AND s.coupleId = :coupleId")
    Optional<DateSession> lockByIdAndCoupleId(@Param("id") Long id, @Param("coupleId") Long coupleId);

    /** PLANNED도 활성으로 본다 — 피드백 완료(COMPLETED) 전까지 홈/데이트 탭의 현재 세션. */
    @Query("""
            SELECT s FROM DateSession s
             WHERE s.coupleId = :coupleId
               AND s.status IN ('WAITING_SURVEYS','GENERATING','READY_TO_VOTE','MATCHED','PLANNED')
            """)
    Optional<DateSession> findActiveByCoupleId(@Param("coupleId") Long coupleId);

    List<DateSession> findByCoupleIdAndStatusOrderByIdDesc(Long coupleId, String status);
}
