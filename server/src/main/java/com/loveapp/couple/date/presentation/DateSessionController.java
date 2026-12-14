package com.loveapp.couple.date.presentation;

import com.loveapp.couple.date.application.command.DateCommands.*;
import com.loveapp.couple.date.application.recommendation.SurveyAnswer;
import com.loveapp.couple.date.application.session.DateSessionCommandService;
import com.loveapp.couple.date.application.session.DateSessionQueryService;
import com.loveapp.couple.date.application.vote.DateVoteCommandService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/couples/current/date-sessions")
public class DateSessionController {

    private final DateSessionCommandService commandService;
    private final DateVoteCommandService voteService;
    private final DateSessionQueryService queryService;

    public DateSessionController(DateSessionCommandService commandService,
                                 DateVoteCommandService voteService,
                                 DateSessionQueryService queryService) {
        this.commandService = commandService;
        this.voteService = voteService;
        this.queryService = queryService;
    }

    public record CreateSessionRequest(@NotNull LocalDate scheduledFor, @NotBlank String timeSlot, String locationContext) {}

    public record VoteRequest(@NotBlank String voteType) {}

    public record RerollRequest(String reasonTag) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateSessionResult create(@AuthenticationPrincipal Long userId,
                                      @Valid @RequestBody CreateSessionRequest req) {
        return commandService.create(new CreateSessionCommand(userId, req.scheduledFor(), req.timeSlot(), req.locationContext()));
    }

    /** 홈 CTA용 진행 중 세션. 없으면 404. */
    @GetMapping("/active")
    public DateSessionQueryService.SessionView active(@AuthenticationPrincipal Long userId) {
        return queryService.getActiveSession(userId);
    }

    @GetMapping("/{sessionId}")
    public DateSessionQueryService.SessionView get(@AuthenticationPrincipal Long userId,
                                                   @PathVariable long sessionId) {
        return queryService.getSession(userId, sessionId);
    }

    @PutMapping("/{sessionId}/my-survey")
    public DateSessionQueryService.SessionView saveSurvey(@AuthenticationPrincipal Long userId,
                                                          @PathVariable long sessionId,
                                                          @Valid @RequestBody SurveyAnswer answer) {
        commandService.saveSurvey(new SaveSurveyCommand(userId, sessionId, answer));
        return queryService.getSession(userId, sessionId);
    }

    @PostMapping("/{sessionId}/submit")
    public DateSessionQueryService.SessionView submit(@AuthenticationPrincipal Long userId,
                                                      @PathVariable long sessionId) {
        commandService.submitSurvey(new SubmitSurveyCommand(userId, sessionId));
        return queryService.getSession(userId, sessionId);
    }

    @GetMapping("/{sessionId}/recommendations")
    public DateSessionQueryService.RecommendationsView recommendations(@AuthenticationPrincipal Long userId,
                                                                       @PathVariable long sessionId) {
        return queryService.getRecommendations(userId, sessionId);
    }

    @PutMapping("/{sessionId}/my-vote")
    public VoteResult vote(@AuthenticationPrincipal Long userId,
                           @PathVariable long sessionId,
                           @Valid @RequestBody VoteRequest req) {
        return voteService.vote(new VoteCommand(userId, sessionId, req.voteType()));
    }

    @PostMapping("/{sessionId}/reroll")
    public VoteResult reroll(@AuthenticationPrincipal Long userId,
                             @PathVariable long sessionId,
                             @RequestBody(required = false) RerollRequest req) {
        return voteService.reroll(new RerollCommand(userId, sessionId,
                req == null ? null : req.reasonTag()));
    }
}
