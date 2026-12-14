package com.loveapp.couple.media.application.command;

public record CreateUploadIntentCommand(long uploaderId, String contentType, long expectedBytes) {
}
