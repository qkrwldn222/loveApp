package com.loveapp.couple.couple.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CoupleMembershipRepository extends JpaRepository<CoupleMembership, Long> {

    Optional<CoupleMembership> findByUserIdAndLeftAtIsNull(Long userId);

    boolean existsByUserIdAndLeftAtIsNull(Long userId);

    List<CoupleMembership> findByCoupleIdAndLeftAtIsNull(Long coupleId);

    /**
     * 초대 수락 트랜잭션에서 양쪽 사용자의 활성 membership을 잠금 후 재검사한다 (스펙 3.5).
     * 행이 없으면 잠글 수 없으므로, 최종 방어선은 부분 unique index(uq_membership_active_user)다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM CoupleMembership m WHERE m.userId IN :userIds AND m.leftAt IS NULL")
    List<CoupleMembership> lockActiveByUserIds(@Param("userIds") List<Long> userIds);
}
