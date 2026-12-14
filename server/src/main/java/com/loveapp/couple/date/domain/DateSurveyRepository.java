package com.loveapp.couple.date.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DateSurveyRepository extends JpaRepository<DateSurvey, Long> {

    /** 항상 본인 것만 조회한다 — userId 조건 없는 단건 조회를 만들지 않는다. */
    Optional<DateSurvey> findBySessionIdAndUserId(Long sessionId, Long userId);

    /** 엔진 내부용 — API 응답으로 노출 금지. */
    List<DateSurvey> findBySessionId(Long sessionId);

    long countBySessionIdAndSubmittedTrue(Long sessionId);
}
