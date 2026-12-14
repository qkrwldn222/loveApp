package com.loveapp.couple.entitlement.domain;

import jakarta.persistence.*;

/** 정책 원본 — 불변 버전 (스펙 20.2). 가격·한도는 출시 전 검증할 제안값이다. */
@Entity
@Table(name = "plan_policies")
public class PlanPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String code;          // FREE / PREMIUM

    @Column(nullable = false)
    private Integer version;

    @Column(name = "limits_json", nullable = false)
    private String limitsJson;

    @Column(name = "features_json", nullable = false)
    private String featuresJson;

    protected PlanPolicy() {}

    public String getCode() { return code; }
    public Integer getVersion() { return version; }
    public String getLimitsJson() { return limitsJson; }
    public String getFeaturesJson() { return featuresJson; }
}
