package com.loveapp.couple.archive.presentation;

import com.loveapp.couple.archive.application.ArchiveCommandService;
import com.loveapp.couple.archive.application.ArchiveQueryService;
import com.loveapp.couple.archive.application.DisconnectService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ArchiveController {

    private final DisconnectService disconnectService;
    private final ArchiveQueryService queryService;
    private final ArchiveCommandService commandService;

    public ArchiveController(DisconnectService disconnectService,
                             ArchiveQueryService queryService,
                             ArchiveCommandService commandService) {
        this.disconnectService = disconnectService;
        this.queryService = queryService;
        this.commandService = commandService;
    }

    public record DisconnectRequest(boolean blockPartner) {}

    /** 연결 종료 (스펙 10.2). TODO(출시 전): 비밀번호/생체 최종 인증 단계 추가 (스펙 5.1). */
    @PostMapping("/couples/current/disconnect")
    public DisconnectService.DisconnectResult disconnect(@AuthenticationPrincipal Long userId,
                                                         @RequestBody(required = false) DisconnectRequest req) {
        boolean block = req != null && req.blockPartner();
        return disconnectService.disconnect(new DisconnectService.DisconnectCommand(userId, block));
    }

    @GetMapping("/me/archives")
    public List<ArchiveQueryService.ArchiveListItem> list(@AuthenticationPrincipal Long userId) {
        return queryService.list(userId);
    }

    @GetMapping("/me/archives/{archiveId}")
    public ArchiveQueryService.ArchiveDetail detail(@AuthenticationPrincipal Long userId,
                                                    @PathVariable long archiveId) {
        return queryService.detail(userId, archiveId);
    }

    @GetMapping("/me/archives/{archiveId}/memories/{memoryId}")
    public ArchiveQueryService.ArchiveMemoryDetail memory(@AuthenticationPrincipal Long userId,
                                                          @PathVariable long archiveId,
                                                          @PathVariable long memoryId) {
        return queryService.memoryDetail(userId, archiveId, memoryId);
    }

    @PostMapping("/me/archives/{archiveId}/export")
    public ArchiveQueryService.ArchiveDetail export(@AuthenticationPrincipal Long userId,
                                                    @PathVariable long archiveId) {
        return queryService.export(userId, archiveId);
    }

    @DeleteMapping("/me/archives/{archiveId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long userId, @PathVariable long archiveId) {
        commandService.delete(userId, archiveId);
    }
}
