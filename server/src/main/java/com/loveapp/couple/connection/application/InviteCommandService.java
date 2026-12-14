package com.loveapp.couple.connection.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.connection.application.command.AcceptInviteCommand;
import com.loveapp.couple.connection.application.command.AcceptInviteResult;
import com.loveapp.couple.connection.application.command.CreateInviteCommand;
import com.loveapp.couple.connection.application.command.CreateInviteResult;
import com.loveapp.couple.connection.domain.BlockRepository;
import com.loveapp.couple.connection.domain.CoupleInvite;
import com.loveapp.couple.connection.domain.CoupleInviteRepository;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.notification.application.port.NotificationPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
public class InviteCommandService {

    private final CoupleInviteRepository inviteRepository;
    private final BlockRepository blockRepository;
    private final CoupleAccessPort coupleAccessPort;   // couple 모듈은 port로만 접근
    private final NotificationPort notificationPort;
    private final InviteTokenGenerator tokenGenerator;
    private final int ttlHours;

    public InviteCommandService(CoupleInviteRepository inviteRepository,
                                BlockRepository blockRepository,
                                CoupleAccessPort coupleAccessPort,
                                NotificationPort notificationPort,
                                InviteTokenGenerator tokenGenerator,
                                @Value("${app.invite.ttl-hours}") int ttlHours) {
        this.inviteRepository = inviteRepository;
        this.blockRepository = blockRepository;
        this.coupleAccessPort = coupleAccessPort;
        this.notificationPort = notificationPort;
        this.tokenGenerator = tokenGenerator;
        this.ttlHours = ttlHours;
    }

    /** 새 초대 발급. 기존 미사용 초대는 폐기한다 (스펙 3.2). */
    @Transactional
    public CreateInviteResult createInvite(CreateInviteCommand cmd) {
        if (coupleAccessPort.hasActiveCouple(cmd.inviterId())) {
            throw new ApiException(ErrorCode.ALREADY_COUPLED, "already in an active couple");
        }
        inviteRepository.findByInviterIdAndStatus(cmd.inviterId(), "PENDING")
                .forEach(CoupleInvite::cancel);
        inviteRepository.flush(); // uq_invite_pending_inviter 충돌 방지

        String token = tokenGenerator.newToken();
        String shortCode = tokenGenerator.newShortCode();
        OffsetDateTime expiresAt = OffsetDateTime.now().plusHours(ttlHours);

        CoupleInvite invite = inviteRepository.save(new CoupleInvite(
                cmd.inviterId(),
                tokenGenerator.sha256(token),
                tokenGenerator.sha256(shortCode),
                expiresAt));

        // 원본 토큰은 이 응답 이후 서버에 존재하지 않는다
        return new CreateInviteResult(invite.getId(), token, shortCode, expiresAt);
    }

    /** 링크 토큰 또는 6자리 코드로 수락. 잠금 → 검증 → couple 생성 (스펙 3.3, 3.5). */
    @Transactional
    public AcceptInviteResult accept(AcceptInviteCommand cmd) {
        CoupleInvite invite = lockInvite(cmd);
        OffsetDateTime now = OffsetDateTime.now();

        if (!invite.isPending()) {
            throw new ApiException(ErrorCode.INVITE_ALREADY_USED, "invite is no longer valid");
        }
        if (invite.isExpired(now)) {
            invite.expire();
            throw new ApiException(ErrorCode.INVITE_EXPIRED, "invite expired");
        }
        if (invite.getInviterId().equals(cmd.accepterId())) {
            throw new ApiException(ErrorCode.SELF_INVITE_FORBIDDEN, "cannot accept own invite");
        }
        if (blockRepository.existsBetween(invite.getInviterId(), cmd.accepterId())) {
            // 차단 여부를 특정할 수 있는 메시지를 주지 않는다
            throw new ApiException(ErrorCode.ACCEPT_NOT_POSSIBLE, "connection is not possible");
        }

        long coupleId = coupleAccessPort.createCouple(
                new CoupleAccessPort.CreateCoupleCommand(invite.getInviterId(), cmd.accepterId()));
        invite.accept(cmd.accepterId(), now);

        // 초대자에게 연결 완료 알림 (스펙 3.3) — 같은 트랜잭션의 outbox에 적재
        notificationPort.publish(NotificationPort.PublishNotificationCommand
                .coupleConnected(invite.getInviterId(), coupleId));

        return new AcceptInviteResult(coupleId);
    }

    /** 본인 초대 취소. */
    @Transactional
    public void cancel(long inviterId, long inviteId) {
        CoupleInvite invite = inviteRepository.findById(inviteId)
                .filter(i -> i.getInviterId().equals(inviterId))
                .orElseThrow(() -> new ApiException(ErrorCode.INVITE_NOT_FOUND, "invite not found"));
        if (!invite.isPending()) {
            throw new ApiException(ErrorCode.INVITE_ALREADY_USED, "invite is no longer valid");
        }
        invite.cancel();
    }

    private CoupleInvite lockInvite(AcceptInviteCommand cmd) {
        if (cmd.token() != null) {
            return inviteRepository.lockByTokenHash(tokenGenerator.sha256(cmd.token()))
                    .orElseThrow(() -> new ApiException(ErrorCode.INVITE_NOT_FOUND, "invite not found"));
        }
        // 6자리 코드는 PENDING 중에서만 조회 (만료/사용된 코드 재사용 여지 제거)
        var candidates = inviteRepository.lockPendingByShortCodeHash(tokenGenerator.sha256(cmd.shortCode()));
        if (candidates.size() != 1) {
            // 0개(없음) 또는 해시 충돌로 2개 이상 — 모두 not found로 처리
            throw new ApiException(ErrorCode.INVITE_NOT_FOUND, "invite not found");
        }
        return candidates.get(0);
    }
}
