package com.loveapp.couple.memory.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.media.application.port.MediaAccessPort;
import com.loveapp.couple.notification.application.port.NotificationPort;
import com.loveapp.couple.question.application.port.PreferenceSignalPort;
import com.loveapp.couple.memory.application.command.*;
import com.loveapp.couple.memory.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MemoryCommandService {

    private final MemoryRepository memoryRepository;
    private final MemoryAssetRepository memoryAssetRepository;
    private final PlaceRepository placeRepository;
    private final MemoryPlaceRepository memoryPlaceRepository;
    private final DailyPhotoRepository dailyPhotoRepository;
    private final MemoryNoteRepository memoryNoteRepository;
    private final MemoryRatingRepository memoryRatingRepository;
    private final CalendarService calendarService;
    private final CoupleAccessPort coupleAccessPort;       // port로만 접근
    private final MediaAccessPort mediaAccessPort;         // port로만 접근
    private final PreferenceSignalPort preferenceSignalPort;
    private final NotificationPort notificationPort;

    public MemoryCommandService(MemoryRepository memoryRepository,
                                MemoryAssetRepository memoryAssetRepository,
                                PlaceRepository placeRepository,
                                MemoryPlaceRepository memoryPlaceRepository,
                                DailyPhotoRepository dailyPhotoRepository,
                                MemoryNoteRepository memoryNoteRepository,
                                MemoryRatingRepository memoryRatingRepository,
                                CalendarService calendarService,
                                CoupleAccessPort coupleAccessPort,
                                MediaAccessPort mediaAccessPort,
                                PreferenceSignalPort preferenceSignalPort,
                                NotificationPort notificationPort) {
        this.memoryRepository = memoryRepository;
        this.memoryAssetRepository = memoryAssetRepository;
        this.placeRepository = placeRepository;
        this.memoryPlaceRepository = memoryPlaceRepository;
        this.dailyPhotoRepository = dailyPhotoRepository;
        this.memoryNoteRepository = memoryNoteRepository;
        this.memoryRatingRepository = memoryRatingRepository;
        this.calendarService = calendarService;
        this.coupleAccessPort = coupleAccessPort;
        this.mediaAccessPort = mediaAccessPort;
        this.preferenceSignalPort = preferenceSignalPort;
        this.notificationPort = notificationPort;
    }

    @Transactional
    public CreateMemoryResult create(CreateMemoryCommand cmd) {
        long coupleId = requireActiveCoupleId(cmd.requesterId());

        // asset 전부가 이 couple 소유 READY인지 media port로 검증
        List<Long> assetIds = cmd.assetIds() == null ? List.of() : cmd.assetIds();
        mediaAccessPort.validateReadyAssets(coupleId, assetIds);

        Memory memory = memoryRepository.save(new Memory(
                coupleId, cmd.title(), cmd.occurredOn(), cmd.caption(), cmd.requesterId()));

        for (int i = 0; i < assetIds.size(); i++) {
            memoryAssetRepository.save(new MemoryAsset(memory.getId(), assetIds.get(i), i));
        }

        int seq = 0;
        String firstDateCategory = null;
        if (cmd.places() != null) {
            for (var in : cmd.places()) {
                if (in.name() == null || in.name().isBlank()) continue;
                Place place = placeRepository.save(Place.fromSearch(
                        in.provider(), in.providerPlaceId(), in.name().trim(),
                        in.lat(), in.lng(), in.categoryLabel(), in.dateCategory()));
                if (firstDateCategory == null) firstDateCategory = place.getDateCategory();
                memoryPlaceRepository.save(new MemoryPlace(memory.getId(), place.getId(), seq++));
            }
        }
        if (cmd.placeNames() != null) {
            for (String name : cmd.placeNames()) {
                if (name == null || name.isBlank()) continue;
                Place place = placeRepository.save(Place.manual(name.trim()));
                memoryPlaceRepository.save(new MemoryPlace(memory.getId(), place.getId(), seq++));
            }
        }

        // 상대에게 새 추억 알림 — 제목·캡션은 body에 담지 않는다 (스펙 8장: 알림에 민감정보 금지)
        coupleAccessPort.findPartnerId(coupleId, cmd.requesterId()).ifPresent(partnerId ->
                notificationPort.publish(new NotificationPort.PublishNotificationCommand(
                        partnerId, coupleId, "MEMORY_CREATED",
                        "새 추억이 도착했어요 📸",
                        "함께한 순간이 기록됐어요. 열어볼까요?",
                        "{\"screen\":\"Memories\",\"memoryId\":" + memory.getId() + "}")));

        // 캘린더 약속에서 이어진 기록이면 약속을 RECORDED로 연결
        if (cmd.eventId() != null) {
            calendarService.attachMemory(coupleId, cmd.eventId(), memory.getId());
        }

        // 개인 평가 (비공개) → 장소 카테고리 취향 신호로 추천에 반영
        if (cmd.myRating() != null) {
            saveRating(memory.getId(), coupleId, cmd.requesterId(), cmd.myRating(), firstDateCategory);
        }

        // 오늘의 한 장: 같은 날짜에 이미 있으면 교체 (하루 한 장 — PK가 강제)
        if (cmd.dailyPhotoAssetId() != null) {
            if (!assetIds.contains(cmd.dailyPhotoAssetId())) {
                throw new ApiException(ErrorCode.INVALID_REQUEST, "daily photo must be one of the memory assets");
            }
            dailyPhotoRepository.findById(new DailyPhoto.Pk(coupleId, cmd.occurredOn()))
                    .ifPresentOrElse(
                            existing -> existing.replace(cmd.dailyPhotoAssetId(), memory.getId(), cmd.requesterId()),
                            () -> dailyPhotoRepository.save(new DailyPhoto(
                                    coupleId, cmd.occurredOn(), cmd.dailyPhotoAssetId(),
                                    memory.getId(), cmd.requesterId())));
        }

        return new CreateMemoryResult(memory.getId());
    }

    @Transactional
    public void update(UpdateMemoryCommand cmd) {
        Memory memory = requireOwnMemory(cmd.requesterId(), cmd.memoryId());
        memory.update(cmd.title(), cmd.occurredOn(), cmd.caption());
    }

    /**
     * Memory 삭제 + 고아 asset 정리 (스펙 22.3).
     * 이 memory에만 속한 asset은 영구 삭제하고 누적 quota를 회복한다.
     * TODO(추후): 휴지통 7일 보관 도입 시 지연 삭제로 전환.
     */
    @Transactional
    public void delete(long requesterId, long memoryId) {
        Memory memory = requireOwnMemory(requesterId, memoryId);

        // 이 memory에서 지정한 오늘의 한 장도 함께 내린다
        dailyPhotoRepository.deleteByMemoryId(memoryId);
        List<Long> orphans = memoryAssetRepository.findOrphanAssetIds(memoryId);

        memory.delete();
        mediaAccessPort.deleteAssets(memory.getCoupleId(), orphans);
    }

    /** 다녀온 뒤 개인 평가 upsert — 비공개이며 추천 학습에만 쓴다. */
    @Transactional
    public void rateMemory(long requesterId, long memoryId, int rating) {
        Memory memory = requireOwnMemory(requesterId, memoryId);
        String category = memoryRatingRepository.findFirstDateCategory(memoryId);
        saveRating(memoryId, memory.getCoupleId(), requesterId, rating, category);
    }

    private void saveRating(long memoryId, long coupleId, long userId, int rating, String dateCategory) {
        if (rating < 1 || rating > 5) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "평가는 1~5 사이여야 해요");
        }
        memoryRatingRepository.findById(new MemoryRating.Pk(memoryId, userId))
                .ifPresentOrElse(
                        r -> r.change(rating),
                        () -> memoryRatingRepository.save(new MemoryRating(memoryId, userId, rating)));
        if (dateCategory != null) {
            // 1~5 → -1..1 (스펙 11.2: 부정 하나로 영구 배제하지 않는다 — 신호 누적 평균으로 반영)
            preferenceSignalPort.record(new PreferenceSignalPort.RecordSignalCommand(
                    userId, coupleId, "CAT_" + dateCategory, (rating - 3) / 2.0, "FEEDBACK"));
        }
    }

    /** 작성자별 개인 메모 upsert. 항상 PRIVATE — 상대에게 노출되지 않는다 (스펙 4.8). */
    @Transactional
    public void upsertMyNote(long requesterId, long memoryId, String body) {
        requireOwnMemory(requesterId, memoryId);
        memoryNoteRepository.findByMemoryIdAndAuthorId(memoryId, requesterId)
                .ifPresentOrElse(
                        note -> note.updateBody(body),
                        () -> memoryNoteRepository.save(new MemoryNote(memoryId, requesterId, body)));
    }

    private Memory requireOwnMemory(long requesterId, long memoryId) {
        long coupleId = requireActiveCoupleId(requesterId);
        return memoryRepository.findByIdAndCoupleIdAndStatus(memoryId, coupleId, "PUBLISHED")
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "memory not found"));
    }

    private long requireActiveCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
