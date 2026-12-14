package com.loveapp.couple.billing.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    Optional<Subscription> findByPlatformAndOriginalTransactionId(String platform, String originalTransactionId);

    List<Subscription> findBySubscriberUserId(Long subscriberUserId);
}
