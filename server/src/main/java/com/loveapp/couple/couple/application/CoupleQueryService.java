package com.loveapp.couple.couple.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.util.Anniversaries;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.query.CurrentCoupleView;
import com.loveapp.couple.couple.infrastructure.mybatis.CoupleQueryMapper;
import com.loveapp.couple.media.application.port.MediaAccessPort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class CoupleQueryService {

    private final CoupleQueryMapper coupleQueryMapper;
    private final MediaAccessPort mediaAccessPort;

    public CoupleQueryService(CoupleQueryMapper coupleQueryMapper, MediaAccessPort mediaAccessPort) {
        this.coupleQueryMapper = coupleQueryMapper;
        this.mediaAccessPort = mediaAccessPort;
    }

    public CurrentCoupleView getCurrentCouple(long userId) {
        CurrentCoupleView view = coupleQueryMapper.findCurrentCouple(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));

        LocalDate today = LocalDate.now();
        List<CurrentCoupleView.BirthdayBadge> birthdays = new ArrayList<>();
        addBirthday(birthdays, view.getMyDisplayName(), view.myBirthday(), today);
        addBirthday(birthdays, view.getPartnerDisplayName(), view.partnerBirthday(), today);
        birthdays.sort((a, b) -> Long.compare(a.dday(), b.dday()));

        // 내 화면 커버 = 개인 오버라이드 우선, 없으면 공유 커버 (나만 보기 기능)
        String coverKey = view.personalCoverKey() != null ? view.personalCoverKey() : view.sharedCoverKey();
        String coverScope = view.personalCoverKey() != null ? "PERSONAL"
                : view.sharedCoverKey() != null ? "SHARED" : null;

        CurrentCoupleView.AnniversaryBadge nextAnniversary = view.getStartedOn() == null ? null
                : Anniversaries.next(view.getStartedOn(), today)
                        .map(a -> new CurrentCoupleView.AnniversaryBadge(
                                a.title(), a.date(), ChronoUnit.DAYS.between(today, a.date())))
                        .orElse(null);

        view.enrich(
                presignOrNull(view.myAvatarKey()),
                presignOrNull(view.partnerAvatarKey()),
                presignOrNull(coverKey),
                coverScope,
                birthdays,
                nextAnniversary);
        return view;
    }

    /** 다음 생일 D-day와 그 생일에 도달하는 만 나이. */
    private void addBirthday(List<CurrentCoupleView.BirthdayBadge> out,
                             String name, LocalDate birthday, LocalDate today) {
        if (birthday == null) return;
        LocalDate next = birthday.withYear(today.getYear());
        if (next.isBefore(today)) next = next.plusYears(1);
        long dday = ChronoUnit.DAYS.between(today, next);
        int age = Period.between(birthday, next).getYears();   // 다가오는 생일 기준 만 나이
        out.add(new CurrentCoupleView.BirthdayBadge(name, birthday, dday, age));
    }

    private String presignOrNull(String storageKey) {
        return storageKey == null ? null : mediaAccessPort.presignGet(storageKey);
    }
}
