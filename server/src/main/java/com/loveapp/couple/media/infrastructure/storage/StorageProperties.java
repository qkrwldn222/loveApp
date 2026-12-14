package com.loveapp.couple.media.infrastructure.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
        String endpoint,
        String region,
        String bucket,
        String accessKey,
        String secretKey,
        long uploadUrlTtlSeconds,
        long downloadUrlTtlSeconds) {
}
