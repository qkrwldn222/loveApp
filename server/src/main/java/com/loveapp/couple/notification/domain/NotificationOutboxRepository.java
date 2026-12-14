package com.loveapp.couple.notification.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, Long> {
    List<NotificationOutbox> findTop50ByRecipientIdOrderByIdDesc(Long recipientId);
    List<NotificationOutbox> findTop20ByStatusOrderById(String status);
    boolean existsByDedupKey(String dedupKey);
}
