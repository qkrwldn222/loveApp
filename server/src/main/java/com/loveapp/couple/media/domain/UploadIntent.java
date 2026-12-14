package com.loveapp.couple.media.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "upload_intents")
public class UploadIntent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "uploader_id", nullable = false)
    private Long uploaderId;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "expected_bytes", nullable = false)
    private Long expectedBytes;

    @Column(name = "reserved_bytes", nullable = false)
    private Long reservedBytes;

    @Column(nullable = false)
    private String status = "RESERVED";

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    protected UploadIntent() {}

    public UploadIntent(Long uploaderId, Long coupleId, String storageKey, String contentType,
                        Long expectedBytes, OffsetDateTime expiresAt) {
        this.uploaderId = uploaderId;
        this.coupleId = coupleId;
        this.storageKey = storageKey;
        this.contentType = contentType;
        this.expectedBytes = expectedBytes;
        this.reservedBytes = expectedBytes;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public Long getUploaderId() { return uploaderId; }
    public Long getCoupleId() { return coupleId; }
    public String getStorageKey() { return storageKey; }
    public String getContentType() { return contentType; }
    public Long getReservedBytes() { return reservedBytes; }
    public String getStatus() { return status; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }

    public boolean isReserved() { return "RESERVED".equals(status); }
    public boolean isExpired(OffsetDateTime now) { return now.isAfter(expiresAt); }

    public void complete() { this.status = "COMPLETED"; }
    public void cancel() { this.status = "CANCELLED"; }
    public void expire() { this.status = "EXPIRED"; }
}
