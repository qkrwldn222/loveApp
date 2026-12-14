package com.loveapp.couple.media.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsageLedgerRepository extends JpaRepository<UsageLedgerEntry, Long> {

    boolean existsByOperationId(String operationId);

    @Query("""
            SELECT COALESCE(SUM(e.deltaBytes), 0) FROM UsageLedgerEntry e
             WHERE e.scope = :scope AND e.scopeId = :scopeId AND e.month = :month AND e.kind = 'UPLOAD'
            """)
    long sumMonthlyUpload(@Param("scope") String scope, @Param("scopeId") Long scopeId,
                          @Param("month") String month);
}
