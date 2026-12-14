package com.loveapp.couple.media.application;

import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 확장자/MIME 선언을 믿지 않고 실제 magic bytes를 검사한다 (스펙 22.2).
 * MVP 허용: JPEG, PNG, WebP, GIF, HEIC/HEIF.
 */
@Component
public class ImageSignatureValidator {

    public static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "image/heic", "image/heif");

    public static final int HEAD_LENGTH = 16;

    public boolean isAllowedContentType(String contentType) {
        return contentType != null && ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase());
    }

    /** 첫 16 bytes로 이미지 시그니처를 판별한다. */
    public boolean hasValidImageSignature(byte[] head) {
        if (head == null || head.length < 12) return false;
        // JPEG: FF D8 FF
        if ((head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) return true;
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G') return true;
        // GIF: GIF87a / GIF89a
        if (head[0] == 'G' && head[1] == 'I' && head[2] == 'F' && head[3] == '8') return true;
        // WebP: RIFF....WEBP
        if (head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P') return true;
        // HEIC/HEIF: offset 4부터 'ftyp'
        if (head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p') return true;
        return false;
    }
}
