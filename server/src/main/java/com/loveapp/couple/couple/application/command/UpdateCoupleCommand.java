package com.loveapp.couple.couple.application.command;

import java.time.LocalDate;

/** 커플명·시작일 수정. null 필드는 변경하지 않는다. */
public record UpdateCoupleCommand(long requesterId, String name, LocalDate startedOn, Long coverAssetId) {
}
