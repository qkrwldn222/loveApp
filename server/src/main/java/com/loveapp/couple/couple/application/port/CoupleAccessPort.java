package com.loveapp.couple.couple.application.port;

import java.util.Optional;

/**
 * 다른 모듈이 couple 모듈에 접근할 때 사용하는 유일한 진입점.
 * 다른 모듈에서 couple 모듈의 repository를 직접 주입하는 것은 금지한다 (ArchUnit으로 강제).
 */
public interface CoupleAccessPort {

    /** 사용자에게 활성 관계가 있는가. */
    boolean hasActiveCouple(long userId);

    /** 사용자의 활성 couple ID. 없으면 empty. */
    Optional<Long> findActiveCoupleId(long userId);

    /** 요청자가 해당 couple의 활성 멤버인지 검증. 아니면 예외 (object-level authorization). */
    void validateActiveMember(long coupleId, long userId);

    /** 활성 커플의 상대 userId. 알림 발송 등 내부 용도 — 응답 DTO로 노출하지 않는다. */
    Optional<Long> findPartnerId(long coupleId, long userId);

    /** 커플 관계 시작일 (기념일 계산용). */
    Optional<java.time.LocalDate> findStartedOn(long coupleId);

    /** 활성 멤버 userId 목록 — 알림 발송 등 내부 용도. */
    java.util.List<Long> findActiveMemberIds(long coupleId);

    /**
     * 두 사용자를 새 커플로 연결한다. 트랜잭션 내에서 양쪽 활성 membership을 잠금 후 재검사하며,
     * 이미 활성 관계가 있으면 예외를 던진다. 반환값은 생성된 coupleId.
     */
    long createCouple(CreateCoupleCommand command);

    record CreateCoupleCommand(long userAId, long userBId) {}

    /**
     * 연결 종료 (스펙 5.1): 상대 동의 없이 한 명이 종료할 수 있다.
     * 트랜잭션 안에서 couple ENDED + 양쪽 membership left_at을 기록해
     * 즉시 모든 공동 쓰기를 차단한다.
     */
    EndCoupleResult endCouple(long requesterId);

    record EndCoupleResult(long coupleId, long requesterId, long partnerId,
                           java.time.LocalDate startedOn) {}
}
