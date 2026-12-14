package com.loveapp.couple.date.application.vote;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.adreward.application.port.RewardCreditPort;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.entitlement.application.port.EntitlementPort;
import com.loveapp.couple.date.application.command.DateCommands.*;
import com.loveapp.couple.date.application.recommendation.RecommendationService;
import com.loveapp.couple.date.domain.*;
import com.loveapp.couple.notification.application.port.NotificationPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 비공개 투표와 확정 (스펙 4.6).
 * - 같은 안 → 즉시 확정
 * - 한 명 EITHER → 상대 선택으로 확정
 * - 갈리면 → 누가 무엇을 골랐는지 밝히지 않고 절충안 1개 제시, 투표 초기화
 * - REROLL → 비공개 사유 태그, 기본 1회, 재생성 시 양쪽 투표 초기화
 */
@Service
public class DateVoteCommandService {

    private final DateSessionRepository sessionRepository;
    private final RecommendationRunRepository runRepository;
    private final DateCandidateRepository candidateRepository;
    private final DateVoteRepository voteRepository;
    private final DatePlanRepository planRepository;
    private final RecommendationService recommendationService;
    private final CoupleAccessPort coupleAccessPort;
    private final EntitlementPort entitlementPort;
    private final RewardCreditPort rewardCreditPort;
    private final NotificationPort notificationPort;

    public DateVoteCommandService(DateSessionRepository sessionRepository,
                                  RecommendationRunRepository runRepository,
                                  DateCandidateRepository candidateRepository,
                                  DateVoteRepository voteRepository,
                                  DatePlanRepository planRepository,
                                  RecommendationService recommendationService,
                                  CoupleAccessPort coupleAccessPort,
                                  EntitlementPort entitlementPort,
                                  RewardCreditPort rewardCreditPort,
                                  NotificationPort notificationPort) {
        this.sessionRepository = sessionRepository;
        this.runRepository = runRepository;
        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
        this.planRepository = planRepository;
        this.recommendationService = recommendationService;
        this.coupleAccessPort = coupleAccessPort;
        this.entitlementPort = entitlementPort;
        this.rewardCreditPort = rewardCreditPort;
        this.notificationPort = notificationPort;
    }

    @Transactional
    public VoteResult vote(VoteCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        DateSession session = sessionRepository.lockByIdAndCoupleId(cmd.sessionId(), coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "session not found"));
        if (!session.isReadyToVote()) {
            throw new ApiException(ErrorCode.CONFLICT, "지금은 투표할 수 없어요");
        }

        RecommendationRun run = currentRun(session);
        List<DateCandidate> candidates = candidateRepository.findByRunIdOrderById(run.getId());
        validateVoteType(cmd.voteType(), candidates);

        voteRepository.findByRunIdAndUserId(run.getId(), cmd.requesterId())
                .ifPresentOrElse(
                        v -> v.change(cmd.voteType()),
                        () -> voteRepository.save(new DateVote(
                                session.getId(), run.getId(), cmd.requesterId(), cmd.voteType())));
        voteRepository.flush();

