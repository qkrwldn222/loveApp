package com.loveapp.couple.media.presentation;

import com.loveapp.couple.media.application.MediaCommandService;
import com.loveapp.couple.media.application.StorageQueryService;
import com.loveapp.couple.media.application.command.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class UploadController {

    private final MediaCommandService mediaCommandService;
    private final StorageQueryService storageQueryService;

    public UploadController(MediaCommandService mediaCommandService,
                            StorageQueryService storageQueryService) {
        this.mediaCommandService = mediaCommandService;
        this.storageQueryService = storageQueryService;
    }

    public record CreateIntentRequest(
            @NotBlank String contentType,
            @Positive @Max(100_000_000) long expectedBytes) {}

    @PostMapping("/couples/current/upload-intents")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateUploadIntentResult createIntent(@AuthenticationPrincipal Long userId,
                                                 @Valid @RequestBody CreateIntentRequest request) {
        return mediaCommandService.createIntent(
                new CreateUploadIntentCommand(userId, request.contentType(), request.expectedBytes()));
    }

    @PostMapping("/upload-intents/{intentId}/complete")
    public CompleteUploadResult complete(@AuthenticationPrincipal Long userId,
                                         @PathVariable long intentId) {
        return mediaCommandService.complete(new CompleteUploadCommand(userId, intentId));
    }

    @GetMapping("/couples/current/storage")
    public StorageQueryService.StorageView storage(@AuthenticationPrincipal Long userId) {
        return storageQueryService.getStorage(userId);
    }
}
