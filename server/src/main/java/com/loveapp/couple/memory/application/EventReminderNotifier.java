package com.loveapp.couple.memory.application;

import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.memory.domain.CoupleEvent;
import com.loveapp.couple.memory.domain.CoupleEventRepository;
import com.loveapp.couple.notification.application.port.NotificationPort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * 약속 전날 저녁 6시 리마인드 — 양쪽 모두에게.
 * 미응답 독촉·감시형 푸시는 만들지 않는다 (CLAUDE.md).
 */
@Component
public class EventReminderNotifier {

    private final CoupleEventRepository eventRepository;
    private final CoupleAccessPort coupleAccessPort;
    private final NotificationPort notificationPort;

    public EventReminderNotifier(CoupleEventRepository eventRepository,
                                 CoupleAccessPort coupleAccessPort,
                                 NotificationPort notificationPort) {
        this.eventRepository = eventRepository;
        this.coupleAccessPort = coupleAccessPort;
        this.notificationPort = notificationPort;
    }

    @Scheduled(cron = "0 0 18 * * *")
    @Transactional
    public void remindTomorrow() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        for (CoupleEvent event : eventRepository.findByEventOnAndStatus(tomorrow, "PLANNED")) {
            for (Long memberId : coupleAccessPort.findActiveMemberIds(event.getCoupleId())) {
                notificationPort.publishOnce(
                        new NotificationPort.PublishNotificationCommand(
                                memberId, event.getCoupleId(), "EVENT_REMINDER",
                                "내일 약속이 있어요 📌",
                                "'" + event.getTitle() + "' — 내일이에요. 설레는 준비 되셨나요?",
                                "{\"screen\":\"Calendar\"}"),
                        "EVTRM:" + event.getId() + ":" + memberId);
            }
        }
    }
}
