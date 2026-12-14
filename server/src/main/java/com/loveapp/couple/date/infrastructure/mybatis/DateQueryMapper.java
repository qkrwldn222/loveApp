package com.loveapp.couple.date.infrastructure.mybatis;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface DateQueryMapper {

    class CategoryHistory {
        private String category;
        private Integer completedCount;
        private LocalDate lastDoneOn;

        public String getCategory() { return category; }
        public Integer getCompletedCount() { return completedCount; }
        public LocalDate getLastDoneOn() { return lastDoneOn; }
    }

    /** 최근 완료 데이트의 카테고리별 횟수·최근성 (스펙 4.5). */
    List<CategoryHistory> findCompletedCategoryHistory(@Param("coupleId") long coupleId,
                                                       @Param("since") LocalDate since);

    class DimensionSignal {
        private String dimension;
        private Double avgValue;

        public String getDimension() { return dimension; }
        public Double getAvgValue() { return avgValue; }
    }

    /**
     * 개인별 취향 신호 평균 — 엔진 내부 전용. API 응답으로 노출 금지 (스펙 13.1).
     * 시간 감쇠는 v1에서 최근 180일 필터로 근사한다 (스펙 11.2).
     */
    List<DimensionSignal> findPersonalSignals(@Param("userId") long userId,
                                              @Param("since") LocalDate since);

    class CoupleCategorySignal {
        private String category;
        private Double avgValue;
        private Integer signalCount;

        public String getCategory() { return category; }
        public Double getAvgValue() { return avgValue; }
        public Integer getSignalCount() { return signalCount; }
    }

    /** DNA용: 카테고리별 커플 합산 피드백 — 개인값을 분리해서 반환하지 않는다 (스펙 13.1-3). */
    List<CoupleCategorySignal> findCoupleCategorySignals(@Param("coupleId") long coupleId);

    class VisitedPlaceRow {
        private String name;
        private String providerPlaceId;

        public String getName() { return name; }
        public String getProviderPlaceId() { return providerPlaceId; }
    }

    /** 코스 추천에서 '가봤던 곳 ♥' 표시용 — 공동 Memory 기반 방문 장소. */
    List<VisitedPlaceRow> findVisitedPlaces(@Param("coupleId") long coupleId);
}
