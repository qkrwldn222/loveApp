package com.loveapp.couple.date.application.command;

import com.loveapp.couple.date.application.recommendation.SurveyAnswer;

import java.time.LocalDate;
import java.util.List;

/** date 모듈 Command 객체 모음. Service는 이 객체들로만 호출된다. */
public final class DateCommands {

    private DateCommands() {}

    public record CreateSessionCommand(long requesterId, LocalDate scheduledFor, String timeSlot, String locationContext) {}

    public record CreateSessionResult(long sessionId) {}

    public record SaveSurveyCommand(long requesterId, long sessionId, SurveyAnswer answer) {}

    public record SubmitSurveyCommand(long requesterId, long sessionId) {}

    public record VoteCommand(long requesterId, long sessionId, String voteType) {}

    /** 투표 결과 — 확정 시 planId, 절충안 재투표 시 newRunVersion. */
    public record VoteResult(String outcome, Long planId, Integer newRunVersion) {}

    public record RerollCommand(long requesterId, long sessionId, String reasonTag) {}

    public record FeedbackCommand(long requesterId, long planId, String fitScore, List<String> adjustmentTags) {}
}
