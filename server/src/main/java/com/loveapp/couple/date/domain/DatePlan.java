package com.loveapp.couple.date.domain;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "date_plans")
public class DatePlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "selected_candidate_id", nullable = false)
    private Long selectedCandidateId;

    @Column(nullable = false)
    private String status = "PLANNED";

    @Column(name = "scheduled_for", nullable = false)
    private LocalDate scheduledFor;

    protected DatePlan() {}

    public DatePlan(Long sessionId, Long selectedCandidateId, LocalDate scheduledFor) {
        this.sessionId = sessionId;
        this.selectedCandidateId = selectedCandidateId;
        this.scheduledFor = scheduledFor;
    }

    public Long getId() { return id; }
    public Long getSessionId() { return sessionId; }
    public Long getSelectedCandidateId() { return selectedCandidateId; }
    public String getStatus() { return status; }
    public LocalDate getScheduledFor() { return scheduledFor; }

    public void complete() {
        this.status = "COMPLETED";
    }
}
