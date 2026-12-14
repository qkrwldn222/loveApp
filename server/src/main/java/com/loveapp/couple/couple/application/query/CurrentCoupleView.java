package com.loveapp.couple.couple.application.query;

import java.time.LocalDate;
import java.util.List;

/**
 * GET /couples/current 응답 읽기 모델.
 * partner에는 표시 이름·아바타·생일(공유 공개 정보)만 포함한다 — 이메일/개인 데이터 금지.
 */
public class CurrentCoupleView {
    private Long coupleId;
    private String name;
    private LocalDate startedOn;
    private Long daysTogether;

    private String myDisplayName;
    private String partnerDisplayName;

    // 내부 매핑용 storage key — service가 URL로 바꾼 뒤 응답에는 URL만 나간다
    private String myAvatarKey;
    private String partnerAvatarKey;
    private String sharedCoverKey;
    private String personalCoverKey;

    private LocalDate myBirthday;
    private LocalDate partnerBirthday;

    private String myAvatarUrl;
    private String partnerAvatarUrl;
    private String coverUrl;
    /** PERSONAL(나만 보는 커버) / SHARED / null(커버 없음). */
    private String coverScope;

    /** 다가오는 생일 배지: 이름·D-day·만 나이(다가오는 생일 기준 나이). */
    public record BirthdayBadge(String displayName, LocalDate birthday, long dday, int internationalAge) {}

    /** 다가오는 기념일 배지 (100일 단위·1000일·주년 자동 계산). */
    public record AnniversaryBadge(String title, LocalDate date, long dday) {}

    private List<BirthdayBadge> birthdays;
    private AnniversaryBadge nextAnniversary;

    public Long getCoupleId() { return coupleId; }
    public String getName() { return name; }
    public LocalDate getStartedOn() { return startedOn; }
    public Long getDaysTogether() { return daysTogether; }
    public String getMyDisplayName() { return myDisplayName; }
    public String getPartnerDisplayName() { return partnerDisplayName; }
    public String getMyAvatarUrl() { return myAvatarUrl; }
    public String getPartnerAvatarUrl() { return partnerAvatarUrl; }
    public String getCoverUrl() { return coverUrl; }
    public String getCoverScope() { return coverScope; }
    public List<BirthdayBadge> getBirthdays() { return birthdays; }
    public AnniversaryBadge getNextAnniversary() { return nextAnniversary; }

    // ── service 내부용 (JSON 미노출을 위해 getter 규약 밖 이름) ──
    public String myAvatarKey() { return myAvatarKey; }
    public String partnerAvatarKey() { return partnerAvatarKey; }
    public String sharedCoverKey() { return sharedCoverKey; }
    public String personalCoverKey() { return personalCoverKey; }
    public LocalDate myBirthday() { return myBirthday; }
    public LocalDate partnerBirthday() { return partnerBirthday; }

    public void enrich(String myAvatarUrl, String partnerAvatarUrl, String coverUrl,
                       String coverScope, List<BirthdayBadge> birthdays, AnniversaryBadge nextAnniversary) {
        this.myAvatarUrl = myAvatarUrl;
        this.partnerAvatarUrl = partnerAvatarUrl;
        this.coverUrl = coverUrl;
        this.coverScope = coverScope;
        this.birthdays = birthdays;
        this.nextAnniversary = nextAnniversary;
    }
}
