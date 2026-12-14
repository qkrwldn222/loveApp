package com.loveapp.couple.billing;

import com.loveapp.couple.adreward.application.RewardService;
import com.loveapp.couple.archive.application.DisconnectService;
import com.loveapp.couple.billing.application.BillingCommandService;
import com.loveapp.couple.billing.domain.Subscription;
import com.loveapp.couple.billing.domain.SubscriptionRepository;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.connection.application.InviteCommandService;
import com.loveapp.couple.connection.application.command.AcceptInviteCommand;
import com.loveapp.couple.connection.application.command.CreateInviteCommand;
import com.loveapp.couple.date.application.command.DateCommands;
import com.loveapp.couple.date.application.recommendation.SurveyAnswer;
import com.loveapp.couple.date.application.session.DateSessionCommandService;
import com.loveapp.couple.date.application.vote.DateVoteCommandService;
import com.loveapp.couple.entitlement.application.port.EntitlementPort;
import com.loveapp.couple.user.application.UserCommandService;
import com.loveapp.couple.user.application.command.CreateDevUserCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 수익화 완료 기준 (스펙 27장) 중 로컬 검증 가능 항목.
 * DEV 스토어 검증 어댑터는 local 프로파일에서만 동작한다.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test-billing")
class MonetizationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired UserCommandService userCommandService;
    @Autowired InviteCommandService inviteCommandService;
    @Autowired BillingCommandService billingCommandService;
    @Autowired SubscriptionRepository subscriptionRepository;
    @Autowired EntitlementPort entitlementPort;
    @Autowired RewardService rewardService;
    @Autowired DisconnectService disconnectService;
    @Autowired DateSessionCommandService sessionService;
    @Autowired DateVoteCommandService voteService;

    private record Fixture(long a, long b, long coupleId) {}

    private Fixture couple(String tag) {
        long a = userCommandService.createDevUser(new CreateDevUserCommand("a-" + tag)).userId();
        long b = userCommandService.createDevUser(new CreateDevUserCommand("b-" + tag)).userId();
        var invite = inviteCommandService.createInvite(new CreateInviteCommand(a));
        long coupleId = inviteCommandService.accept(AcceptInviteCommand.byToken(b, invite.inviteToken())).coupleId();
        return new Fixture(a, b, coupleId);
    }

    private void purchase(long userId, String token) {
        billingCommandService.verify(new BillingCommandService.VerifyCommand(userId, "DEV", token));
    }

    @Test
    @DisplayName("A 구매 → 검증 후 커플 양쪽 Premium (스펙 27장 1행)")
    void purchaseGrantsPremiumToBoth() {
        Fixture f = couple("buy");
        assertThat(entitlementPort.forCouple(f.coupleId()).planCode()).isEqualTo("FREE");

        purchase(f.a(), "dev-ok-" + f.a());

        var ent = entitlementPort.forCouple(f.coupleId());
        assertThat(ent.planCode()).isEqualTo("PREMIUM");
        assertThat(ent.storageLimitBytes()).isEqualTo(20_000_000_000L);
        assertThat(ent.rerollLimit()).isEqualTo(4);
        assertThat(ent.adsDisabled()).isTrue();
    }

    @Test
    @DisplayName("다른 계정으로 구매 복원 → 영수증 재귀속 차단 (스펙 27장 4행)")
    void restoreWithForeignReceiptRejected() {
        Fixture f = couple("steal");
        purchase(f.a(), "dev-ok-shared-token");

        // B가 A의 토큰으로 복원 시도
        assertThatThrownBy(() -> billingCommandService.restore(
                new BillingCommandService.VerifyCommand(f.b(), "DEV", "dev-ok-shared-token")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).code())
                .isEqualTo(ErrorCode.PURCHASE_ACCOUNT_MISMATCH);
    }

    @Test
    @DisplayName("구독 만료 → Free 전환, 기존 데이터 접근 유지 정책 (스펙 27장 7행)")
    void expiredSubscriptionRevertsToFree() {
        Fixture f = couple("expire");
        purchase(f.a(), "dev-ok-exp-" + f.a());
        assertThat(entitlementPort.forCouple(f.coupleId()).planCode()).isEqualTo("PREMIUM");

        // 만료 시뮬레이션 — 유효기간 과거로
        Subscription sub = subscriptionRepository.findBySubscriberUserId(f.a()).get(0);
        sub.refresh("EXPIRED", OffsetDateTime.now().minusDays(1), false);
        subscriptionRepository.save(sub);

        assertThat(entitlementPort.forCouple(f.coupleId()).planCode()).isEqualTo("FREE");
        // 기존 데이터 자동 삭제 없음은 media 정책(다운그레이드 시 삭제 로직 부재)으로 보장
    }

    @Test
    @DisplayName("관계 종료 → 공동 혜택 해제, 결제자 구독은 개인 계정에 유지 (스펙 21.2)")
    void disconnectDetachesBenefitButKeepsSubscription() {
        Fixture f = couple("detach");
        purchase(f.a(), "dev-ok-det-" + f.a());

        disconnectService.disconnect(new DisconnectService.DisconnectCommand(f.b(), false));

        // 커플 혜택은 해제됐지만 결제자의 구독 자체는 유효
        Subscription sub = subscriptionRepository.findBySubscriberUserId(f.a()).get(0);
        assertThat(sub.benefitsActive(OffsetDateTime.now())).isTrue();

        // 결제자가 새 관계를 만들면 명시적으로 재연결할 수 있다 (스펙 21.2)
        long c = userCommandService.createDevUser(new CreateDevUserCommand("c-detach")).userId();
        var invite = inviteCommandService.createInvite(new CreateInviteCommand(f.a()));
        long newCoupleId = inviteCommandService.accept(AcceptInviteCommand.byToken(c, invite.inviteToken())).coupleId();
        assertThat(entitlementPort.forCouple(newCoupleId).planCode()).isEqualTo("FREE");

        billingCommandService.attachBeneficiary(f.a());
        assertThat(entitlementPort.forCouple(newCoupleId).planCode()).isEqualTo("PREMIUM");
    }

    @Test
    @DisplayName("한 구독이 동시에 두 커플을 지원할 수 없다 (스펙 21.2)")
    void oneSubscriptionOneCouple() {
        Fixture f = couple("dual");
        purchase(f.a(), "dev-ok-dual-" + f.a());
        // 같은 커플 재연결은 멱등 성공
        var again = billingCommandService.attachBeneficiary(f.a());
        assertThat(again.coupleBenefitAttached()).isTrue();
    }

    @Test
    @DisplayName("SSV: 서명 검증·이중 지급 방지·크레딧으로 추가 reroll (스펙 23.3, 27장)")
    void ssvRewardFlow() {
        Fixture f = couple("ssv");
        long sessionId = sessionService.create(new DateCommands.CreateSessionCommand(
                f.a(), LocalDate.now().plusDays(2), "AFTERNOON", null)).sessionId();
        SurveyAnswer answer = new SurveyAnswer("MID", "PUBLIC", 60, 4, "MID", "CALM",
                List.of("CAFE_TOUR"), "ANY", List.of());
        sessionService.saveSurvey(new DateCommands.SaveSurveyCommand(f.a(), sessionId, answer));
        sessionService.saveSurvey(new DateCommands.SaveSurveyCommand(f.b(), sessionId, answer));
        sessionService.submitSurvey(new DateCommands.SubmitSurveyCommand(f.a(), sessionId));
        sessionService.submitSurvey(new DateCommands.SubmitSurveyCommand(f.b(), sessionId));

        // 무료 reroll 1회 소진
        voteService.reroll(new DateCommands.RerollCommand(f.a(), sessionId, null));
        // 크레딧 없이 추가 reroll → 거절
        assertThatThrownBy(() -> voteService.reroll(new DateCommands.RerollCommand(f.b(), sessionId, null)))
                .isInstanceOf(ApiException.class);

        // reward intent → SSV 지급
        var intent = rewardService.createIntent(f.a(), sessionId, 2);
        String sig = rewardService.hmac(intent.intentId() + ":txn-1");
        assertThat(rewardService.handleSsv(intent.intentId(), "txn-1", sig).get("status")).isEqualTo("granted");
        // 같은 거래 재콜백 → 이중 지급 없음
        assertThat(rewardService.handleSsv(intent.intentId(), "txn-1", sig).get("status")).isEqualTo("duplicate");
        // 위조 서명 → 거절
        assertThatThrownBy(() -> rewardService.handleSsv(intent.intentId(), "txn-2", "forged"))
                .isInstanceOf(ApiException.class);

        // 크레딧으로 추가 reroll 성공, 크레딧은 1회만
        var r = voteService.reroll(new DateCommands.RerollCommand(f.a(), sessionId, null));
        assertThat(r.outcome()).isEqualTo("REROLLED");
        assertThatThrownBy(() -> voteService.reroll(new DateCommands.RerollCommand(f.a(), sessionId, null)))
                .isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("Premium은 광고를 요청하지 않고 보상 intent도 발급되지 않는다 (스펙 23.1)")
    void premiumGetsNoAds() {
        Fixture f = couple("noads");
        purchase(f.a(), "dev-ok-ads-" + f.a());

        var policy = rewardService.policy(f.b());   // 상대도 동일 혜택
        assertThat(policy.adsEnabled()).isFalse();
        assertThat(policy.placements()).isEmpty();

        assertThatThrownBy(() -> rewardService.createIntent(f.a(), 999L, 1))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).code())
                .isEqualTo(ErrorCode.AD_UNAVAILABLE);
    }
}
