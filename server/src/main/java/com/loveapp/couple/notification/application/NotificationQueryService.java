package com.loveapp.couple.notification.application;

import com.loveapp.couple.notification.domain.NotificationOutbox;
import com.loveapp.couple.notification.domain.NotificationOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationQueryService {

    private final NotificationOutboxRepository outboxRepository;

    public NotificationQueryService(NotificationOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional(readOnly = true)
    public List<NotificationOutbox> findRecent(long recipientId) {
        return outboxRepository.findTop50ByRecipientIdOrderByIdDesc(recipientId);
    }
}
