package com.loveapp.couple.media.application.command;

import java.time.OffsetDateTime;

public record CreateUploadIntentResult(long intentId, String uploadUrl, OffsetDateTime expiresAt) {
}
