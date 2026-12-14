package com.loveapp.couple.film.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.film.domain.FilmProject;
import com.loveapp.couple.film.domain.FilmProjectRepository;
import com.loveapp.couple.film.domain.FilmRevision;
import com.loveapp.couple.film.domain.FilmRevisionRepository;
import com.loveapp.couple.media.application.port.MediaAccessPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FilmQueryService {

    private final FilmProjectRepository projectRepository;
    private final FilmRevisionRepository revisionRepository;
    private final CoupleAccessPort coupleAccessPort;
    private final MediaAccessPort mediaAccessPort;
    private final ObjectMapper objectMapper;

    public FilmQueryService(FilmProjectRepository projectRepository,
                            FilmRevisionRepository revisionRepository,
                            CoupleAccessPort coupleAccessPort,
                            MediaAccessPort mediaAccessPort,
                            ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.revisionRepository = revisionRepository;
        this.coupleAccessPort = coupleAccessPort;
        this.mediaAccessPort = mediaAccessPort;
        this.objectMapper = objectMapper;
    }

    public record FilmListItem(long projectId, String title, int currentRevision) {}

    /** 재생용 장면: EDL + 조회 시점에 발급한 짧은 만료 URL (스펙 32.1). */
    public record PlayableScene(long assetId, String caption, String captionSub, String url) {}

    public record FilmDetail(long projectId, String title, int revision, String template,
                             String canvas, String transition,
                             long sceneDurationMs, long totalDurationMs,
                             List<PlayableScene> scenes) {}

    @Transactional(readOnly = true)
    public List<FilmListItem> list(long userId) {
        long coupleId = requireCoupleId(userId);
        return projectRepository.findByCoupleIdAndStatusOrderByIdDesc(coupleId, "ACTIVE").stream()
                .map(p -> new FilmListItem(p.getId(), p.getTitle(), p.getCurrentRevision()))
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmDetail detail(long userId, long projectId) {
        long coupleId = requireCoupleId(userId);
        FilmProject project = projectRepository.findByIdAndCoupleIdAndStatus(projectId, coupleId, "ACTIVE")
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "film not found"));
        FilmRevision revision = revisionRepository
                .findByProjectIdAndRevision(project.getId(), project.getCurrentRevision())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "film revision not found"));

        Edl edl = parse(revision.getEdlJson());

        // asset이 여전히 이 couple 소유 READY인지 재검증한 뒤 URL 발급 (원본 삭제 대비 — 스펙 32.2)
        List<Long> assetIds = edl.scenes().stream().map(Edl.Scene::assetId).toList();
        var refs = mediaAccessPort.validateReadyAssets(coupleId, assetIds);
        var keyByAsset = refs.stream()
                .collect(java.util.stream.Collectors.toMap(
                        MediaAccessPort.AssetRef::assetId, MediaAccessPort.AssetRef::storageKey));

        List<PlayableScene> scenes = edl.scenes().stream()
                .map(s -> new PlayableScene(s.assetId(), s.caption(), s.captionSub(),
                        mediaAccessPort.presignGet(keyByAsset.get(s.assetId()))))
                .toList();

        return new FilmDetail(project.getId(), project.getTitle(), revision.getRevision(),
                edl.template(), edl.canvas(), edl.transition(),
                edl.sceneDurationMs(), edl.totalDurationMs(), scenes);
    }

    private Edl parse(String json) {
        try {
            return objectMapper.readValue(json, Edl.class);
        } catch (Exception e) {
            throw new IllegalStateException("EDL parse failed", e);
        }
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
