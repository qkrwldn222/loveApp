package com.loveapp.couple.question.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "question_templates")
public class QuestionTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String type;            // PREFERENCE / RELATIONSHIP

    @Column(nullable = false)
    private String prompt;

    private String dimension;

    @Column(name = "answer_schema", nullable = false)
    private String answerSchema;

    @Column(nullable = false)
    private Boolean active = true;

    protected QuestionTemplate() {}

    public Long getId() { return id; }
    public String getType() { return type; }
    public String getPrompt() { return prompt; }
    public String getDimension() { return dimension; }
    public String getAnswerSchema() { return answerSchema; }
}
