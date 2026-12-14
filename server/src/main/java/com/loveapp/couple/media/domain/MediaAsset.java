package com.loveapp.couple.media.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "media_assets")
public class MediaAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "mime_type", nullable = false)
    private String mimeType;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    private String checksum;

    @Column(nullable = false)
    private String status = "READY";

    protected MediaAsset() {}

    public MediaAsset(Long ownerId, Long coupleId, String storageKey, String mimeType, Long sizeBytes) {
        this.ownerId = ownerId;
        this.coupleId = coupleId;
        this.storageKey = storageKey;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
    }

    public Long getId() { return id; }
    public Long getCoupleId() { return coupleId; }
    public String getStorageKey() { return storageKey; }
    public Long getSizeBytes() { return sizeBytes; }
    public boolean isReady() { return "READY".equals(status); }

    public void markDeleted() { this.status = "DELETED"; }
}
