package com.loveapp.couple.date.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DateCandidateRepository extends JpaRepository<DateCandidate, Long> {
    List<DateCandidate> findByRunIdOrderById(Long runId);
}
