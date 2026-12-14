package com.loveapp.couple.memory.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyPhotoRepository extends JpaRepository<DailyPhoto, DailyPhoto.Pk> {

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM DailyPhoto d WHERE d.memoryId = :memoryId")
    void deleteByMemoryId(@org.springframework.data.repository.query.Param("memoryId") Long memoryId);
}
