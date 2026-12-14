package com.loveapp.couple.archive.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** 종료된 관계의 개인 Archive (스펙 5.2). 새 커플 공간과 완전히 분리된다. */
@Entity
@Table(name = "archive_snapshots")
public class ArchiveSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_couple_id", nullable = false)
    private Long sourceCoupleId;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(nullable = false)
    private String title;

    @Column(name = "started_on")
    private LocalDate startedOn;

    @Column(name = "ended_at", nullable = false)
    private OffsetDateTime endedAt;

    @Column(nullable = false)
    private String status = "ACTIVE";

    protected ArchiveSnapshot() {}

    public ArchiveSnapshot(Long sourceCoupleId, Long ownerUserId, String title,
                           LocalDate startedOn, OffsetDateTime endedAt) {
        this.sourceCoupleId = sourceCoupleId;
        this.ownerUserId = ownerUserId;
        this.title = title;
        this.startedOn = startedOn;
        this.endedAt = endedAt;
    }

    public Long getId() { return id; }
    public Long getSourceCoupleId() { return sourceCoupleId; }
    public Long getOwnerUserId() { return ownerUserId; }
    public String getTitle() { return title; }
    public LocalDate getStartedOn() { return startedOn; }
    public OffsetDateTime getEndedAt() { return endedAt; }
    public boolean isActive() { return "ACTIVE".equals(status); }

    /** 본인 Archive 영구 삭제 — 상대의 정당한 사본은 지우지 않는다 (스펙 5.2). */
    public void delete() {
        this.status = "DELETED";
    }
}
