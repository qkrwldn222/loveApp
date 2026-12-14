package com.loveapp.couple.connection.application.query;

import java.time.OffsetDateTime;

/**
 * 초대 미리보기 (스펙 3.3): 초대자 표시 이름과 만료 시각만 노출한다.
 * 초대자의 이메일·ID 등 민감정보는 포함하지 않는다.
 */
public class InvitePreviewView {
    private String inviterDisplayName;
    private OffsetDateTime expiresAt;
    private String status;

    public String getInviterDisplayName() { return inviterDisplayName; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public String getStatus() { return status; }
}
