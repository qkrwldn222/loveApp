package com.loveapp.couple.question.presentation;

import com.loveapp.couple.question.application.QuestionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/couples/current/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    /** PREFERENCE는 value(-1~1), RELATIONSHIP은 text. */
    public record AnswerRequest(@Min(-1) @Max(1) Double value,
                                @Size(max = 500) String text) {}

    @GetMapping("/today")
    public QuestionService.TodayQuestionView today(@AuthenticationPrincipal Long userId) {
        return questionService.getToday(userId);
    }

    @PutMapping("/{instanceId}/my-answer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void answer(@AuthenticationPrincipal Long userId,
                       @PathVariable long instanceId,
                       @Valid @RequestBody AnswerRequest req) {
        questionService.answer(new QuestionService.AnswerCommand(userId, instanceId, req.value(), req.text()));
    }
}
