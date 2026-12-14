package com.loveapp.couple.memory.application.query;

import java.time.LocalDate;
import java.util.List;

/** memory 읽기 모델 모음. MyBatis가 내부 static 클래스에 직접 매핑한다. */
public final class MemoryViews {

    private MemoryViews() {}

    public static class MemoryListItem {
        private Long memoryId;
        private String title;
        private LocalDate occurredOn;
        private String caption;
        private String coverStorageKey;   // 내부용 — 응답 직전 presigned URL로 변환
        private Integer assetCount;
        private String placeName;
        private String coverUrl;          // service가 채운다

        public Long getMemoryId() { return memoryId; }
        public String getTitle() { return title; }
        public LocalDate getOccurredOn() { return occurredOn; }
        public String getCaption() { return caption; }
        public Integer getAssetCount() { return assetCount; }
        public String getPlaceName() { return placeName; }
        public String getCoverUrl() { return coverUrl; }

        public String coverStorageKey() { return coverStorageKey; }
        public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    }

    public static class AssetItem {
        private Long assetId;
        private String storageKey;
        private Integer sequence;
        private String url;               // service가 채운다

        public Long getAssetId() { return assetId; }
        public Integer getSequence() { return sequence; }
        public String getUrl() { return url; }

        public String storageKey() { return storageKey; }
        public void setUrl(String url) { this.url = url; }
    }

    /** myNote는 요청자 본인의 개인 메모. 상대의 메모는 어떤 필드로도 노출하지 않는다. */
    public record MemoryDetail(Long memoryId, String title, LocalDate occurredOn, String caption,
                               List<AssetItem> assets, List<String> places, String myNote) {}

    public static class DailyPhotoItem {
        private LocalDate photoOn;
        private Long assetId;
        private Long memoryId;
        private String storageKey;
        private String url;               // service가 채운다

        public LocalDate getPhotoOn() { return photoOn; }
        public Long getAssetId() { return assetId; }
        public Long getMemoryId() { return memoryId; }
        public String getUrl() { return url; }

        public String storageKey() { return storageKey; }
        public void setUrl(String url) { this.url = url; }
    }

    public static class FilmSourceRow {
        private Long assetId;
        private Long memoryId;
        private String memoryTitle;
        private LocalDate occurredOn;

        public Long getAssetId() { return assetId; }
        public Long getMemoryId() { return memoryId; }
        public String getMemoryTitle() { return memoryTitle; }
        public LocalDate getOccurredOn() { return occurredOn; }
    }

    public static class MapPlaceItem {
        private Long placeId;
        private String name;
        private Integer memoryCount;
        private LocalDate lastVisitedOn;
        private Double lat;
        private Double lng;
        private String categoryLabel;

        public Long getPlaceId() { return placeId; }
        public String getName() { return name; }
        public Integer getMemoryCount() { return memoryCount; }
        public LocalDate getLastVisitedOn() { return lastVisitedOn; }
        public Double getLat() { return lat; }
        public Double getLng() { return lng; }
        public String getCategoryLabel() { return categoryLabel; }
    }
}
