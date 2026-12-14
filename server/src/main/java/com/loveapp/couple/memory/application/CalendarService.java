package com.loveapp.couple.memory.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.common.util.Anniversaries;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.memory.domain.CoupleEvent;
import com.loveapp.couple.memory.domain.CoupleEventRepository;
import com.loveapp.couple.memory.infrastructure.mybatis.MemoryQueryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * 캘린더 (사용자 방향 2026-09-16): 약속을 달력에 기록하고,
 * 다녀온 약속은 '기록 남기기'로 추억(Memory)에 자연스럽게 이어진다.
 */
@Service
public class CalendarService {

    private final CoupleEventRepository eventRepository;
    private final MemoryQueryMapper memoryQueryMapper;
    private final CoupleAccessPort coupleAccessPort;

    public CalendarService(CoupleEventRepository eventRepository,
                           MemoryQueryMapper memoryQueryMapper,
                           CoupleAccessPort coupleAccessPort) {
        this.eventRepository = eventRepository;
        this.memoryQueryMapper = memoryQueryMapper;
        this.coupleAccessPort = coupleAccessPort;
    }

    public record CalendarItem(String type, Long eventId, String title, LocalDate date,
                               String memo, String status, Long memoryId) {}

    public record MonthView(String month, List<CalendarItem> items) {}

    public record CreateEventCommand(long requesterId, String title, LocalDate eventOn, String memo) {}

    public record HomeGlanceView(List<CalendarItem> upcoming, List<CalendarItem> unrecorded) {}

    /** 달력 월 조회: 약속 + 생일 + 기념일(100일 단위·1000일·주년). */
    @Transactional(readOnly = true)
    public MonthView month(long userId, String yearMonth) {
        long coupleId = requireCoupleId(userId);
        YearMonth ym = YearMonth.parse(yearMonth);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();

        List<CalendarItem> items = new ArrayList<>();
        eventRepository.findByCoupleIdAndEventOnBetweenAndStatusNotOrderByEventOn(
                        coupleId, from, to, "CANCELLED")
                .forEach(e -> items.add(toItem(e)));

        // 생일 (couple 조회의 공유 공개 정보 재사용 — MyBatis read)
        memoryQueryMapper.findCoupleBirthdays(coupleId).forEach(b -> {
            if (b.getBirthday() == null) return;
            LocalDate inMonth = b.getBirthday().withYear(ym.getYear());
            if (!inMonth.isBefore(from) && !inMonth.isAfter(to)) {
                items.add(new CalendarItem("BIRTHDAY", null,
                        b.getDisplayName() + " 생일 🎂", inMonth, null, null, null));
            }
        });

        // 기념일: 관계 시작일 기준 자동 계산 (저장 안 함)
        coupleAccessPort.findStartedOn(coupleId).ifPresent(startedOn ->
                Anniversaries.inRange(startedOn, from, to).forEach(a ->
                        items.add(new CalendarItem("ANNIVERSARY", null, a.title(), a.date(), null, null, null))));

        items.sort((a, b) -> a.date().compareTo(b.date()));
        return new MonthView(yearMonth, items);
    }

    /** 홈용: 다가오는 약속 + 아직 기록 안 남긴 지난 약속. */
    @Transactional(readOnly = true)
    public HomeGlanceView homeGlance(long userId) {
        long coupleId = requireCoupleId(userId);
        LocalDate today = LocalDate.now();
        List<CalendarItem> upcoming = eventRepository
                .findTop5ByCoupleIdAndStatusAndEventOnGreaterThanEqualOrderByEventOn(coupleId, "PLANNED", today)
                .stream().map(this::toItem).toList();
        List<CalendarItem> unrecorded = eventRepository
                .findTop3ByCoupleIdAndStatusAndEventOnLessThanOrderByEventOnDesc(coupleId, "PLANNED", today)
                .stream().map(this::toItem).toList();
        return new HomeGlanceView(upcoming, unrecorded);
    }

    @Transactional
    public CalendarItem create(CreateEventCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        if (cmd.title() == null || cmd.title().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "약속 이름을 입력해주세요");
        }
        CoupleEvent event = eventRepository.save(new CoupleEvent(
                coupleId, cmd.title().trim(), cmd.eventOn(), cmd.memo(), cmd.requesterId()));
        return toItem(event);
    }

    @Transactional
    public void cancel(long requesterId, long eventId) {
        long coupleId = requireCoupleId(requesterId);
        CoupleEvent event = eventRepository.findByIdAndCoupleId(eventId, coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "약속을 찾을 수 없어요"));
        event.cancel();
    }

    /** Memory 생성 후 약속에 연결 — MemoryCommandService에서 호출한다. */
    @Transactional
    public void attachMemory(long coupleId, long eventId, long memoryId) {
        eventRepository.findByIdAndCoupleId(eventId, coupleId)
                .ifPresent(e -> e.attachMemory(memoryId));
    }

    private CalendarItem toItem(CoupleEvent e) {
        return new CalendarItem("EVENT", e.getId(), e.getTitle(), e.getEventOn(),
                e.getMemo(), e.getStatus(), e.getMemoryId());
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
