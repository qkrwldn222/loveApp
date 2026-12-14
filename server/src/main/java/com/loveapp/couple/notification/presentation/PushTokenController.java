package com.loveapp.couple.notification.presentation;

import com.loveapp.couple.notification.application.PushTokenCommandService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/push-tokens")
public class PushTokenController {

    private final PushTokenCommandService commandService;

    public PushTokenController(PushTokenCommandService commandService) {
        this.commandService = commandService;
    }

    public record RegisterRequest(@NotBlank @Size(max = 200) String token,
                                  @NotBlank @Pattern(regexp = "IOS|ANDROID") String platform) {}

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@AuthenticationPrincipal Long userId,
                         @Valid @RequestBody RegisterRequest req) {
        commandService.register(new PushTokenCommandService.RegisterTokenCommand(
                userId, req.token(), req.platform()));
    }
}
