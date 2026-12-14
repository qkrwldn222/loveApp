package com.loveapp.couple.film.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FilmProjectRepository extends JpaRepository<FilmProject, Long> {
    List<FilmProject> findByCoupleIdAndStatusOrderByIdDesc(Long coupleId, String status);

    Optional<FilmProject> findByIdAndCoupleIdAndStatus(Long id, Long coupleId, String status);
}
