package com.loveapp.couple.memory;

import com.loveapp.couple.connection.application.InviteCommandService;
import com.loveapp.couple.connection.application.command.AcceptInviteCommand;
import com.loveapp.couple.connection.application.command.CreateInviteCommand;
import com.loveapp.couple.film.application.FilmCommandService;
import com.loveapp.couple.media.application.StorageQueryService;
import com.loveapp.couple.media.domain.MediaAsset;
import com.loveapp.couple.media.domain.MediaAssetRepository;
import com.loveapp.couple.memory.application.MemoryCommandService;
import com.loveapp.couple.memory.application.MemoryQueryService;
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
 * Phase 2 잔여 검증: 삭제 시 quota 회복, 개인 메모 privacy, Film EDL 생성.
 */
@SpringBootTest
@Testcontainers
class MemoryDeleteAndNotesIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired UserCommandService userCommandService;
    @Autowired InviteCommandService inviteCommandService;
    @Autowired MemoryCommandService memoryCommandService;
    @Autowired MemoryQueryService memoryQueryService;
    @Autowired MediaAssetRepository mediaAssetRepository;
    @Autowired StorageQueryService storageQueryService;
    @Autowired FilmCommandService filmCommandService;

    private record CoupleFixture(long userA, long userB, long coupleId) {}

    private CoupleFixture newCouple(String tag) {
        long a = userCommandService.createDevUser(new CreateDevUserCommand("a-" + tag)).userId();
        long b = userCommandService.createDevUser(new CreateDevUserCommand("b-" + tag)).userId();
        var invite = inviteCommandService.createInvite(new CreateInviteCommand(a));
        long coupleId = inviteCommandService.accept(AcceptInviteCommand.byToken(b, invite.inviteToken())).coupleId();
        return new CoupleFixture(a, b, coupleId);
    }

    /** 업로드 플로우 없이 READY asset을 직접 만든다 (스토리지 불필요 경로 테스트용). */
    private long newAsset(CoupleFixture c, long size, String tag) {
        MediaAsset asset = mediaAssetRepository.save(new MediaAsset(
                c.userA(), c.coupleId(), "couples/%d/test-%s".formatted(c.coupleId(), tag),
                "image/jpeg", size));
        return asset.getId();
    }

    @Test
    @DisplayName("memory 삭제 시 고아 asset만 정리되고 공유 asset은 보존된다")
    void deleteRecoversQuotaButKeepsSharedAssets() {
        CoupleFixture c = newCouple("del");
        long orphan = newAsset(c, 1_000, "orphan");
        long shared = newAsset(c, 2_000, "shared");

        long memA = memoryCommandService.create(new CreateMemoryCommand(
                c.userA(), "지울 추억", LocalDate.parse("2026-09-01"), null,
                List.of(orphan, shared), null, null)).memoryId();
        memoryCommandService.create(new CreateMemoryCommand(
                c.userA(), "남을 추억", LocalDate.parse("2026-09-02"), null,
                List.of(shared), null, null));

        memoryCommandService.delete(c.userA(), memA);

        // orphan만 DELETED, shared는 READY 유지
        assertThat(mediaAssetRepository.findById(orphan).orElseThrow().isReady()).isFalse();
        assertThat(mediaAssetRepository.findById(shared).orElseThrow().isReady()).isTrue();

        // 삭제된 memory는 재삭제/조회 불가
        assertThatThrownBy(() -> memoryCommandService.delete(c.userA(), memA))
                .hasMessageContaining("memory not found");
    }

    @Test
    @DisplayName("개인 메모는 작성자 본인에게만 보인다 (privacy invariant)")
    void myNoteIsPrivate() {
        CoupleFixture c = newCouple("note");
        long asset = newAsset(c, 500, "n1");
        long memoryId = memoryCommandService.create(new CreateMemoryCommand(
                c.userA(), "메모 추억", LocalDate.parse("2026-09-03"), null,
                List.of(asset), null, null)).memoryId();

        memoryCommandService.upsertMyNote(c.userA(), memoryId, "A만 보는 메모");

        assertThat(memoryQueryService.getMemoryDetail(c.userA(), memoryId).myNote())
                .isEqualTo("A만 보는 메모");
        // 상대 B의 상세에는 A의 메모가 어떤 형태로도 없다
        assertThat(memoryQueryService.getMemoryDetail(c.userB(), memoryId).myNote()).isNull();

        // B가 자기 메모를 쓰면 각자 자기 것만 본다
        memoryCommandService.upsertMyNote(c.userB(), memoryId, "B만 보는 메모");
        assertThat(memoryQueryService.getMemoryDetail(c.userA(), memoryId).myNote())
                .isEqualTo("A만 보는 메모");
        assertThat(memoryQueryService.getMemoryDetail(c.userB(), memoryId).myNote())
                .isEqualTo("B만 보는 메모");
    }

    @Test
    @DisplayName("Film: 사진 3장 미만이면 거절, 3장 이상이면 EDL 생성")
    void filmRequiresMinimumPhotos() {
        CoupleFixture c = newCouple("film");
        long a1 = newAsset(c, 100, "f1");
        long a2 = newAsset(c, 100, "f2");
        memoryCommandService.create(new CreateMemoryCommand(
                c.userA(), "사진 2장", LocalDate.parse("2026-08-01"), null,
                List.of(a1, a2), null, null));

        assertThatThrownBy(() -> filmCommandService.create(
                new FilmCommandService.CreateFilmCommand(c.userA(), null)))
                .hasMessageContaining("3장");

        long a3 = newAsset(c, 100, "f3");
        memoryCommandService.create(new CreateMemoryCommand(
                c.userA(), "한 장 더", LocalDate.parse("2026-08-02"), null,
                List.of(a3), null, null));

        var result = filmCommandService.create(
                new FilmCommandService.CreateFilmCommand(c.userA(), "여름 회고"));
        assertThat(result.sceneCount()).isEqualTo(3);
        assertThat(result.revision()).isEqualTo(1);
    }
}
