package com.loveapp.couple.film.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "film_projects")
public class FilmProject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "creator_id", nullable = false)
    private Long creatorId;

    @Column(nullable = false)
    private String title;

    @Column(name = "current_revision", nullable = false)
    private Integer currentRevision = 1;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false, updatable = false, insertable = false)
    private OffsetDateTime createdAt;

    protected FilmProject() {}

    public FilmProject(Long coupleId, Long creatorId, String title) {
        this.coupleId = coupleId;
        this.creatorId = creatorId;
        this.title = title;
    }

    public Long getId() { return id; }
    public Long getCoupleId() { return coupleId; }
    public String getTitle() { return title; }
    public Integer getCurrentRevision() { return currentRevision; }
}
