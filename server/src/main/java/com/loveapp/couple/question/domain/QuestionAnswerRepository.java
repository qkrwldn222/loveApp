package com.loveapp.couple.question.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionAnswerRepository extends JpaRepository<QuestionAnswer, Long> {

    /** 본인 것만 — userId 조건 없는 조회를 만들지 않는다 (스펙 9.2). */
    Optional<QuestionAnswer> findByInstanceIdAndUserId(Long instanceId, Long userId);
}
