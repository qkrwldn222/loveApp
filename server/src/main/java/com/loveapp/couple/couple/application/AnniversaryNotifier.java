package com.loveapp.couple.couple.application;

import com.loveapp.couple.common.util.Anniversaries;
import com.loveapp.couple.couple.domain.Couple;
import com.loveapp.couple.couple.domain.CoupleMembership;
import com.loveapp.couple.couple.domain.CoupleMembershipRepository;
import com.loveapp.couple.couple.domain.CoupleRepository;
import com.loveapp.couple.notification.application.port.NotificationPort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** 기념일 아침 9시 알림. dedup_key로 재실행에도 1회만 적재된다. */
@Component
public class AnniversaryNotifier {

    private final CoupleRepository coupleRepository;
    private final CoupleMembershipRepository membershipRepository;
    private final NotificationPort notificationPort;

    public AnniversaryNotifier(CoupleRepository coupleRepository,
                               CoupleMembershipRepository membershipRepository,
                               NotificationPort notificationPort) {
        this.coupleRepository = coupleRepository;
        this.membershipRepository = membershipRepository;
        this.notificationPort = notificationPort;
    }

    @Scheduled(cron = "0 0 9 * * *")
    @Transactional
    public void notifyToday() {
        LocalDate today = LocalDate.now();
        for (Couple couple : coupleRepository.findByStatus("ACTIVE")) {
            if (couple.getStartedOn() == null) continue;
            for (Anniversaries.Item item : Anniversaries.inRange(couple.getStartedOn(), today, today)) {
                for (CoupleMembership m : membershipRepository.findByCoupleIdAndLeftAtIsNull(couple.getId())) {
                    notificationPort.publishOnce(
                            new NotificationPort.PublishNotificationCommand(
                                    m.getUserId(), couple.getId(), "ANNIVERSARY",
                                    "오늘은 " + item.title() + " 이에요",
                                    "함께한 시간을 축하해요. 오늘 하루 특별하게 보내볼까요?",
                                    "{\"screen\":\"Home\"}"),
                            "ANNIV:" + couple.getId() + ":" + item.date() + ":" + m.getUserId());
                }
            }
        }
    }
}
