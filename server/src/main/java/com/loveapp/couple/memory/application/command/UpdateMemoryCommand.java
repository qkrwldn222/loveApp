package com.loveapp.couple.memory.application.command;

import java.time.LocalDate;

/** null 필드는 변경하지 않는다. */
public record UpdateMemoryCommand(long requesterId, long memoryId,
                                  String title, LocalDate occurredOn, String caption) {
}
