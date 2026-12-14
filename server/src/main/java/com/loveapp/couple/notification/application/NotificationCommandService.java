package com.loveapp.couple.notification.application;

import com.loveapp.couple.notification.application.port.NotificationPort;
import com.loveapp.couple.notification.domain.NotificationOutbox;
import com.loveapp.couple.notification.domain.NotificationOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationCommandService implements NotificationPort {

    private final NotificationOutboxRepository outboxRepository;

    public NotificationCommandService(NotificationOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    /** 호출자의 트랜잭션에 참여해 함께 커밋/롤백된다 (outbox pattern). */
    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void publish(PublishNotificationCommand cmd) {
        outboxRepository.save(new NotificationOutbox(
                cmd.recipientId(), cmd.coupleId(), cmd.type(),
                cmd.title(), cmd.body(), cmd.payloadJson()));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void publishOnce(PublishNotificationCommand cmd, String dedupKey) {
        if (outboxRepository.existsByDedupKey(dedupKey)) return;
        outboxRepository.save(new NotificationOutbox(
                cmd.recipientId(), cmd.coupleId(), cmd.type(),
                cmd.title(), cmd.body(), cmd.payloadJson(), dedupKey));
    }
}
