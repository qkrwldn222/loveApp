package com.loveapp.couple.memory.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DateExpenseRepository extends JpaRepository<DateExpense, Long> {
    List<DateExpense> findByCoupleIdAndSpentOnBetweenOrderBySpentOnDescIdDesc(
            Long coupleId, LocalDate from, LocalDate to);
    Optional<DateExpense> findByIdAndCoupleId(Long id, Long coupleId);
}
