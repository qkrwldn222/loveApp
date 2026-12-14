package com.loveapp.couple.couple.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.command.UpdateCoupleCommand;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.couple.domain.Couple;
import com.loveapp.couple.couple.domain.CoupleMembership;
import com.loveapp.couple.couple.domain.CoupleMembershipRepository;
import com.loveapp.couple.couple.domain.CoupleRepository;
import com.loveapp.couple.couple.domain.UserCoupleSetting;
import com.loveapp.couple.couple.domain.UserCoupleSettingRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class CoupleCommandService implements CoupleAccessPort {

    private final CoupleRepository coupleRepository;
    private final CoupleMembershipRepository membershipRepository;
    private final UserCoupleSettingRepository settingRepository;

    public CoupleCommandService(CoupleRepository coupleRepository,
                                CoupleMembershipRepository membershipRepository,
                                UserCoupleSettingRepository settingRepository) {
        this.coupleRepository = coupleRepository;
        this.membershipRepository = membershipRepository;
        this.settingRepository = settingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveCouple(long userId) {
        return membershipRepository.existsByUserIdAndLeftAtIsNull(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findActiveCoupleId(long userId) {
        return membershipRepository.findByUserIdAndLeftAtIsNull(userId)
                .map(CoupleMembership::getCoupleId);
    }

    @Override
    @Transactional(readOnly = true)
    public void validateActiveMember(long coupleId, long userId) {
        boolean member = membershipRepository.findByUserIdAndLeftAtIsNull(userId)
                .map(m -> m.getCoupleId().equals(coupleId))
                .orElse(false);
        if (!member) {
            // 존재 여부를 구분해서 알려주지 않는다 — 타 커플 리소스 탐색 방지
            throw new ApiException(ErrorCode.FORBIDDEN, "not a member of this couple");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findPartnerId(long coupleId, long userId) {
        return membershipRepository.findByCoupleIdAndLeftAtIsNull(coupleId).stream()
                .map(CoupleMembership::getUserId)
                .filter(id -> !id.equals(userId))
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findActiveMemberIds(long coupleId) {
        return membershipRepository.findByCoupleIdAndLeftAtIsNull(coupleId).stream()
                .map(CoupleMembership::getUserId)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<java.time.LocalDate> findStartedOn(long coupleId) {
        return coupleRepository.findById(coupleId).map(Couple::getStartedOn);
    }

    /** 본인의 활성 커플만 수정할 수 있다. 공유 커버 적용 시 내 개인 오버라이드는 해제된다. */
    @Transactional
    public void updateCouple(UpdateCoupleCommand cmd) {
        Long coupleId = findActiveCoupleId(cmd.requesterId())
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
        Couple couple = coupleRepository.findById(coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
        couple.updateProfile(cmd.name(), cmd.startedOn(), cmd.coverAssetId());
        if (cmd.coverAssetId() != null) {
            settingRepository.findById(new UserCoupleSetting.Pk(cmd.requesterId(), coupleId))
                    .ifPresent(s -> s.changeCover(null));
        }
    }

    /** 나만 보는 커버 설정 — 상대 화면에 영향 없음. */
    @Transactional
    public void setMyCover(long requesterId, Long coverAssetId) {
        long coupleId = findActiveCoupleId(requesterId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
        settingRepository.findById(new UserCoupleSetting.Pk(requesterId, coupleId))
                .ifPresentOrElse(
                        s -> s.changeCover(coverAssetId),
                        () -> settingRepository.save(
                                new UserCoupleSetting(requesterId, coupleId, coverAssetId)));
    }

    /**
     * 연결 종료 (스펙 5.1). 잠금 후 couple ENDED + 양쪽 left_at을 한 트랜잭션으로 기록한다.
     * 이 커밋 즉시 모든 공동 리소스의 findActiveCoupleId가 empty가 되어 쓰기가 차단된다.
     */
    @Override
    @Transactional
    public EndCoupleResult endCouple(long requesterId) {
        CoupleMembership mine = membershipRepository.findByUserIdAndLeftAtIsNull(requesterId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
        long coupleId = mine.getCoupleId();

        List<CoupleMembership> members = membershipRepository.lockActiveByUserIds(
                membershipRepository.findByCoupleIdAndLeftAtIsNull(coupleId).stream()
                        .map(CoupleMembership::getUserId).toList());

        Couple couple = coupleRepository.findById(coupleId).orElseThrow();
        java.time.OffsetDateTime now = java.time.OffsetDateTime.now();
        couple.end(now);
        long partnerId = requesterId;
        for (CoupleMembership m : members) {
            m.leave(now);
            if (!m.getUserId().equals(requesterId)) partnerId = m.getUserId();
        }
        return new EndCoupleResult(coupleId, requesterId, partnerId, couple.getStartedOn());
    }

    /**
     * 초대 수락 트랜잭션 안에서 호출된다 (REQUIRED 전파).
     * 1) 양쪽 활성 membership 잠금 후 재검사
     * 2) couple + membership 2개 생성
     * 3) 최종 방어선: 부분 unique index 위반 시 CONFLICT
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public long createCouple(CreateCoupleCommand command) {
        List<CoupleMembership> existing =
                membershipRepository.lockActiveByUserIds(List.of(command.userAId(), command.userBId()));
        if (!existing.isEmpty()) {
            throw new ApiException(ErrorCode.ACCEPT_NOT_POSSIBLE, "connection is not possible");
        }
        try {
            Couple couple = coupleRepository.save(Couple.start(LocalDate.now()));
            membershipRepository.save(new CoupleMembership(couple.getId(), command.userAId()));
            membershipRepository.save(new CoupleMembership(couple.getId(), command.userBId()));
            membershipRepository.flush();
            return couple.getId();
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(ErrorCode.ACCEPT_NOT_POSSIBLE, "connection is not possible");
        }
    }
}
