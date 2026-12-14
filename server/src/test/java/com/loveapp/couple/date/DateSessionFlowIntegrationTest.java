package com.loveapp.couple.date;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.connection.application.InviteCommandService;
import com.loveapp.couple.connection.application.command.AcceptInviteCommand;
import com.loveapp.couple.connection.application.command.CreateInviteCommand;
import com.loveapp.couple.date.application.command.DateCommands.*;
import com.loveapp.couple.date.application.recommendation.SurveyAnswer;
import com.loveapp.couple.date.application.session.DateSessionCommandService;
import com.loveapp.couple.date.application.session.DateSessionQueryService;
import com.loveapp.couple.date.application.feedback.FeedbackCommandService;
import com.loveapp.couple.date.application.vote.DateVoteCommandService;
import com.loveapp.couple.user.application.UserCommandService;
import com.loveapp.couple.user.application.command.CreateDevUserCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phase 3 킬러 플로우 + privacy invariant (스펙 13.1, 17.1).
 */
@SpringBootTest
@Testcontainers
class DateSessionFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired UserCommandService userCommandService;
    @Autowired InviteCommandService inviteCommandService;
    @Autowired DateSessionCommandService sessionService;
    @Autowired DateVoteCommandService voteService;
    @Autowired FeedbackCommandService feedbackService;
    @Autowired DateSessionQueryService queryService;

    private record Fixture(long a, long b) {}

    private Fixture couple(String tag) {
        long a = userCommandService.createDevUser(new CreateDevUserCommand("a-" + tag)).userId();
        long b = userCommandService.createDevUser(new CreateDevUserCommand("b-" + tag)).userId();
        var invite = inviteCommandService.createInvite(new CreateInviteCommand(a));
        inviteCommandService.accept(AcceptInviteCommand.byToken(b, invite.inviteToken()));
        return new Fixture(a, b);
    }

    private SurveyAnswer survey(String mood, String energy, List<String> categories) {
        return new SurveyAnswer("MID", "PUBLIC", 60, 4, energy, mood, categories, "ANY", List.of());
    }

    private long startSessionWithSurveys(Fixture f, SurveyAnswer sa, SurveyAnswer sb) {
        long sessionId = sessionService.create(new CreateSessionCommand(
                f.a(), LocalDate.now().plusDays(3), "AFTERNOON", null)).sessionId();
        sessionService.saveSurvey(new SaveSurveyCommand(f.a(), sessionId, sa));
        sessionService.saveSurvey(new SaveSurveyCommand(f.b(), sessionId, sb));
        sessionService.submitSurvey(new SubmitSurveyCommand(f.a(), sessionId));
        sessionService.submitSurvey(new SubmitSurveyCommand(f.b(), sessionId));
        return sessionId;
    }

    @Test
    @DisplayName("설문 완료 → 안정픽/새로운픽 2개 → 동일 투표 → MATCHED → 피드백 → COMPLETED")
    void fullKillerFlow() {
        Fixture f = couple("flow");
        long sessionId = startSessionWithSurveys(f,
                survey("CALM", "MID", List.of("CAFE_TOUR", "EXHIBITION")),
                survey("CALM", "LOW", List.of("CAFE_TOUR", "WALK_PARK")));

        var session = queryService.getSession(f.a(), sessionId);
        assertThat(session.status()).isEqualTo("READY_TO_VOTE");

        var recs = queryService.getRecommendations(f.a(), sessionId);
        assertThat(recs.candidates()).hasSize(2);
        assertThat(recs.candidates()).extracting("pickType").containsExactlyInAnyOrder("SAFE", "NOVEL");
        // 추천 이유는 공동 표현 — "상대" 지칭 문구가 없어야 한다 (스펙 11.3)
        recs.candidates().forEach(c ->
                c.reasons().forEach(r -> assertThat(r).doesNotContain("상대")));

        // A 먼저 투표 → 상대 대기 (상대 선택 비공개)
        var r1 = voteService.vote(new VoteCommand(f.a(), sessionId, "SAFE"));
        assertThat(r1.outcome()).isEqualTo("WAITING_PARTNER");

        var r2 = voteService.vote(new VoteCommand(f.b(), sessionId, "SAFE"));
        assertThat(r2.outcome()).isEqualTo("MATCHED");
        assertThat(r2.planId()).isNotNull();

        // 각자 비공개 피드백 → plan COMPLETED
        feedbackService.submit(new FeedbackCommand(f.a(), r2.planId(), "PERFECT", List.of()));
        feedbackService.submit(new FeedbackCommand(f.b(), r2.planId(), "GOOD", List.of("이동거리 줄이기")));
        assertThat(queryService.getPlan(f.a(), r2.planId()).status()).isEqualTo("COMPLETED");
    }

    @Test
    @DisplayName("한 명이 EITHER면 상대 선택으로 확정된다")
    void eitherFollowsPartner() {
        Fixture f = couple("either");
        long sessionId = startSessionWithSurveys(f,
                survey("ACTIVE", "HIGH", List.of("ACTIVITY_SPORT")),
                survey("ACTIVE", "MID", List.of("CITY_HOT")));

        voteService.vote(new VoteCommand(f.a(), sessionId, "NOVEL"));
        var result = voteService.vote(new VoteCommand(f.b(), sessionId, "EITHER"));
        assertThat(result.outcome()).isEqualTo("MATCHED");

        var plan = queryService.getPlan(f.b(), result.planId());
        assertThat(plan.selected().pickType()).isEqualTo("NOVEL");
    }

    @Test
    @DisplayName("선택이 갈리면 절충안 1개를 제시하고 투표를 초기화한다")
    void splitVoteProposesCompromise() {
        Fixture f = couple("split");
        long sessionId = startSessionWithSurveys(f,
                survey("CALM", "MID", List.of("CAFE_TOUR")),
                survey("CALM", "MID", List.of("EXHIBITION")));

        voteService.vote(new VoteCommand(f.a(), sessionId, "SAFE"));
        var result = voteService.vote(new VoteCommand(f.b(), sessionId, "NOVEL"));
        assertThat(result.outcome()).isEqualTo("COMPROMISE_PROPOSED");

        var recs = queryService.getRecommendations(f.a(), sessionId);
        assertThat(recs.runVersion()).isEqualTo(2);
        assertThat(recs.candidates()).hasSize(1);
        assertThat(recs.candidates().get(0).pickType()).isEqualTo("COMPROMISE");
        assertThat(recs.myVote()).isNull();   // 새 run — 양쪽 투표 초기화

        // 절충안 수락 → 확정
        voteService.vote(new VoteCommand(f.a(), sessionId, "COMPROMISE"));
        var confirmed = voteService.vote(new VoteCommand(f.b(), sessionId, "EITHER"));
        assertThat(confirmed.outcome()).isEqualTo("MATCHED");
    }

    @Test
    @DisplayName("reroll은 1회만 허용되고 후보 버전을 갱신한다")
    void rerollLimitedToOnce() {
        Fixture f = couple("reroll");
        long sessionId = startSessionWithSurveys(f,
                survey("ROMANTIC", "MID", List.of("MOVIE_NIGHT")),
                survey("ROMANTIC", "MID", List.of("MOVIE_NIGHT")));

        var r = voteService.reroll(new RerollCommand(f.a(), sessionId, "SIMILAR_RECENTLY"));
        assertThat(r.outcome()).isEqualTo("REROLLED");
        assertThat(r.newRunVersion()).isEqualTo(2);

        assertThatThrownBy(() -> voteService.reroll(new RerollCommand(f.b(), sessionId, null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("모두 사용");
    }

    @Test
    @DisplayName("privacy: 다른 커플이 세션·추천·plan을 조회할 수 없다")
    void otherCoupleCannotAccess() {
        Fixture f = couple("priv1");
        Fixture other = couple("priv2");
        long sessionId = startSessionWithSurveys(f,
                survey("CALM", "MID", List.of("CAFE_TOUR")),
                survey("CALM", "MID", List.of("CAFE_TOUR")));

        assertThatThrownBy(() -> queryService.getSession(other.a(), sessionId))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> queryService.getRecommendations(other.a(), sessionId))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> voteService.vote(new VoteCommand(other.a(), sessionId, "SAFE")))
                .isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("privacy: 세션 조회에 내 상태만 있고 상대 제출·투표 여부 필드가 없다")
    void sessionViewExposesOnlyMyState() {
        Fixture f = couple("priv3");
        long sessionId = sessionService.create(new CreateSessionCommand(
                f.a(), LocalDate.now().plusDays(1), "EVENING", null)).sessionId();
        sessionService.saveSurvey(new SaveSurveyCommand(f.a(), sessionId,
                survey("CALM", "MID", List.of("CAFE_TOUR"))));
        sessionService.submitSurvey(new SubmitSurveyCommand(f.a(), sessionId));

        // A는 자신이 제출했음을 본다. B의 화면에는 자신(B)의 미제출만 보인다.
        assertThat(queryService.getSession(f.a(), sessionId).mySurveySubmitted()).isTrue();
        assertThat(queryService.getSession(f.b(), sessionId).mySurveySubmitted()).isFalse();

        // DTO 계약 검증: SessionView 레코드에 partner* 필드가 없다 (스펙 10.3)
        var fields = java.util.Arrays.stream(
                        DateSessionQueryService.SessionView.class.getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getName)
                .toList();
        assertThat(fields).noneMatch(name -> name.toLowerCase().contains("partner"));
    }
}
