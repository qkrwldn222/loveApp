package com.loveapp.couple.connection.application;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** 암호학적으로 안전한 초대 토큰·6자리 코드 생성과 SHA-256 해시 (스펙 3.2). */
@Component
public class InviteTokenGenerator {

    private final SecureRandom random = new SecureRandom();

    /** URL-safe 256bit 토큰. */
    public String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** 사람이 입력할 6자리 숫자 코드. */
    public String newShortCode() {
        return String.format("%06d", random.nextInt(1_000_000));
    }

    public String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
