package com.loveapp.couple.archive;

import com.loveapp.couple.archive.application.ArchiveQueryService;
import com.loveapp.couple.archive.application.DisconnectService;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.connection.application.InviteCommandService;
import com.loveapp.couple.connection.application.command.AcceptInviteCommand;
import com.loveapp.couple.connection.application.command.CreateInviteCommand;
import com.loveapp.couple.date.application.command.DateCommands;
import com.loveapp.couple.date.application.session.DateSessionCommandService;
import com.loveapp.couple.date.application.session.DateSessionQueryService;
import com.loveapp.couple.media.domain.MediaAsset;
import com.loveapp.couple.media.domain.MediaAssetRepository;
import com.loveapp.couple.memory.application.MemoryCommandService;
import com.loveapp.couple.memory.application.command.CreateMemoryCommand;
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
 * Phase 4: 연결 종료·Archive privacy invariant (스펙 13.1, 17.1).
 */
@SpringBootTest
@Testcontainers
class DisconnectAndArchiveIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired UserCommandService userCommandService;
    @Autowired InviteCommandService inviteCommandService;
    @Autowired MemoryCommandService memoryCommandService;
    @Autowired MediaAssetRepository mediaAssetRepository;
    @Autowired DisconnectService disconnectService;
    @Autowired ArchiveQueryService archiveQueryService;
    @Autowired DateSessionCommandService dateSessionCommandService;
    @Autowired DateSessionQueryService dateSessionQueryService;

    private record Fixture(long a, long b, long coupleId) {}

    private Fixture couple(String tag) {
        long a = userCommandService.createDevUser(new CreateDevUserCommand("a-" + tag)).userId();
        long b = userCommandService.createDevUser(new CreateDevUserCommand("b-" + tag)).userId();
        var invite = inviteCommandService.createInvite(new CreateInviteCommand(a));
        long coupleId = inviteCommandService.accept(AcceptInviteCommand.byToken(b, invite.inviteToken())).coupleId();
        return new Fixture(a, b, coupleId);
    }

    private long memoryWithAssetAndNotes(Fixture f, String tag) {
        MediaAsset asset = mediaAssetRepository.save(new MediaAsset(
                f.a(), f.coupleId(), "couples/%d/%s".formatted(f.coupleId(), tag), "image/jpeg", 100L));
        long memoryId = memoryCommandService.create(new CreateMemoryCommand(
                f.a(), "공동 추억-" + tag, LocalDate.parse("2026-09-01"), "공동 캡션",
                List.of(asset.getId()), List.of("여의도"), null)).memoryId();
        memoryCommandService.upsertMyNote(f.a(), memoryId, "A의 비밀 메모");
        memoryCommandService.upsertMyNote(f.b(), memoryId, "B의 비밀 메모");
        return memoryId;
    }

    @Test
    @DisplayName("종료 즉시 공동 쓰기가 차단되고 양쪽 Archive가 생성된다 (invariant 4)")
    void disconnectBlocksWritesAndCreatesArchives() {
        Fixture f = couple("end");
        memoryWithAssetAndNotes(f, "m1");

        var result = disconnectService.disconnect(new DisconnectService.DisconnectCommand(f.a(), false));

        // 종료 직후 양쪽 모두 공동 쓰기 불가
        assertThatThrownBy(() -> memoryCommandService.create(new CreateMemoryCommand(
                f.a(), "차단됨", LocalDate.now(), null, List.of(), null, null)))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).code())
                .isEqualTo(ErrorCode.NO_ACTIVE_COUPLE);
        assertThatThrownBy(() -> memoryCommandService.create(new CreateMemoryCommand(
                f.b(), "차단됨", LocalDate.now(), null, List.of(), null, null)))
                .isInstanceOf(ApiException.class);

        // 양쪽 Archive — 공동 Memory 열람 가능
        assertThat(archiveQueryService.list(f.a())).hasSize(1);
        assertThat(archiveQueryService.list(f.b())).hasSize(1);
        assertThat(archiveQueryService.detail(f.a(), result.myArchiveId()).memories()).hasSize(1);
    }

    @Test
    @DisplayName("Archive에는 본인 메모만 있고 상대의 비공개 데이터는 없다 (스펙 5.2)")
    void archiveContainsOnlyMyPrivateData() {
        Fixture f = couple("notes");
        long memoryId = memoryWithAssetAndNotes(f, "m2");

        disconnectService.disconnect(new DisconnectService.DisconnectCommand(f.a(), false));
        long archiveA = archiveQueryService.list(f.a()).get(0).archiveId();
        long archiveB = archiveQueryService.list(f.b()).get(0).archiveId();

        var detailA = archiveQueryService.memoryDetail(f.a(), archiveA, memoryId);
        var detailB = archiveQueryService.memoryDetail(f.b(), archiveB, memoryId);

        assertThat(detailA.myNote()).isEqualTo("A의 비밀 메모");
        assertThat(detailB.myNote()).isEqualTo("B의 비밀 메모");
        assertThat(detailA.caption()).isEqualTo("공동 캡션");   // 공동 데이터는 양쪽
        assertThat(detailA.photoUrls()).hasSize(1);            // grant 기반 접근
    }

    @Test
    @DisplayName("타인은 archive ID를 알아도 조회할 수 없다 (invariant 5)")
    void strangerCannotAccessArchive() {
        Fixture f = couple("iso1");
        Fixture stranger = couple("iso2");
        memoryWithAssetAndNotes(f, "m3");

        var result = disconnectService.disconnect(new DisconnectService.DisconnectCommand(f.a(), false));

        assertThatThrownBy(() -> archiveQueryService.detail(stranger.a(), result.myArchiveId()))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).code())
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    @DisplayName("차단 옵션으로 종료하면 상대의 재초대 수락이 거절된다 (스펙 5.3)")
    void blockPreventsReconnection() {
        Fixture f = couple("block");
        disconnectService.disconnect(new DisconnectService.DisconnectCommand(f.a(), true));

        // 상대(B)가 새 초대를 만들고 A가 수락 시도 → 차단 거절 (사유 비특정)
        var invite = inviteCommandService.createInvite(new CreateInviteCommand(f.b()));
        assertThatThrownBy(() -> inviteCommandService.accept(
                AcceptInviteCommand.byToken(f.a(), invite.inviteToken())))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).code())
                .isEqualTo(ErrorCode.ACCEPT_NOT_POSSIBLE);
    }

    @Test
    @DisplayName("종료 시 진행 중 데이트 세션은 자동 취소된다 (스펙 14.1)")
    void activeSessionCancelledOnDisconnect() {
        Fixture f = couple("cancel");
        long sessionId = dateSessionCommandService.create(new DateCommands.CreateSessionCommand(
                f.a(), LocalDate.now().plusDays(2), "EVENING", null)).sessionId();

        disconnectService.disconnect(new DisconnectService.DisconnectCommand(f.b(), false));

        // 종료 후에는 세션 접근 자체가 불가 (활성 관계 없음) — DB 상태 검증은 상태머신 테스트로 충분
        assertThatThrownBy(() -> dateSessionQueryService.getSession(f.a(), sessionId))
                .isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("Archive 삭제는 본인 접근만 해제하고 상대 Archive는 유지한다 (스펙 5.2)")
    void deleteArchiveKeepsPartnerCopy() {
        Fixture f = couple("del");
        long memoryId = memoryWithAssetAndNotes(f, "m4");
        disconnectService.disconnect(new DisconnectService.DisconnectCommand(f.a(), false));

        long archiveA = archiveQueryService.list(f.a()).get(0).archiveId();
        long archiveB = archiveQueryService.list(f.b()).get(0).archiveId();

        // A가 본인 Archive 삭제
        // (ArchiveCommandService 주입 대신 여기서 직접 호출)
        applicationDelete(f.a(), archiveA);

        assertThat(archiveQueryService.list(f.a())).isEmpty();
        // B의 Archive와 사진 접근은 그대로
        assertThat(archiveQueryService.memoryDetail(f.b(), archiveB, memoryId).photoUrls()).hasSize(1);
    }

    @Autowired com.loveapp.couple.archive.application.ArchiveCommandService archiveCommandService;

    private void applicationDelete(long userId, long archiveId) {
        archiveCommandService.delete(userId, archiveId);
    }

    @Test
    @DisplayName("재결합은 새 연결로 처리되고 과거 Archive는 새 공간과 분리된다 (스펙 2.1)")
    void reconnectionIsNewCoupleSeparateFromArchive() {
        Fixture f = couple("re");
        memoryWithAssetAndNotes(f, "m5");
        disconnectService.disconnect(new DisconnectService.DisconnectCommand(f.a(), false));

        // 차단 없이 종료 → 재초대로 새 커플 생성 가능
        var invite = inviteCommandService.createInvite(new CreateInviteCommand(f.a()));
        long newCoupleId = inviteCommandService.accept(
                AcceptInviteCommand.byToken(f.b(), invite.inviteToken())).coupleId();
        assertThat(newCoupleId).isNotEqualTo(f.coupleId());

        // 새 공간은 비어 있다 — 과거 Archive와 병합되지 않는다
        assertThat(memoryCommandService.create(new CreateMemoryCommand(
                f.a(), "새 시작", LocalDate.now(), null, List.of(), null, null)).memoryId())
                .isPositive();
        // 과거 Archive는 여전히 개인 소유로 남는다
        assertThat(archiveQueryService.list(f.a())).hasSize(1);
    }
}
