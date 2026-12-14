package com.loveapp.couple.archive.application;

import com.loveapp.couple.archive.domain.ArchiveSnapshot;
import com.loveapp.couple.archive.domain.ArchiveSnapshotRepository;
import com.loveapp.couple.archive.domain.AssetGrant;
import com.loveapp.couple.archive.domain.AssetGrantRepository;
import com.loveapp.couple.archive.infrastructure.mybatis.ArchiveQueryMapper;
import com.loveapp.couple.billing.application.port.BillingAccessPort;
import com.loveapp.couple.connection.application.port.BlockAccessPort;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.date.application.port.DateAccessPort;
import com.loveapp.couple.notification.application.port.NotificationPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 연결 종료 orchestration (스펙 5.1).
 * 한 트랜잭션으로: 종료(즉시 쓰기 차단) → 진행 세션 취소 → 양쪽 Archive snapshot
 * → 공동 asset grant → 중립 알림 → (선택) 차단.
 */
@Service
public class DisconnectService {

    private final ArchiveSnapshotRepository archiveRepository;
    private final AssetGrantRepository grantRepository;
    private final ArchiveQueryMapper archiveQueryMapper;
    private final CoupleAccessPort coupleAccessPort;
    private final DateAccessPort dateAccessPort;
    private final BlockAccessPort blockAccessPort;
    private final BillingAccessPort billingAccessPort;
    private final NotificationPort notificationPort;

    public DisconnectService(ArchiveSnapshotRepository archiveRepository,
                             AssetGrantRepository grantRepository,
                             ArchiveQueryMapper archiveQueryMapper,
                             CoupleAccessPort coupleAccessPort,
                             DateAccessPort dateAccessPort,
                             BlockAccessPort blockAccessPort,
                             BillingAccessPort billingAccessPort,
                             NotificationPort notificationPort) {
        this.archiveRepository = archiveRepository;
        this.grantRepository = grantRepository;
        this.archiveQueryMapper = archiveQueryMapper;
        this.coupleAccessPort = coupleAccessPort;
        this.dateAccessPort = dateAccessPort;
        this.blockAccessPort = blockAccessPort;
        this.billingAccessPort = billingAccessPort;
        this.notificationPort = notificationPort;
    }

    public record DisconnectCommand(long requesterId, boolean blockPartner) {}

    public record DisconnectResult(long myArchiveId) {}

    @Transactional
    public DisconnectResult disconnect(DisconnectCommand cmd) {
        // 1) 종료 — 이 시점부터 모든 공동 쓰기가 차단된다 (스펙 13.1-4)
        CoupleAccessPort.EndCoupleResult ended = coupleAccessPort.endCouple(cmd.requesterId());

        // 2) 진행 중 세션 자동 취소 (스펙 14.1)
        dateAccessPort.cancelActiveSession(ended.coupleId());

        // 2.5) 공동 혜택 해제 — 결제자 개인 구독은 유지된다 (스펙 21.2)
        billingAccessPort.detachBeneficiariesByCouple(ended.coupleId());

        // 3) 양쪽 Archive snapshot — 각자 정해진 범위만 (스펙 5.2)
        OffsetDateTime now = OffsetDateTime.now();
        ArchiveSnapshot mine = archiveRepository.save(new ArchiveSnapshot(
                ended.coupleId(), ended.requesterId(), "함께한 기록", ended.startedOn(), now));
        ArchiveSnapshot partners = archiveRepository.save(new ArchiveSnapshot(
                ended.coupleId(), ended.partnerId(), "함께한 기록", ended.startedOn(), now));

        // 4) 공동 미디어는 복제하지 않고 양쪽 Archive에 접근 grant (스펙 22.4)
        List<Long> assetIds = archiveQueryMapper.findCoupleReadyAssetIds(ended.coupleId());
        for (Long assetId : assetIds) {
            grantRepository.save(new AssetGrant(assetId, mine.getId()));
            grantRepository.save(new AssetGrant(assetId, partners.getId()));
        }

        // 5) 상대에게 중립적 사실만 알림 — 감정적 문구·사유 없음 (스펙 5.3, 8장)
        notificationPort.publish(new NotificationPort.PublishNotificationCommand(
                ended.partnerId(), ended.coupleId(), "COUPLE_DISCONNECTED",
                "연결 종료", "커플 연결이 종료됐어요. 함께한 기록은 지난 기록에서 볼 수 있어요.",
                "{\"archiveAvailable\":true}"));

        // 6) 선택: 차단 — 상대의 새 초대와 재연결 시도를 막는다 (스펙 5.3)
        if (cmd.blockPartner()) {
            blockAccessPort.block(cmd.requesterId(), ended.partnerId());
        }

        return new DisconnectResult(mine.getId());
    }
}
