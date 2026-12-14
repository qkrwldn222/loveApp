package com.loveapp.couple.date.presentation;

import com.loveapp.couple.date.application.command.DateCommands.FeedbackCommand;
import com.loveapp.couple.date.application.feedback.FeedbackCommandService;
import com.loveapp.couple.date.application.session.DateSessionQueryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/couples/current")
public class DatePlanController {

    private final FeedbackCommandService feedbackService;
    private final DateSessionQueryService queryService;

    public DatePlanController(FeedbackCommandService feedbackService,
                              DateSessionQueryService queryService) {
        this.feedbackService = feedbackService;
        this.queryService = queryService;
    }

    public record FeedbackRequest(@NotBlank String fitScore, @Size(max = 6) List<String> adjustmentTags) {}

    @GetMapping("/date-plans/{planId}")
    public DateSessionQueryService.PlanView plan(@AuthenticationPrincipal Long userId,
                                                 @PathVariable long planId) {
        return queryService.getPlan(userId, planId);
    }

    /** 비공개 피드백 — 상대에게 노출되지 않으며 다음 추천 개선에만 사용 (스펙 4.7). */
    @PutMapping("/date-plans/{planId}/my-feedback")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void feedback(@AuthenticationPrincipal Long userId,
                         @PathVariable long planId,
                         @Valid @RequestBody FeedbackRequest req) {
        feedbackService.submit(new FeedbackCommand(userId, planId, req.fitScore(), req.adjustmentTags()));
    }

    @GetMapping("/date-dna")
    public DateSessionQueryService.DnaView dna(@AuthenticationPrincipal Long userId) {
        return queryService.getDna(userId);
    }
}
