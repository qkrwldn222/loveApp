package com.loveapp.couple.film.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.film.domain.FilmProject;
import com.loveapp.couple.film.domain.FilmProjectRepository;
import com.loveapp.couple.film.domain.FilmRevision;
import com.loveapp.couple.film.domain.FilmRevisionRepository;
import com.loveapp.couple.memory.application.port.MemoryAccessPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FilmCommandService {

    private final FilmProjectRepository projectRepository;
    private final FilmRevisionRepository revisionRepository;
    private final CoupleAccessPort coupleAccessPort;
    private final MemoryAccessPort memoryAccessPort;
    private final FilmPlanner planner;
    private final ObjectMapper objectMapper;

    public FilmCommandService(FilmProjectRepository projectRepository,
                              FilmRevisionRepository revisionRepository,
                              CoupleAccessPort coupleAccessPort,
                              MemoryAccessPort memoryAccessPort,
                              FilmPlanner planner,
                              ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.revisionRepository = revisionRepository;
        this.coupleAccessPort = coupleAccessPort;
        this.memoryAccessPort = memoryAccessPort;
        this.planner = planner;
        this.objectMapper = objectMapper;
    }

    public record CreateFilmCommand(long requesterId, String title) {}

    public record CreateFilmResult(long projectId, int revision, int sceneCount) {}

    /**
     * 자동 회고 초안 생성 (스펙 28.1). 사용자가 진입할 때만 실행한다 —
     * 백그라운드에서 무작위로 만들지 않는다.
     */
    @Transactional
    public CreateFilmResult create(CreateFilmCommand cmd) {
        long coupleId = coupleAccessPort.findActiveCoupleId(cmd.requesterId())
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));

        Edl edl = planner.plan(memoryAccessPort.findFilmSourceAssets(coupleId));
        if (edl == null) {
            throw new ApiException(ErrorCode.INVALID_REQUEST,
                    "최소 " + FilmPlanner.MIN_PHOTOS + "장의 사진이 필요해요");
        }

        FilmProject project = projectRepository.save(new FilmProject(
                coupleId, cmd.requesterId(),
                cmd.title() == null || cmd.title().isBlank() ? "우리의 이야기" : cmd.title().trim()));
        revisionRepository.save(new FilmRevision(project.getId(), 1, toJson(edl), cmd.requesterId()));

        return new CreateFilmResult(project.getId(), 1, edl.scenes().size());
    }

    private String toJson(Edl edl) {
        try {
            return objectMapper.writeValueAsString(edl);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("EDL serialization failed", e);
        }
    }
}
