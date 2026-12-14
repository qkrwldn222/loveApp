package com.loveapp.couple.memory.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.media.application.port.MediaAccessPort;
import com.loveapp.couple.memory.application.port.MemoryAccessPort;
import com.loveapp.couple.memory.application.query.MemoryViews;
import com.loveapp.couple.memory.infrastructure.mybatis.MemoryQueryMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemoryQueryService implements MemoryAccessPort {

    private final MemoryQueryMapper mapper;
    private final CoupleAccessPort coupleAccessPort;
    private final MediaAccessPort mediaAccessPort;

    public MemoryQueryService(MemoryQueryMapper mapper,
                              CoupleAccessPort coupleAccessPort,
                              MediaAccessPort mediaAccessPort) {
        this.mapper = mapper;
        this.coupleAccessPort = coupleAccessPort;
        this.mediaAccessPort = mediaAccessPort;
    }

    public List<MemoryViews.MemoryListItem> getMemories(long userId) {
        long coupleId = requireCoupleId(userId);
        List<MemoryViews.MemoryListItem> items = mapper.findMemories(coupleId);
        items.forEach(this::signCover);
        return items;
    }

    public MemoryViews.MemoryDetail getMemoryDetail(long userId, long memoryId) {
        long coupleId = requireCoupleId(userId);
        MemoryViews.MemoryListItem header = mapper.findMemoryHeader(coupleId, memoryId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "memory not found"));

        List<MemoryViews.AssetItem> assets = mapper.findMemoryAssets(memoryId);
        assets.forEach(a -> a.setUrl(mediaAccessPort.presignGet(a.storageKey())));

        return new MemoryViews.MemoryDetail(
                header.getMemoryId(), header.getTitle(), header.getOccurredOn(), header.getCaption(),
                assets, mapper.findMemoryPlaceNames(memoryId),
                mapper.findMyNote(memoryId, userId).orElse(null));
    }

    /** OUR STORY: 타임라인(Memory) + 오늘의 한 장 (스펙 4.10). */
    public record StoryView(List<MemoryViews.MemoryListItem> timeline,
                            List<MemoryViews.DailyPhotoItem> dailyPhotos) {}

    public StoryView getStory(long userId) {
        long coupleId = requireCoupleId(userId);
        List<MemoryViews.MemoryListItem> timeline = mapper.findMemories(coupleId);
        timeline.forEach(this::signCover);
        List<MemoryViews.DailyPhotoItem> daily = mapper.findDailyPhotos(coupleId);
        daily.forEach(d -> d.setUrl(mediaAccessPort.presignGet(d.storageKey())));
        return new StoryView(timeline, daily);
    }

    public List<MemoryViews.MapPlaceItem> getMap(long userId) {
        return mapper.findMapPlaces(requireCoupleId(userId));
    }

    // ── MemoryAccessPort (film 모듈용) ────────────────────

    @Override
    public List<FilmSourceAsset> findFilmSourceAssets(long coupleId) {
        return mapper.findFilmSourceAssets(coupleId).stream()
                .map(r -> new FilmSourceAsset(r.getAssetId(), r.getMemoryId(),
                        r.getMemoryTitle(), r.getOccurredOn()))
                .toList();
    }

    private void signCover(MemoryViews.MemoryListItem item) {
        if (item.coverStorageKey() != null) {
            item.setCoverUrl(mediaAccessPort.presignGet(item.coverStorageKey()));
        }
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
