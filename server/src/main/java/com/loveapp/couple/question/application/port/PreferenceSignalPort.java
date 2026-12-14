package com.loveapp.couple.question.application.port;

/**
 * 다른 모듈(date 등)이 취향 신호를 기록할 때 쓰는 유일한 진입점.
 * 신호 원값 조회는 제공하지 않는다 — 읽기는 추천 엔진의 read model(SQL)에서만.
 */
public interface PreferenceSignalPort {

    void record(RecordSignalCommand command);

    record RecordSignalCommand(long userId, long coupleId, String dimension,
                               double value, String source) {}

    /**
     * 커플 차원별 신호 집계 — 두 사람의 평균을 min/max로만 제공하며 개인 귀속이 없다.
     * Our Date DNA처럼 "둘 다 같은 방향"을 판정하는 용도로만 쓴다 (원값 조회는 여전히 미제공).
     */
    java.util.List<DimensionAggregateView> findCoupleDimensionAggregates(long coupleId);

    record DimensionAggregateView(String dimension, int userCount, double minAvg, double maxAvg) {}
}
