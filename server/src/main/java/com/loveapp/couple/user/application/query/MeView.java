package com.loveapp.couple.user.application.query;

/** GET /me 응답 읽기 모델. MyBatis가 직접 매핑한다. */
public class MeView {
    private Long userId;
    private String displayName;
    private boolean hasActiveCouple;

    public Long getUserId() { return userId; }
    public String getDisplayName() { return displayName; }
    public boolean isHasActiveCouple() { return hasActiveCouple; }
}
