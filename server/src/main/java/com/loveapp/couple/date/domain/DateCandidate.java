package com.loveapp.couple.date.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "date_candidates")
public class DateCandidate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_id", nullable = false)
    private Long runId;

    @Column(name = "pick_type", nullable = false)
    private String pickType;          // SAFE / NOVEL / COMPROMISE

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private Double score;

    /** 공동 표현 이유만 담는다 — 개인 입력 출처를 노출하지 않는다 (스펙 11.3). */
    @Column(name = "reason_json", nullable = false)
    private String reasonJson;

    @Column(name = "constraints_json", nullable = false)
    private String constraintsJson;

    /** 실장소 코스 (스펙 4.5 "실제 장소 데이터가 연결됐을 때"). null 가능. */
    @Column(name = "stops_json")
    private String stopsJson;

    protected DateCandidate() {}

    public DateCandidate(Long runId, String pickType, String category, String title,
                         String description, Double score, String reasonJson, String constraintsJson,
                         String stopsJson) {
        this.runId = runId;
        this.pickType = pickType;
        this.category = category;
        this.title = title;
        this.description = description;
        this.score = score;
        this.reasonJson = reasonJson;
        this.constraintsJson = constraintsJson;
        this.stopsJson = stopsJson;
    }

    public Long getId() { return id; }
    public Long getRunId() { return runId; }
    public String getPickType() { return pickType; }
    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getReasonJson() { return reasonJson; }
    public String getConstraintsJson() { return constraintsJson; }
    public String getStopsJson() { return stopsJson; }
}
