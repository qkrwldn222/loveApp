package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

import java.time.LocalDate;

/** 캘린더 약속 — 다녀온 뒤 '기록 남기기'로 Memory에 자연 전환된다. */
@Entity
@Table(name = "couple_events")
public class CoupleEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(nullable = false)
    private String title;

    @Column(name = "event_on", nullable = false)
    private LocalDate eventOn;

    private String memo;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "memory_id")
    private Long memoryId;

    @Column(nullable = false)
    private String status = "PLANNED";   // PLANNED / RECORDED / CANCELLED

    protected CoupleEvent() {}

    public CoupleEvent(Long coupleId, String title, LocalDate eventOn, String memo, Long createdBy) {
        this.coupleId = coupleId;
        this.title = title;
        this.eventOn = eventOn;
        this.memo = memo;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public Long getCoupleId() { return coupleId; }
    public String getTitle() { return title; }
    public LocalDate getEventOn() { return eventOn; }
    public String getMemo() { return memo; }
    public Long getMemoryId() { return memoryId; }
    public String getStatus() { return status; }

    public void update(String title, LocalDate eventOn, String memo) {
        if (title != null && !title.isBlank()) this.title = title.trim();
        if (eventOn != null) this.eventOn = eventOn;
        if (memo != null) this.memo = memo;
    }

    /** 추억 기록 완료 — 약속이 추억으로 이어진다. */
    public void attachMemory(Long memoryId) {
        this.memoryId = memoryId;
        this.status = "RECORDED";
    }

    public void cancel() {
        this.status = "CANCELLED";
    }
}
