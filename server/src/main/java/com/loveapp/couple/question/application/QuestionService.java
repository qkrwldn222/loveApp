package com.loveapp.couple.question.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.notification.application.port.NotificationPort;
import com.loveapp.couple.question.application.port.PreferenceSignalPort;
import com.loveapp.couple.question.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** 오늘의 질문 (스펙 4.2). Preference 답은 원답 비공개, 신호만 추천 학습에 사용한다. */
@Service
public class QuestionService {

    private final QuestionTemplateRepository templateRepository;
    private final QuestionInstanceRepository instanceRepository;
    private final QuestionAnswerRepository answerRepository;
    private final PreferenceSignalPort signalPort;
    private final CoupleAccessPort coupleAccessPort;
    private final NotificationPort notificationPort;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    public QuestionService(QuestionTemplateRepository templateRepository,
                           QuestionInstanceRepository instanceRepository,
                           QuestionAnswerRepository answerRepository,
                           PreferenceSignalPort signalPort,
                           CoupleAccessPort coupleAccessPort,
                           NotificationPort notificationPort,
                           com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        this.templateRepository = templateRepository;
        this.instanceRepository = instanceRepository;
        this.answerRepository = answerRepository;
        this.signalPort = signalPort;
        this.coupleAccessPort = coupleAccessPort;
        this.notificationPort = notificationPort;
        this.objectMapper = objectMapper;
    }

    /**
     * Relationship 질문은 둘 다 답하면 서로 공개된다 (스펙 4.2 v1.2.1 — 제출 전 카드에 고지).
     * partnerAnswerText는 RELATIONSHIP + 둘 다 답한 경우에만 채워진다.
     * Preference는 원답 비공개 원칙 그대로 — 어떤 경우에도 상대 답을 내보내지 않는다.
     */
    public record TodayQuestionView(long instanceId, String type, String prompt,
                                    String answerSchema, boolean myAnswered, boolean bothAnswered,
                                    String myAnswerText, String partnerAnswerText) {}

    public record AnswerCommand(long requesterId, long instanceId, Double value, String text) {}

    /** 오늘의 질문 조회 — 없으면 순환 방식으로 생성한다. */
    @Transactional
    public TodayQuestionView getToday(long userId) {
        long coupleId = requireCoupleId(userId);
        LocalDate today = LocalDate.now();

        QuestionInstance instance = instanceRepository.findByCoupleIdAndOfferedOn(coupleId, today)
                .orElseGet(() -> createToday(coupleId, today));
        QuestionTemplate template = templateRepository.findById(instance.getTemplateId()).orElseThrow();

        var myAnswer = answerRepository.findByInstanceIdAndUserId(instance.getId(), userId);
        boolean relationship = "RELATIONSHIP".equals(template.getType());

        boolean bothAnswered = false;
        String myText = null;
        String partnerText = null;
        if (relationship) {
            myText = myAnswer.map(a -> parseText(a.getAnswerJson())).orElse(null);
            var partnerAnswer = coupleAccessPort.findPartnerId(coupleId, userId)
                    .flatMap(pid -> answerRepository.findByInstanceIdAndUserId(instance.getId(), pid));
            bothAnswered = myAnswer.isPresent() && partnerAnswer.isPresent();
            if (bothAnswered) {
                partnerText = partnerAnswer.map(a -> parseText(a.getAnswerJson())).orElse(null);
            }
        }

        return new TodayQuestionView(instance.getId(), template.getType(), template.getPrompt(),
                template.getAnswerSchema(), myAnswer.isPresent(), bothAnswered, myText, partnerText);
    }

    /** 내 답변 (스펙 10.3 my-answer). Preference면 취향 신호로 반영한다. */
    @Transactional
    public void answer(AnswerCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        QuestionInstance instance = instanceRepository.findById(cmd.instanceId())
                .filter(i -> i.getCoupleId().equals(coupleId))
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "question not found"));
        QuestionTemplate template = templateRepository.findById(instance.getTemplateId()).orElseThrow();

        String json;
        if ("RELATIONSHIP".equals(template.getType())) {
            if (cmd.text() == null || cmd.text().isBlank()) {
                throw new ApiException(ErrorCode.INVALID_REQUEST, "답변을 입력해주세요");
            }
            json = toTextJson(cmd.text().trim());
        } else {
            if (cmd.value() == null) {
                throw new ApiException(ErrorCode.INVALID_REQUEST, "답변을 선택해주세요");
            }
            json = "{\"value\":" + cmd.value() + "}";
        }
        answerRepository.findByInstanceIdAndUserId(instance.getId(), cmd.requesterId())
                .ifPresentOrElse(
                        a -> a.update(json),
                        () -> answerRepository.save(new QuestionAnswer(
                                instance.getId(), cmd.requesterId(), json)));

        if ("PREFERENCE".equals(template.getType()) && template.getDimension() != null) {
            signalPort.record(new PreferenceSignalPort.RecordSignalCommand(
                    cmd.requesterId(), coupleId, template.getDimension(), cmd.value(), "QUESTION"));
        }

        // RELATIONSHIP: 내 답으로 둘 다 완료되면 양쪽에 공개 알림 (스펙 4.2 v1.2.1)
        if ("RELATIONSHIP".equals(template.getType())) {
            coupleAccessPort.findPartnerId(coupleId, cmd.requesterId()).ifPresent(partnerId -> {
                boolean partnerDone = answerRepository
                        .findByInstanceIdAndUserId(instance.getId(), partnerId).isPresent();
                if (!partnerDone) return;
                for (long uid : new long[]{cmd.requesterId(), partnerId}) {
                    notificationPort.publishOnce(
                            new NotificationPort.PublishNotificationCommand(
                                    uid, coupleId, "QUESTION_REVEALED",
                                    "오늘의 질문이 공개됐어요 💌",
                                    "둘 다 답을 남겨서 서로의 답이 열렸어요.",
                                    "{\"screen\":\"Home\"}"),
                            "QRVL:" + instance.getId() + ":" + uid);
                }
            });
        }
    }

    private String toTextJson(String text) {
        try {
            return objectMapper.writeValueAsString(java.util.Map.of("text", text));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "답변을 저장할 수 없어요");
        }
    }

    private String parseText(String answerJson) {
        try {
            var node = objectMapper.readTree(answerJson);
            return node.hasNonNull("text") ? node.get("text").asText() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private QuestionInstance createToday(long coupleId, LocalDate today) {
        List<QuestionTemplate> templates = templateRepository.findByActiveTrue();
        if (templates.isEmpty()) throw new ApiException(ErrorCode.NOT_FOUND, "no question templates");
        long served = instanceRepository.countByCoupleId(coupleId);
        QuestionTemplate pick = templates.get((int) (served % templates.size()));
        return instanceRepository.save(new QuestionInstance(coupleId, pick.getId(), today));
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
