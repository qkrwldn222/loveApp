package com.loveapp.couple.billing.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionBeneficiaryRepository extends JpaRepository<SubscriptionBeneficiary, Long> {
    List<SubscriptionBeneficiary> findByCoupleIdAndEndsAtIsNull(Long coupleId);

    Optional<SubscriptionBeneficiary> findBySubscriptionIdAndEndsAtIsNull(Long subscriptionId);
}
