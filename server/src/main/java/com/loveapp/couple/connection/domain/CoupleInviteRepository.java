package com.loveapp.couple.connection.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CoupleInviteRepository extends JpaRepository<CoupleInvite, Long> {

    /** 수락 트랜잭션: 초대 행을 잠가 이중 수락을 직렬화한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM CoupleInvite i WHERE i.tokenHash = :tokenHash")
    Optional<CoupleInvite> lockByTokenHash(@Param("tokenHash") String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM CoupleInvite i WHERE i.shortCodeHash = :codeHash AND i.status = 'PENDING'")
    List<CoupleInvite> lockPendingByShortCodeHash(@Param("codeHash") String codeHash);

    List<CoupleInvite> findByInviterIdAndStatus(Long inviterId, String status);
}
