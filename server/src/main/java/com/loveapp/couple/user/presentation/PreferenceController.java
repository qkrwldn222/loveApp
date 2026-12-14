package com.loveapp.couple.user.presentation;

import com.loveapp.couple.user.application.UserPreferenceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/preferences")
public class PreferenceController {

    private final UserPreferenceService service;

    public PreferenceController(UserPreferenceService service) {
        this.service = service;
    }

    public record UpdateRequest(@NotBlank String themeId, Long expectedRevision) {}

    @GetMapping
    public UserPreferenceService.PreferenceView get(@AuthenticationPrincipal Long userId) {
        return service.get(userId);
    }

    @PatchMapping
    public UserPreferenceService.PreferenceView update(@AuthenticationPrincipal Long userId,
                                                       @Valid @RequestBody UpdateRequest req) {
        return service.update(new UserPreferenceService.UpdateThemeCommand(
                userId, req.themeId(), req.expectedRevision()));
    }
}
