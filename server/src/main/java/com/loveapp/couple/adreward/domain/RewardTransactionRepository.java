package com.loveapp.couple.adreward.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RewardTransactionRepository extends JpaRepository<RewardTransaction, Long> {
    boolean existsByProviderTransactionId(String providerTransactionId);
}
