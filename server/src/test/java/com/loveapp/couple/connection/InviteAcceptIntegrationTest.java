package com.loveapp.couple.connection;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.connection.application.InviteCommandService;
import com.loveapp.couple.connection.application.command.AcceptInviteCommand;
import com.loveapp.couple.connection.application.command.CreateInviteCommand;
import com.loveapp.couple.connection.application.command.CreateInviteResult;
import com.loveapp.couple.couple.application.CoupleQueryService;
import com.loveapp.couple.user.application.UserCommandService;
import com.loveapp.couple.user.application.command.CreateDevUserCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 초대 수락 핵심 통합 테스트 (스펙 17.1).
 * 실제 PostgreSQL(Testcontainers)에서 잠금·부분 unique index까지 검증한다.
 */
@SpringBootTest
@Testcontainers
class InviteAcceptIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired InviteCommandService inviteCommandService;
    @Autowired UserCommandService userCommandService;
    @Autowired CoupleQueryService coupleQueryService;

    private long newUser(String name) {
        return userCommandService.createDevUser(new CreateDevUserCommand(name)).userId();
    }

    @Test
    @DisplayName("초대 생성 → 코드 수락 → 양쪽에서 활성 커플 조회")
    void acceptByCode_createsCouple() {
        long inviter = newUser("inviter");
        long accepter = newUser("accepter");

        CreateInviteResult invite = inviteCommandService.createInvite(new CreateInviteCommand(inviter));
        long coupleId = inviteCommandService
                .accept(AcceptInviteCommand.byCode(accepter, invite.shortCode()))
                .coupleId();

        assertThat(coupleQueryService.getCurrentCouple(inviter).getCoupleId()).isEqualTo(coupleId);
        assertThat(coupleQueryService.getCurrentCouple(accepter).getPartnerDisplayName()).isEqualTo("inviter");
    }

    @Test
    @DisplayName("자기 자신의 초대는 수락할 수 없다")
    void selfAcceptForbidden() {
        long inviter = newUser("self");
        CreateInviteResult invite = inviteCommandService.createInvite(new CreateInviteCommand(inviter));

        assertThatThrownBy(() -> inviteCommandService.accept(AcceptInviteCommand.byToken(inviter, invite.inviteToken())))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).code())
                .isEqualTo(ErrorCode.SELF_INVITE_FORBIDDEN);
    }

    @Test
    @DisplayName("사용된 초대는 재수락할 수 없다")
    void usedInviteRejected() {
        long inviter = newUser("i2");
        long accepter = newUser("a2");
        long third = newUser("t2");
        CreateInviteResult invite = inviteCommandService.createInvite(new CreateInviteCommand(inviter));
        inviteCommandService.accept(AcceptInviteCommand.byToken(accepter, invite.inviteToken()));

        assertThatThrownBy(() -> inviteCommandService.accept(AcceptInviteCommand.byToken(third, invite.inviteToken())))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).code())
                .isEqualTo(ErrorCode.INVITE_ALREADY_USED);
    }

    @Test
    @DisplayName("이미 활성 관계가 있으면 다른 초대를 수락할 수 없다")
    void alreadyCoupledCannotAccept() {
        long inviter1 = newUser("i3");
        long inviter2 = newUser("i4");
        long accepter = newUser("a3");

        var invite1 = inviteCommandService.createInvite(new CreateInviteCommand(inviter1));
        var invite2 = inviteCommandService.createInvite(new CreateInviteCommand(inviter2));
        inviteCommandService.accept(AcceptInviteCommand.byToken(accepter, invite1.inviteToken()));

        assertThatThrownBy(() -> inviteCommandService.accept(AcceptInviteCommand.byToken(accepter, invite2.inviteToken())))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).code())
                .isEqualTo(ErrorCode.ACCEPT_NOT_POSSIBLE);
    }

    @Test
    @DisplayName("race: 같은 사용자가 두 초대를 동시에 수락해도 커플은 정확히 1개")
    void concurrentAccept_onlyOneSucceeds() throws Exception {
        long inviter1 = newUser("r1");
        long inviter2 = newUser("r2");
        long accepter = newUser("ra");

        var invite1 = inviteCommandService.createInvite(new CreateInviteCommand(inviter1));
        var invite2 = inviteCommandService.createInvite(new CreateInviteCommand(inviter2));

        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Runnable task1 = () -> tryAccept(start, success, accepter, invite1.inviteToken());
        Runnable task2 = () -> tryAccept(start, success, accepter, invite2.inviteToken());
        pool.submit(task1);
        pool.submit(task2);
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

        // 정확히 1개만 성공. DB 부분 unique index가 최종 방어선.
        assertThat(success.get()).isEqualTo(1);
        assertThat(coupleQueryService.getCurrentCouple(accepter)).isNotNull();
    }

    private void tryAccept(CountDownLatch start, AtomicInteger success, long accepter, String token) {
        try {
            start.await();
            inviteCommandService.accept(AcceptInviteCommand.byToken(accepter, token));
            success.incrementAndGet();
        } catch (Exception ignored) {
            // 실패는 기대된 결과 중 하나
        }
    }
}
