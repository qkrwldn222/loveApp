package com.loveapp.couple.question.application.query;

/** 커플 차원별 신호 집계 (내부용). min/max만 — 개인 귀속 없음. */
public class DimensionAggregate {
    private String dimension;
    private int userCount;
    private double minAvg;
    private double maxAvg;

    public String getDimension() { return dimension; }
    public int getUserCount() { return userCount; }
    public double getMinAvg() { return minAvg; }
    public double getMaxAvg() { return maxAvg; }
}
