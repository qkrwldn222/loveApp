package com.loveapp.couple.media.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UploadIntentRepository extends JpaRepository<UploadIntent, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM UploadIntent i WHERE i.id = :id")
    Optional<UploadIntent> lockById(@Param("id") Long id);
}
