package com.loveapp.couple.memory.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CoupleEventRepository extends JpaRepository<CoupleEvent, Long> {
    java.util.List<CoupleEvent> findByEventOnAndStatus(java.time.LocalDate eventOn, String status);

    Optional<CoupleEvent> findByIdAndCoupleId(Long id, Long coupleId);

    List<CoupleEvent> findByCoupleIdAndEventOnBetweenAndStatusNotOrderByEventOn(
            Long coupleId, LocalDate from, LocalDate to, String excludedStatus);

    /** 홈 '다가오는 약속' + '기록 안 남긴 지난 약속'. */
    List<CoupleEvent> findTop5ByCoupleIdAndStatusAndEventOnGreaterThanEqualOrderByEventOn(
            Long coupleId, String status, LocalDate from);

    List<CoupleEvent> findTop3ByCoupleIdAndStatusAndEventOnLessThanOrderByEventOnDesc(
            Long coupleId, String status, LocalDate before);
}
