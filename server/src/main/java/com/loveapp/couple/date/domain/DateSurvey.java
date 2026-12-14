package com.loveapp.couple.date.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/**
 * 비공개 설문 (스펙 4.3). 사용자 간 조회 API를 만들지 않는다 (스펙 9.2).
 * TODO(Phase 4 보안): answer_json 필드 수준 암호화 적용.
 */
@Entity
@Table(name = "date_surveys")
public class DateSurvey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "answer_json", nullable = false)
    private String answerJson;

    @Column(nullable = false)
    private Boolean submitted = false;

    @Column(name = "submitted_at")
    private OffsetDateTime submittedAt;

    protected DateSurvey() {}

    public DateSurvey(Long sessionId, Long userId, String answerJson) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.answerJson = answerJson;
    }

    public Long getUserId() { return userId; }
    public String getAnswerJson() { return answerJson; }
    public boolean isSubmitted() { return Boolean.TRUE.equals(submitted); }

    /** 상대가 제출 전이면 수정 가능 (스펙 14.1). */
    public void updateAnswer(String answerJson) {
        this.answerJson = answerJson;
    }

    public void submit() {
        this.submitted = true;
        this.submittedAt = OffsetDateTime.now();
    }
}
