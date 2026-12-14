package com.loveapp.couple.question.domain;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "question_instances")
public class QuestionInstance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "template_id", nullable = false)
    private Long templateId;

    @Column(name = "offered_on", nullable = false)
    private LocalDate offeredOn;

    @Column(nullable = false)
    private String status = "OPEN";

    protected QuestionInstance() {}

    public QuestionInstance(Long coupleId, Long templateId, LocalDate offeredOn) {
        this.coupleId = coupleId;
        this.templateId = templateId;
        this.offeredOn = offeredOn;
    }

    public Long getId() { return id; }
    public Long getCoupleId() { return coupleId; }
    public Long getTemplateId() { return templateId; }
}
