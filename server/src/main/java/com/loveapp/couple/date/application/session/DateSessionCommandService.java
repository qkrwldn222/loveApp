package com.loveapp.couple.date.application.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.date.application.command.DateCommands.*;
import com.loveapp.couple.date.application.recommendation.RecommendationService;
import com.loveapp.couple.date.domain.*;
import com.loveapp.couple.notification.application.port.NotificationPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class DateSessionCommandService implements com.loveapp.couple.date.application.port.DateAccessPort {

    /** 연결 종료 시 진행 세션 자동 취소 (스펙 14.1). PLANNED(미완료)도 취소 대상. */
    @Override
    @Transactional
    public void cancelActiveSession(long coupleId) {
        sessionRepository.findActiveByCoupleId(coupleId).ifPresent(DateSession::cancel);
    }

    private final DateSessionRepository sessionRepository;
    private final DateSurveyRepository surveyRepository;
    private final RecommendationService recommendationService;
    private final CoupleAccessPort coupleAccessPort;
    private final NotificationPort notificationPort;
    private final ObjectMapper objectMapper;

    public DateSessionCommandService(DateSessionRepository sessionRepository,
                                     DateSurveyRepository surveyRepository,
                                     RecommendationService recommendationService,
                                     CoupleAccessPort coupleAccessPort,
                                     NotificationPort notificationPort,
                                     ObjectMapper objectMapper) {
        this.sessionRepository = sessionRepository;
        this.surveyRepository = surveyRepository;
        this.recommendationService = recommendationService;
        this.coupleAccessPort = coupleAccessPort;
        this.notificationPort = notificationPort;
        this.objectMapper = objectMapper;
    }

    /** 세션 생성 (스펙 4.3). 커플당 진행 중 세션 1개 — DB 부분 unique가 최종 방어선. */
    @Transactional
    public CreateSessionResult create(CreateSessionCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        try {
            DateSession session = sessionRepository.save(new DateSession(
                    coupleId, cmd.requesterId(), cmd.scheduledFor(), cmd.timeSlot(),
                    cmd.locationContext()));
            sessionRepository.flush();

            // 상대에게 설문 요청 1회 알림 — 재촉 문구 금지 (스펙 8장)
            coupleAccessPort.findPartnerId(coupleId, cmd.requesterId()).ifPresent(partnerId ->
                    notificationPort.publish(new NotificationPort.PublishNotificationCommand(
                            partnerId, coupleId, "SURVEY_REQUESTED",
                            "이번 데이트 설문", "새 데이트 설문이 도착했어요. 준비되면 답해주세요.",
                            "{\"sessionId\":" + session.getId() + "}")));

            return new CreateSessionResult(session.getId());
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(ErrorCode.CONFLICT, "이미 진행 중인 데이트 세션이 있어요");
        }
    }

    /** 비공개 설문 저장 (제출 전 수정 가능 — 스펙 14.1). */
    @Transactional
    public void saveSurvey(SaveSurveyCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        DateSession session = sessionRepository.lockByIdAndCoupleId(cmd.sessionId(), coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "session not found"));
        if (!session.isWaitingSurveys()) {
            throw new ApiException(ErrorCode.CONFLICT, "설문을 수정할 수 없는 상태예요");
        }
        validateAnswer(cmd);

        String json = toJson(cmd.answer());
        surveyRepository.findBySessionIdAndUserId(session.getId(), cmd.requesterId())
                .ifPresentOrElse(
                        s -> s.updateAnswer(json),
                        () -> surveyRepository.save(new DateSurvey(session.getId(), cmd.requesterId(), json)));
    }

    /**
     * 설문 확정 (스펙 10.3 submit). 둘 다 제출된 순간 입력 snapshot을 고정하고
     * 동기적으로 추천을 생성한다 (스펙 12.3: 규칙 기반은 동기).
     */
    @Transactional
    public void submitSurvey(SubmitSurveyCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        DateSession session = sessionRepository.lockByIdAndCoupleId(cmd.sessionId(), coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "session not found"));
        if (!session.isWaitingSurveys()) {
            throw new ApiException(ErrorCode.CONFLICT, "이미 설문이 마감됐어요");
        }
        DateSurvey mine = surveyRepository.findBySessionIdAndUserId(session.getId(), cmd.requesterId())
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST, "먼저 설문을 저장해주세요"));
        mine.submit();
        surveyRepository.flush();

        if (surveyRepository.countBySessionIdAndSubmittedTrue(session.getId()) == 2) {
            session.startGenerating();
            try {
                recommendationService.generate(session, Set.of());
                session.readyToVote();
                // 두 사람 모두에게 "추천 결과 준비 완료" (스펙 8장)
                notifyCouple(session, "RECOMMENDATIONS_READY",
                        "추천 결과 준비 완료", "두 분을 위한 데이트 추천이 준비됐어요.");
            } catch (IllegalStateException e) {
                // 같은 snapshot으로 안전하게 재시도 가능 (스펙 14.1)
                session.generationFailed();
            }
        }
    }

    /** 커플 두 명 모두에게 발송 — 공동 결과만 담는다 (스펙 8장). */
    private void notifyCouple(DateSession session, String type, String title, String body) {
        for (Long recipient : coupleMembers(session)) {
            notificationPort.publish(new NotificationPort.PublishNotificationCommand(
                    recipient, session.getCoupleId(), type, title, body,
                    "{\"sessionId\":" + session.getId() + "}"));
        }
    }

    private java.util.List<Long> coupleMembers(DateSession session) {
        Long a = session.getCreatorId();
        return coupleAccessPort.findPartnerId(session.getCoupleId(), a)
                .map(b -> java.util.List.of(a, b))
                .orElse(java.util.List.of(a));
    }

    private void validateAnswer(SaveSurveyCommand cmd) {
        var a = cmd.answer();
        if (a == null || a.budget() == null || a.energy() == null || a.mood() == null
                || a.preferFamiliar() == null || a.maxTravelMinutes() <= 0 || a.durationHours() <= 0) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "설문 항목을 모두 입력해주세요");
        }
        if (a.categoriesOrEmpty().size() > 3) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "관심 카테고리는 최대 3개예요");
        }
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
