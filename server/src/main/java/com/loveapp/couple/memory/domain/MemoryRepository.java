package com.loveapp.couple.memory.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemoryRepository extends JpaRepository<Memory, Long> {
    Optional<Memory> findByIdAndCoupleIdAndStatus(Long id, Long coupleId, String status);
}
