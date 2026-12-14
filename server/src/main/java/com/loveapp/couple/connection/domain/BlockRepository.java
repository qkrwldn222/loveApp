package com.loveapp.couple.connection.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BlockRepository extends JpaRepository<Block, Block.Pk> {

    /** 어느 방향이든 차단 관계가 있으면 true (스펙 3.5). */
    @Query("""
            SELECT COUNT(b) > 0 FROM Block b
             WHERE (b.blockerId = :a AND b.blockedId = :b)
                OR (b.blockerId = :b AND b.blockedId = :a)
            """)
    boolean existsBetween(@Param("a") Long a, @Param("b") Long b);
}
