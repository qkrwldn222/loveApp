package com.loveapp.couple.question.domain;

import jakarta.persistence.*;

/** 원답 비공개 (스펙 4.2). 사용자 간 조회 API를 만들지 않는다. */
@Entity
@Table(name = "question_answers")
public class QuestionAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "instance_id", nullable = false)
    private Long instanceId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "answer_json", nullable = false)
    private String answerJson;

    @Column(nullable = false)
    private String visibility = "PRIVATE";

    protected QuestionAnswer() {}

    public QuestionAnswer(Long instanceId, Long userId, String answerJson) {
        this.instanceId = instanceId;
        this.userId = userId;
        this.answerJson = answerJson;
    }

    public String getAnswerJson() { return answerJson; }

    public void update(String answerJson) {
        this.answerJson = answerJson;
    }
}
