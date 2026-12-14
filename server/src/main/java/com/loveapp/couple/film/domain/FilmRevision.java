package com.loveapp.couple.film.domain;

import jakarta.persistence.*;

/** 불변 — 수정은 새 revision 추가로만 한다 (스펙 29.2). */
@Entity
@Table(name = "film_revisions")
public class FilmRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false)
    private Integer revision;

    @Column(name = "edl_json", nullable = false)
    private String edlJson;

    @Column(name = "template_version", nullable = false)
    private String templateVersion = "basic-v1";

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected FilmRevision() {}

    public FilmRevision(Long projectId, Integer revision, String edlJson, Long createdBy) {
        this.projectId = projectId;
        this.revision = revision;
        this.edlJson = edlJson;
        this.createdBy = createdBy;
    }

    public Integer getRevision() { return revision; }
    public String getEdlJson() { return edlJson; }
    public String getTemplateVersion() { return templateVersion; }
}
