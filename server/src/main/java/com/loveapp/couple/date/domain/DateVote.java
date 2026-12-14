package com.loveapp.couple.date.domain;

import jakarta.persistence.*;

/** 비공개 투표 (스펙 4.6). 사용자 간 조회 API를 만들지 않는다. */
@Entity
@Table(name = "date_votes")
public class DateVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "run_id", nullable = false)
    private Long runId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "vote_type", nullable = false)
    private String voteType;          // SAFE / NOVEL / COMPROMISE / EITHER

    protected DateVote() {}

    public DateVote(Long sessionId, Long runId, Long userId, String voteType) {
        this.sessionId = sessionId;
        this.runId = runId;
        this.userId = userId;
        this.voteType = voteType;
    }

    public Long getUserId() { return userId; }
    public String getVoteType() { return voteType; }

    public void change(String voteType) {
        this.voteType = voteType;
    }
}
