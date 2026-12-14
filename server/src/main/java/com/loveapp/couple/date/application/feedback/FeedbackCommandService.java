package com.loveapp.couple.date.application.feedback;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.date.application.command.DateCommands.FeedbackCommand;
import com.loveapp.couple.date.domain.*;
import com.loveapp.couple.question.application.port.PreferenceSignalPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * 비공개 추천 피드백 (스펙 4.7).
 * 오직 "추천 방식이 개인 취향에 맞았는지"만 학습한다. 상대에게 노출하지 않는다.
 */
@Service
public class FeedbackCommandService {

    private static final Set<String> FIT_SCORES = Set.of("PERFECT", "GOOD", "NEUTRAL", "NOT_FOR_ME");

    private final DatePlanRepository planRepository;
    private final DateSessionRepository sessionRepository;
    private final DateCandidateRepository candidateRepository;
    private final RecommendationFeedbackRepository feedbackRepository;
    private final PreferenceSignalPort preferenceSignalPort;
    private final CoupleAccessPort coupleAccessPort;
    private final ObjectMapper objectMapper;

    public FeedbackCommandService(DatePlanRepository planRepository,
                                  DateSessionRepository sessionRepository,
                                  DateCandidateRepository candidateRepository,
                                  RecommendationFeedbackRepository feedbackRepository,
                                  PreferenceSignalPort preferenceSignalPort,
                                  CoupleAccessPort coupleAccessPort,
                                  ObjectMapper objectMapper) {
        this.planRepository = planRepository;
        this.sessionRepository = sessionRepository;
        this.candidateRepository = candidateRepository;
        this.feedbackRepository = feedbackRepository;
        this.preferenceSignalPort = preferenceSignalPort;
        this.coupleAccessPort = coupleAccessPort;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void submit(FeedbackCommand cmd) {
        if (!FIT_SCORES.contains(cmd.fitScore())) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "invalid fit score");
        }
        long coupleId = requireCoupleId(cmd.requesterId());

        DatePlan plan = planRepository.findById(cmd.planId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "plan not found"));
        DateSession session = sessionRepository.findByIdAndCoupleId(plan.getSessionId(), coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "plan not found"));

        String tagsJson = toJson(cmd.adjustmentTags());
        feedbackRepository.findByPlanIdAndUserId(plan.getId(), cmd.requesterId())
                .ifPresentOrElse(
                        f -> f.update(cmd.fitScore(), tagsJson),
                        () -> feedbackRepository.save(new RecommendationFeedback(
                                plan.getId(), cmd.requesterId(), cmd.fitScore(), tagsJson)));

        // 첫 피드백 시 데이트를 완료로 전이 (COMPLETED → Date History에 반영)
        if ("PLANNED".equals(plan.getStatus())) {
            plan.complete();
            session.complete();
        }

        // 추천 학습 신호 (스펙 4.2 형태): dimension=CAT_{category}, source=FEEDBACK
        DateCandidate candidate = candidateRepository.findById(plan.getSelectedCandidateId())
                .orElseThrow();
        preferenceSignalPort.record(new PreferenceSignalPort.RecordSignalCommand(
                cmd.requesterId(), coupleId, "CAT_" + candidate.getCategory(),
                fitValue(cmd.fitScore()), "FEEDBACK"));
    }

    private double fitValue(String fitScore) {
        return switch (fitScore) {
            case "PERFECT" -> 1.0;
            case "GOOD" -> 0.5;
            case "NEUTRAL" -> 0.0;
            default -> -1.0;   // NOT_FOR_ME — 단, 하나로 영구 배제하지 않는다 (스펙 11.2)
        };
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? java.util.List.of() : value);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
