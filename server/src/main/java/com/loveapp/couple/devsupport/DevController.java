package com.loveapp.couple.devsupport;

import com.loveapp.couple.common.security.JwtProvider;
import com.loveapp.couple.couple.application.AnniversaryNotifier;
import com.loveapp.couple.memory.application.EventReminderNotifier;
import com.loveapp.couple.notification.application.NotificationQueryService;
import com.loveapp.couple.user.application.UserCommandService;
import com.loveapp.couple.user.application.command.CreateDevUserCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * 로컬 개발 전용 도구 (TESTING.md L2).
 * local 프로파일에서만 빈이 생성된다 — 운영 빌드에 이 엔드포인트는 존재하지 않는다.
 */
@RestController
@RequestMapping("/dev")
@Profile("local")
public class DevController {

    private final UserCommandService userCommandService;
    private final NotificationQueryService notificationQueryService;
    private final JwtProvider jwtProvider;
    private final AnniversaryNotifier anniversaryNotifier;
    private final EventReminderNotifier eventReminderNotifier;

    public DevController(UserCommandService userCommandService,
                         NotificationQueryService notificationQueryService,
                         JwtProvider jwtProvider,
                         AnniversaryNotifier anniversaryNotifier,
                         EventReminderNotifier eventReminderNotifier) {
        this.userCommandService = userCommandService;
        this.notificationQueryService = notificationQueryService;
        this.jwtProvider = jwtProvider;
        this.anniversaryNotifier = anniversaryNotifier;
        this.eventReminderNotifier = eventReminderNotifier;
    }

    public record CreateTestUserRequest(@NotBlank String displayName) {}

    public record TestUserResponse(long userId, String displayName, String accessToken) {}

    /** 소셜 로그인 우회 테스트 계정 생성 + 토큰 발급. */
    @PostMapping("/test-users")
    @ResponseStatus(HttpStatus.CREATED)
    public TestUserResponse createTestUser(@Valid @RequestBody CreateTestUserRequest request) {
        var result = userCommandService.createDevUser(new CreateDevUserCommand(request.displayName()));
        return new TestUserResponse(result.userId(), result.displayName(),
                jwtProvider.issueAccessToken(result.userId()));
    }

    /** cron을 기다리지 않고 스케줄러를 즉시 실행 — 리마인드·기념일 알림 검증용. */
    @PostMapping("/run-notifiers")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void runNotifiers() {
        anniversaryNotifier.notifyToday();
        eventReminderNotifier.remindTomorrow();
    }

    public record OutboxRow(Long id, String type, String title, String body, String status) {}

    /** 로컬 Push 발송 내용 검증용 (TESTING.md L2 — APNs/FCM 대체). */
    @GetMapping("/notifications/{userId}")
    public java.util.List<OutboxRow> notifications(@PathVariable long userId) {
        return notificationQueryService.findRecent(userId).stream()
                .map(n -> new OutboxRow(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getStatus()))
                .toList();
    }
}
