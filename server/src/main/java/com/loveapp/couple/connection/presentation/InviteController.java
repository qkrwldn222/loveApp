package com.loveapp.couple.connection.presentation;

import com.loveapp.couple.connection.application.InviteCommandService;
import com.loveapp.couple.connection.application.InviteQueryService;
import com.loveapp.couple.connection.application.command.AcceptInviteCommand;
import com.loveapp.couple.connection.application.command.AcceptInviteResult;
import com.loveapp.couple.connection.application.command.CreateInviteCommand;
import com.loveapp.couple.connection.application.command.CreateInviteResult;
import com.loveapp.couple.connection.application.query.InvitePreviewView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/couple-invites")
public class InviteController {

    private final InviteCommandService commandService;
    private final InviteQueryService queryService;

    public InviteController(InviteCommandService commandService, InviteQueryService queryService) {
        this.commandService = commandService;
        this.queryService = queryService;
    }

    public record CodeRequest(@NotBlank @Pattern(regexp = "\\d{6}") String code) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateInviteResult create(@AuthenticationPrincipal Long userId) {
        return commandService.createInvite(new CreateInviteCommand(userId));
    }

    /** 로그인 전 접근 가능 (스펙 3.3). */
    @GetMapping("/{token}/preview")
    public InvitePreviewView previewByToken(@PathVariable String token) {
        return queryService.previewByToken(token);
    }

    @PostMapping("/code/preview")
    public InvitePreviewView previewByCode(@Valid @RequestBody CodeRequest request) {
        return queryService.previewByCode(request.code());
    }

    @PostMapping("/{token}/accept")
    public AcceptInviteResult acceptByToken(@AuthenticationPrincipal Long userId,
                                            @PathVariable String token) {
        return commandService.accept(AcceptInviteCommand.byToken(userId, token));
    }

    @PostMapping("/code/accept")
    public AcceptInviteResult acceptByCode(@AuthenticationPrincipal Long userId,
                                           @Valid @RequestBody CodeRequest request) {
        return commandService.accept(AcceptInviteCommand.byCode(userId, request.code()));
    }

    @DeleteMapping("/{inviteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal Long userId, @PathVariable long inviteId) {
        commandService.cancel(userId, inviteId);
    }
}
