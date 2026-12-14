package com.loveapp.couple.archive.application;

import com.loveapp.couple.archive.domain.ArchiveSnapshotRepository;
import com.loveapp.couple.archive.domain.AssetGrantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Archive 삭제 (스펙 5.2): 본인 접근권과 본인 전용 데이터만 삭제한다.
 * 상대가 정당하게 보유한 공동 사본(상대의 grant)은 건드리지 않는다.
 */
@Service
public class ArchiveCommandService {

    private final ArchiveSnapshotRepository archiveRepository;
    private final AssetGrantRepository grantRepository;
    private final ArchiveQueryService archiveQueryService;

    public ArchiveCommandService(ArchiveSnapshotRepository archiveRepository,
                                 AssetGrantRepository grantRepository,
                                 ArchiveQueryService archiveQueryService) {
        this.archiveRepository = archiveRepository;
        this.grantRepository = grantRepository;
        this.archiveQueryService = archiveQueryService;
    }

    @Transactional
    public void delete(long userId, long archiveId) {
        var archive = archiveQueryService.requireOwn(userId, archiveId);
        grantRepository.revokeAllByArchiveId(archive.getId());
        archive.delete();
        // 모든 grant가 해제되고 보존 사유가 없는 객체의 물리 삭제는 청소 배치 몫 (스펙 22.4)
    }
}