        List<DateVote> votes = voteRepository.findByRunId(run.getId());
        if (votes.size() < 2) {
            return new VoteResult("WAITING_PARTNER", null, null);   // 상대 선택 내용은 숨김 (스펙 8장)
        }
        return resolve(session, run, candidates, votes);
    }

    /** 다시 추천 (스펙 4.6): 비공개 사유 태그, 기본 1회. 양쪽 투표는 새 run으로 초기화된다. */
    @Transactional
    public VoteResult reroll(RerollCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        DateSession session = sessionRepository.lockByIdAndCoupleId(cmd.sessionId(), coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "session not found"));
        if (!session.isReadyToVote()) {
            throw new ApiException(ErrorCode.CONFLICT, "지금은 재추천을 요청할 수 없어요");
        }
        // 한도 = 요금제 정책 (Free 1회, Premium 무광고 +3회 — 스펙 20.1).
        // 한도 소진 시 광고 보상 크레딧을 소비한다 (스펙 23.3-6).
        int limit = entitlementPort.forCouple(coupleId).rerollLimit();
        if (session.getRerollCount() >= limit && !rewardCreditPort.consumeCredit(session.getId())) {
            throw new ApiException(ErrorCode.CONFLICT, "재추천 횟수를 모두 사용했어요");
        }
        session.consumeReroll();

        Set<String> previous = candidateRepository
                .findByRunIdOrderById(currentRun(session).getId()).stream()
                .map(DateCandidate::getCategory)
                .collect(Collectors.toSet());

        RecommendationRun newRun = recommendationService.generate(session, previous);
        session.backToVote();
        return new VoteResult("REROLLED", null, newRun.getVersion());
    }

    // ── 내부 ─────────────────────────────────────────────

    private VoteResult resolve(DateSession session, RecommendationRun run,
                               List<DateCandidate> candidates, List<DateVote> votes) {
        Map<String, DateCandidate> byPick = candidates.stream()
                .collect(Collectors.toMap(DateCandidate::getPickType, c -> c));

        String v1 = votes.get(0).getVoteType();
        String v2 = votes.get(1).getVoteType();

        String chosenPick = null;
        if (v1.equals(v2)) {
            chosenPick = "EITHER".equals(v1) ? defaultPick(byPick) : v1;
        } else if ("EITHER".equals(v1)) {
            chosenPick = v2;
        } else if ("EITHER".equals(v2)) {
            chosenPick = v1;
        }

        if (chosenPick != null) {
            return confirm(session, byPick.get(chosenPick));
        }

        // 선택이 갈림 → 절충안 1개 (스펙 4.6). 누가 무엇을 골랐는지 밝히지 않는다.
        Set<String> exclude = candidates.stream()
                .map(DateCandidate::getCategory).collect(Collectors.toSet());
        RecommendationRun compromiseRun = recommendationService.generateCompromise(session, exclude);
        if (compromiseRun == null) {
            // 후보 소진 — 안정픽으로 확정한다 (조건을 임의 완화하지 않는 범위의 fallback)
            return confirm(session, byPick.get("SAFE"));
        }
        session.backToVote();
        return new VoteResult("COMPROMISE_PROPOSED", null, compromiseRun.getVersion());
    }

    private VoteResult confirm(DateSession session, DateCandidate candidate) {
        DatePlan plan = planRepository.save(new DatePlan(
                session.getId(), candidate.getId(), session.getScheduledFor()));
        session.matchAndPlan();

        // Date Match — 확정된 공동 결과만 표시 (스펙 8장)
        for (Long recipient : coupleMembers(session)) {
            notificationPort.publish(new NotificationPort.PublishNotificationCommand(
                    recipient, session.getCoupleId(), "DATE_MATCHED",
                    "데이트 확정", "두 분의 데이트가 확정됐어요: " + candidate.getTitle(),
                    "{\"planId\":" + plan.getId() + "}"));
        }
        return new VoteResult("MATCHED", plan.getId(), null);
    }

    private String defaultPick(Map<String, DateCandidate> byPick) {
        return byPick.containsKey("COMPROMISE") ? "COMPROMISE" : "SAFE";
    }

    private void validateVoteType(String voteType, List<DateCandidate> candidates) {
        Set<String> allowed = candidates.stream()
                .map(DateCandidate::getPickType).collect(Collectors.toSet());
        allowed.add("EITHER");
        if (!allowed.contains(voteType)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "선택할 수 없는 항목이에요");
        }
    }

    private RecommendationRun currentRun(DateSession session) {
        return runRepository.findTopBySessionIdOrderByVersionDesc(session.getId())
                .orElseThrow(() -> new ApiException(ErrorCode.CONFLICT, "추천이 아직 없어요"));
    }

    private List<Long> coupleMembers(DateSession session) {
        Long a = session.getCreatorId();
        return coupleAccessPort.findPartnerId(session.getCoupleId(), a)
                .map(b -> List.of(a, b))
                .orElse(List.of(a));
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
