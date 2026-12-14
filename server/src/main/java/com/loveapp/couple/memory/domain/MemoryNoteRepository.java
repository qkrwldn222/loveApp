package com.loveapp.couple.memory.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemoryNoteRepository extends JpaRepository<MemoryNote, Long> {

    /** 항상 작성자 본인 조건으로만 조회한다 — 상대 메모 조회 API는 존재하지 않는다. */
    Optional<MemoryNote> findByMemoryIdAndAuthorId(Long memoryId, Long authorId);
}
