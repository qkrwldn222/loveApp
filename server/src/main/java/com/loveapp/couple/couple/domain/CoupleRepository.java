package com.loveapp.couple.couple.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CoupleRepository extends JpaRepository<Couple, Long> {
    java.util.List<Couple> findByStatus(String status);
}
