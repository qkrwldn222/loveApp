package com.loveapp.couple.notification.application;

import com.loveapp.couple.notification.domain.NotificationOutbox;
import com.loveapp.couple.notification.domain.NotificationOutboxRepository;
import com.loveapp.couple.notification.domain.PushToken;
import com.loveapp.couple.notification.domain.PushTokenRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * outbox → 푸시 발송 worker. 채널은 PushSender 구현이 결정한다 (log/expo).
 * 토큰 없는 수신자는 NO_TOKEN으로 종료 — 앱 내 알림함 조회는 그대로 가능하다.
 */
@Component
public class OutboxDispatcher {

    private final NotificationOutboxRepository outboxRepository;
    private final PushTokenRepository pushTokenRepository;
    private final PushSender pushSender;

    public OutboxDispatcher(NotificationOutboxRepository outboxRepository,
                            PushTokenRepository pushTokenRepository,
                            PushSender pushSender) {
        this.outboxRepository = outboxRepository;
        this.pushTokenRepository = pushTokenRepository;
        this.pushSender = pushSender;
    }

    @Scheduled(fixedDelayString = "${app.push.dispatch-interval-ms:10000}")
    @Transactional
    public void dispatch() {
        List<NotificationOutbox> pending = outboxRepository.findTop20ByStatusOrderById("PENDING");
        if (pending.isEmpty()) return;

        List<PushSender.PushMessage> messages = new ArrayList<>();
        for (NotificationOutbox row : pending) {
            List<PushToken> tokens = pushTokenRepository.findByUserId(row.getRecipientId());
            if (tokens.isEmpty()) {
                row.markNoToken();
                continue;
            }
            tokens.forEach(t -> messages.add(new PushSender.PushMessage(
                    t.getToken(), row.getTitle(), row.getBody(), null)));
            row.markSent();
        }
        if (messages.isEmpty()) return;

        Set<String> failed = Set.copyOf(pushSender.send(messages));
        if (!failed.isEmpty()) {
            // 일부 실패는 행 단위로 되돌리지 않고 로그 채널에 맡긴다(재발송은 1.1 과제) —
            // 단 전 토큰 실패한 수신자는 FAILED로 표시한다.
            Set<Long> failedRecipients = pending.stream()
                    .filter(r -> "SENT".equals(r.getStatus()))
                    .filter(r -> pushTokenRepository.findByUserId(r.getRecipientId()).stream()
                            .allMatch(t -> failed.contains(t.getToken())))
                    .map(NotificationOutbox::getRecipientId)
                    .collect(Collectors.toSet());
            pending.stream()
                    .filter(r -> failedRecipients.contains(r.getRecipientId()))
                    .forEach(NotificationOutbox::markFailed);
        }
    }
}
