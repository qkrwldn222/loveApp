package com.loveapp.couple.question.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface QuestionInstanceRepository extends JpaRepository<QuestionInstance, Long> {
    Optional<QuestionInstance> findByCoupleIdAndOfferedOn(Long coupleId, LocalDate offeredOn);

    long countByCoupleId(Long coupleId);
}
