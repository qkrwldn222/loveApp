package com.loveapp.couple.date.domain;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import jakarta.persistence.*;

import java.time.LocalDate;

/**
 * Date Session 상태머신 (스펙 14.1):
 * WAITING_SURVEYS → GENERATING → READY_TO_VOTE → MATCHED → PLANNED → COMPLETED
 * 보조 종료: CANCELLED, 실패: RECOMMENDATION_FAILED
 */
@Entity
@Table(name = "date_sessions")
public class DateSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "creator_id", nullable = false)
    private Long creatorId;

    @Column(name = "scheduled_for", nullable = false)
    private LocalDate scheduledFor;

    @Column(name = "time_slot", nullable = false)
    private String timeSlot = "AFTERNOON";

    /** 만날 동네 (스펙 9.1 location_context) — 실장소 코스 검색 기준. */
    @Column(name = "location_context")
    private String locationContext;

    @Column(nullable = false)
    private String status = "WAITING_SURVEYS";

    @Column(name = "reroll_count", nullable = false)
    private Integer rerollCount = 0;

    protected DateSession() {}

    public DateSession(Long coupleId, Long creatorId, LocalDate scheduledFor, String timeSlot,
                       String locationContext) {
        this.coupleId = coupleId;
        this.creatorId = creatorId;
        this.scheduledFor = scheduledFor;
        this.timeSlot = timeSlot;
        this.locationContext = locationContext;
    }

    public Long getId() { return id; }
    public Long getCoupleId() { return coupleId; }
    public Long getCreatorId() { return creatorId; }
    public LocalDate getScheduledFor() { return scheduledFor; }
    public String getTimeSlot() { return timeSlot; }
    public String getLocationContext() { return locationContext; }
    public String getStatus() { return status; }
    public Integer getRerollCount() { return rerollCount; }

    public boolean isWaitingSurveys() { return "WAITING_SURVEYS".equals(status); }
    public boolean isReadyToVote() { return "READY_TO_VOTE".equals(status); }

    public void startGenerating() {
        require("WAITING_SURVEYS");
        this.status = "GENERATING";
    }

    public void readyToVote() {
        require("GENERATING");
        this.status = "READY_TO_VOTE";
    }

    public void generationFailed() {
        this.status = "RECOMMENDATION_FAILED";
    }

    public void matchAndPlan() {
        require("READY_TO_VOTE");
        this.status = "PLANNED";
    }

    public void complete() {
        require("PLANNED");
        this.status = "COMPLETED";
    }

    public void cancel() {
        this.status = "CANCELLED";
    }

    /** reroll 소비 — 한도 판정은 호출자(entitlement/크레딧)가 이미 마친 상태다. */
    public void consumeReroll() {
        this.rerollCount++;
        this.status = "GENERATING";
    }

    /** 절충안 재투표: READY_TO_VOTE 유지 상태에서 run만 교체된다. */
    public void backToVote() {
        this.status = "READY_TO_VOTE";
    }

    private void require(String expected) {
        if (!expected.equals(status)) {
            throw new ApiException(ErrorCode.CONFLICT, "invalid session state: " + status);
        }
    }
}
