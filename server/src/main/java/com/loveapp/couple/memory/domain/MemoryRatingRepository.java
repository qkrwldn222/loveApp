package com.loveapp.couple.memory.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemoryRatingRepository extends JpaRepository<MemoryRating, MemoryRating.Pk> {

    /** memory에 연결된 첫 장소의 추천 카테고리 — 평가 신호 적재용. */
    @Query(value = """
            SELECT p.date_category FROM memory_places mp
              JOIN places p ON p.id = mp.place_id
             WHERE mp.memory_id = :memoryId AND p.date_category IS NOT NULL
             ORDER BY mp.sequence LIMIT 1
            """, nativeQuery = true)
    String findFirstDateCategory(@Param("memoryId") Long memoryId);
}
