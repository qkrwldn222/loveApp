package com.loveapp.couple.user.presentation;

import com.loveapp.couple.user.application.UserCommandService;
import com.loveapp.couple.user.application.UserQueryService;
import com.loveapp.couple.user.application.query.MeView;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final UserQueryService userQueryService;
    private final UserCommandService userCommandService;

    public MeController(UserQueryService userQueryService, UserCommandService userCommandService) {
        this.userQueryService = userQueryService;
        this.userCommandService = userCommandService;
    }

    @GetMapping
    public MeView me(@AuthenticationPrincipal Long userId) {
        return userQueryService.getMe(userId);
    }

    public record UpdateProfileRequest(String displayName, java.time.LocalDate birthday, Long avatarAssetId) {}

    @org.springframework.web.bind.annotation.PatchMapping("/profile")
    public MeView updateProfile(@AuthenticationPrincipal Long userId,
                                @org.springframework.web.bind.annotation.RequestBody UpdateProfileRequest req) {
        userCommandService.updateProfile(userId, req.displayName(), req.birthday(), req.avatarAssetId());
        return userQueryService.getMe(userId);
    }

    /** 계정 삭제 — 활성 관계가 있으면 409 (먼저 연결 종료). */
    @org.springframework.web.bind.annotation.DeleteMapping
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void deleteMe(@AuthenticationPrincipal Long userId) {
        userCommandService.deleteAccount(userId);
    }
}
