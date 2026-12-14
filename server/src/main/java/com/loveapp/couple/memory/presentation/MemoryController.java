package com.loveapp.couple.memory.presentation;

import com.loveapp.couple.memory.application.MemoryCommandService;
import com.loveapp.couple.memory.application.MemoryQueryService;
import com.loveapp.couple.memory.application.command.*;
import com.loveapp.couple.memory.application.query.MemoryViews;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/couples/current")
public class MemoryController {

    private final MemoryCommandService commandService;
    private final MemoryQueryService queryService;

    public MemoryController(MemoryCommandService commandService, MemoryQueryService queryService) {
        this.commandService = commandService;
        this.queryService = queryService;
    }

    public record CreateMemoryRequest(
            @NotBlank @Size(max = 100) String title,
            @NotNull LocalDate occurredOn,
            @Size(max = 500) String caption,
            @Size(max = 10) List<Long> assetIds,          // Free 요금제: 한 번에 최대 10장 (스펙 20.1)
            @Size(max = 5) List<String> placeNames,
            Long dailyPhotoAssetId,
            @Size(max = 5) List<CreateMemoryCommand.PlaceInput> places,
            Long eventId,
            Integer myRating) {}

    public record UpdateMemoryRequest(
            @Size(max = 100) String title,
            LocalDate occurredOn,
            @Size(max = 500) String caption) {}

    @PostMapping("/memories")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateMemoryResult create(@AuthenticationPrincipal Long userId,
                                     @Valid @RequestBody CreateMemoryRequest req) {
        return commandService.create(new CreateMemoryCommand(
                userId, req.title(), req.occurredOn(), req.caption(),
                req.assetIds(), req.placeNames(), req.dailyPhotoAssetId(),
                req.places(), req.eventId(), req.myRating()));
    }

    @GetMapping("/memories")
    public List<MemoryViews.MemoryListItem> list(@AuthenticationPrincipal Long userId) {
        return queryService.getMemories(userId);
    }

    @GetMapping("/memories/{memoryId}")
    public MemoryViews.MemoryDetail detail(@AuthenticationPrincipal Long userId,
                                           @PathVariable long memoryId) {
        return queryService.getMemoryDetail(userId, memoryId);
    }

    @PatchMapping("/memories/{memoryId}")
    public MemoryViews.MemoryDetail update(@AuthenticationPrincipal Long userId,
                                           @PathVariable long memoryId,
                                           @Valid @RequestBody UpdateMemoryRequest req) {
        commandService.update(new UpdateMemoryCommand(
                userId, memoryId, req.title(), req.occurredOn(), req.caption()));
        return queryService.getMemoryDetail(userId, memoryId);
    }

    @DeleteMapping("/memories/{memoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long userId, @PathVariable long memoryId) {
        commandService.delete(userId, memoryId);
    }

    public record MyRatingRequest(@NotNull Integer rating) {}

    /** 개인 평가 — 비공개, 추천 학습 전용. */
    @PutMapping("/memories/{memoryId}/my-rating")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(@AuthenticationPrincipal Long userId,
                     @PathVariable long memoryId,
                     @Valid @RequestBody MyRatingRequest req) {
        commandService.rateMemory(userId, memoryId, req.rating());
    }

    public record MyNoteRequest(@NotBlank @Size(max = 1000) String body) {}

    /** 개인 메모 upsert — 항상 본인 것만. 상대 메모 조회/수정 API는 존재하지 않는다 (스펙 4.8). */
    @PutMapping("/memories/{memoryId}/my-note")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void upsertMyNote(@AuthenticationPrincipal Long userId,
                             @PathVariable long memoryId,
                             @Valid @RequestBody MyNoteRequest req) {
        commandService.upsertMyNote(userId, memoryId, req.body());
    }

    @GetMapping("/story")
    public MemoryQueryService.StoryView story(@AuthenticationPrincipal Long userId) {
        return queryService.getStory(userId);
    }

    @GetMapping("/map")
    public List<MemoryViews.MapPlaceItem> map(@AuthenticationPrincipal Long userId) {
        return queryService.getMap(userId);
    }
}
