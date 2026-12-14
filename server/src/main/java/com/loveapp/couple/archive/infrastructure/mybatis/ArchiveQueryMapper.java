package com.loveapp.couple.archive.infrastructure.mybatis;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface ArchiveQueryMapper {

    /** grant 대상 수집용 — 종료 시점의 couple 공동 READY asset. */
    List<Long> findCoupleReadyAssetIds(@Param("coupleId") long coupleId);

    class ArchiveMemoryRow {
        private Long memoryId;
        private String title;
        private LocalDate occurredOn;
        private String caption;
        private String placeName;
        private Integer assetCount;

        public Long getMemoryId() { return memoryId; }
        public String getTitle() { return title; }
        public LocalDate getOccurredOn() { return occurredOn; }
        public String getCaption() { return caption; }
        public String getPlaceName() { return placeName; }
        public Integer getAssetCount() { return assetCount; }
    }

    /** 공동 Memory 읽기 전용 목록 (스펙 5.2: 공동 데이터는 양쪽 열람). */
    List<ArchiveMemoryRow> findArchiveMemories(@Param("coupleId") long coupleId);

    class ArchiveAssetRow {
        private Long assetId;
        private String storageKey;

        public Long getAssetId() { return assetId; }
        public String storageKey() { return storageKey; }
    }

    /** archive grant가 살아있는 asset만 반환한다 — grant 해제 시 자동 차단. */
    List<ArchiveAssetRow> findGrantedMemoryAssets(@Param("memoryId") long memoryId,
                                                  @Param("archiveId") long archiveId);

    /**
     * 본인이 작성한 개인 메모만 (스펙 5.2: 상대의 개인 답변·메모는 내 Archive에 포함하지 않음).
     * ownerUserId 조건이 없는 변형을 만들지 않는다.
     */
    String findMyNoteInArchive(@Param("memoryId") long memoryId,
                               @Param("ownerUserId") long ownerUserId);
}
