package com.loveapp.couple.billing.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingEventRepository extends JpaRepository<BillingEvent, Long> {
    boolean existsByProviderAndEventId(String provider, String eventId);
}
