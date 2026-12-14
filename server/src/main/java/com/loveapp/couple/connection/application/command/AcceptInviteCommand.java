package com.loveapp.couple.connection.application.command;

/** token 또는 shortCode 둘 중 하나로 수락한다. */
public record AcceptInviteCommand(long accepterId, String token, String shortCode) {

    public static AcceptInviteCommand byToken(long accepterId, String token) {
        return new AcceptInviteCommand(accepterId, token, null);
    }

    public static AcceptInviteCommand byCode(long accepterId, String shortCode) {
        return new AcceptInviteCommand(accepterId, null, shortCode);
    }
}
