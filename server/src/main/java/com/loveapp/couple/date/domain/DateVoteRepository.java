package com.loveapp.couple.date.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DateVoteRepository extends JpaRepository<DateVote, Long> {

    /** 본인 것만 — userId 조건 없는 단건 조회를 만들지 않는다. */
    Optional<DateVote> findByRunIdAndUserId(Long runId, Long userId);

    /** resolve 내부용 — API 응답으로 노출 금지. */
    List<DateVote> findByRunId(Long runId);
}
