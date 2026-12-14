package com.loveapp.couple.connection.application.command;

import java.time.OffsetDateTime;

/**
 * 원본 토큰과 6자리 코드는 이 응답에서 딱 한 번 노출된다.
 * 서버는 해시만 저장하므로 이후 다시 조회할 수 없다.
 */
public record CreateInviteResult(long inviteId, String inviteToken, String shortCode, OffsetDateTime expiresAt) {
}
