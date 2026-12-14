package com.loveapp.couple.memory.infrastructure.mybatis;

import com.loveapp.couple.memory.application.query.MemoryViews;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface MemoryQueryMapper {

    java.util.List<com.loveapp.couple.memory.application.query.ExpenseRow> findExpensesInMonth(
            @org.apache.ibatis.annotations.Param("coupleId") long coupleId,
            @org.apache.ibatis.annotations.Param("from") java.time.LocalDate from,
            @org.apache.ibatis.annotations.Param("to") java.time.LocalDate to);


    List<MemoryViews.MemoryListItem> findMemories(@Param("coupleId") long coupleId);

    Optional<MemoryViews.MemoryListItem> findMemoryHeader(@Param("coupleId") long coupleId,
                                                          @Param("memoryId") long memoryId);

    List<MemoryViews.AssetItem> findMemoryAssets(@Param("memoryId") long memoryId);

    List<String> findMemoryPlaceNames(@Param("memoryId") long memoryId);

    /** 요청자 본인의 개인 메모만. authorId 조건이 없는 노트 조회는 만들지 않는다. */
    Optional<String> findMyNote(@Param("memoryId") long memoryId, @Param("authorId") long authorId);

    List<MemoryViews.DailyPhotoItem> findDailyPhotos(@Param("coupleId") long coupleId);

    List<MemoryViews.MapPlaceItem> findMapPlaces(@Param("coupleId") long coupleId);

    List<MemoryViews.FilmSourceRow> findFilmSourceAssets(@Param("coupleId") long coupleId);

    class BirthdayRow {
        private String displayName;
        private java.time.LocalDate birthday;

        public String getDisplayName() { return displayName; }
        public java.time.LocalDate getBirthday() { return birthday; }
    }

    /** 캘린더 표기용 커플 두 명의 생일 (공유 공개 정보). */
    List<BirthdayRow> findCoupleBirthdays(@Param("coupleId") long coupleId);
}
