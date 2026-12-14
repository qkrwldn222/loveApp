package com.loveapp.couple.archive.application;

import com.loveapp.couple.archive.domain.ArchiveSnapshot;
import com.loveapp.couple.archive.domain.ArchiveSnapshotRepository;
import com.loveapp.couple.archive.infrastructure.mybatis.ArchiveQueryMapper;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.media.application.port.MediaAccessPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Archive 읽기 전용 조회 (스펙 5.2).
 * 항상 owner 본인 조건으로만 조회한다 — archive ID를 알아도 타인은 접근 불가 (스펙 13.1-5).
 */
@Service
public class ArchiveQueryService {

    private final ArchiveSnapshotRepository archiveRepository;
    private final ArchiveQueryMapper mapper;
    private final MediaAccessPort mediaAccessPort;

    public ArchiveQueryService(ArchiveSnapshotRepository archiveRepository,
                               ArchiveQueryMapper mapper,
                               MediaAccessPort mediaAccessPort) {
        this.archiveRepository = archiveRepository;
        this.mapper = mapper;
        this.mediaAccessPort = mediaAccessPort;
    }

    public record ArchiveListItem(long archiveId, String title, LocalDate startedOn,
                                  OffsetDateTime endedAt, int memoryCount) {}

    public record ArchiveMemoryItem(long memoryId, String title, LocalDate occurredOn,
                                    String caption, String placeName, int assetCount) {}

    public record ArchiveMemoryDetail(long memoryId, String title, LocalDate occurredOn,
                                      String caption, List<String> photoUrls, String myNote) {}

    public record ArchiveDetail(long archiveId, String title, LocalDate startedOn,
                                OffsetDateTime endedAt, List<ArchiveMemoryItem> memories) {}

    @Transactional(readOnly = true)
    public List<ArchiveListItem> list(long userId) {
        return archiveRepository.findByOwnerUserIdAndStatusOrderByIdDesc(userId, "ACTIVE").stream()
                .map(a -> new ArchiveListItem(a.getId(), a.getTitle(), a.getStartedOn(), a.getEndedAt(),
                        mapper.findArchiveMemories(a.getSourceCoupleId()).size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ArchiveDetail detail(long userId, long archiveId) {
        ArchiveSnapshot archive = requireOwn(userId, archiveId);
        List<ArchiveMemoryItem> memories = mapper.findArchiveMemories(archive.getSourceCoupleId()).stream()
                .map(r -> new ArchiveMemoryItem(r.getMemoryId(), r.getTitle(), r.getOccurredOn(),
                        r.getCaption(), r.getPlaceName(), r.getAssetCount()))
                .toList();
        return new ArchiveDetail(archive.getId(), archive.getTitle(), archive.getStartedOn(),
                archive.getEndedAt(), memories);
    }

    @Transactional(readOnly = true)
    public ArchiveMemoryDetail memoryDetail(long userId, long archiveId, long memoryId) {
        ArchiveSnapshot archive = requireOwn(userId, archiveId);
        var header = mapper.findArchiveMemories(archive.getSourceCoupleId()).stream()
                .filter(m -> m.getMemoryId().equals(memoryId))
                .findFirst()
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "memory not found"));

        List<String> urls = mapper.findGrantedMemoryAssets(memoryId, archive.getId()).stream()
                .map(a -> mediaAccessPort.presignGet(a.storageKey()))
                .toList();
        // 개인 메모는 본인 것만 포함 — 상대 메모는 조회 경로 자체가 없다 (스펙 5.2)
        String myNote = mapper.findMyNoteInArchive(memoryId, userId);

        return new ArchiveMemoryDetail(header.getMemoryId(), header.getTitle(), header.getOccurredOn(),
                header.getCaption(), urls, myNote);
    }

    /** 기본 내보내기 (스펙 5.1) — v1은 동기 JSON. TODO: job queue + 짧은 유효기간 (스펙 20.1). */
    @Transactional(readOnly = true)
    public ArchiveDetail export(long userId, long archiveId) {
        return detail(userId, archiveId);
    }

    ArchiveSnapshot requireOwn(long userId, long archiveId) {
        return archiveRepository.findByIdAndOwnerUserIdAndStatus(archiveId, userId, "ACTIVE")
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "archive not found"));
    }
}
