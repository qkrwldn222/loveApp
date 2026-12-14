package com.loveapp.couple.memory.presentation;

import com.loveapp.couple.memory.application.CalendarService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/couples/current/events")
public class CalendarController {

    private final CalendarService calendarService;

    public CalendarController(CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    public record CreateEventRequest(@NotBlank String title, @NotNull LocalDate eventOn, String memo) {}

    @GetMapping
    public CalendarService.MonthView month(@AuthenticationPrincipal Long userId,
                                           @RequestParam("month") String month) {
        return calendarService.month(userId, month);
    }

    /** 홈 카드용: 다가오는 약속 + 아직 기록 안 남긴 지난 약속. */
    @GetMapping("/glance")
    public CalendarService.HomeGlanceView glance(@AuthenticationPrincipal Long userId) {
        return calendarService.homeGlance(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarService.CalendarItem create(@AuthenticationPrincipal Long userId,
                                               @Valid @RequestBody CreateEventRequest req) {
        return calendarService.create(new CalendarService.CreateEventCommand(
                userId, req.title(), req.eventOn(), req.memo()));
    }

    @DeleteMapping("/{eventId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal Long userId, @PathVariable long eventId) {
        calendarService.cancel(userId, eventId);
    }
}
