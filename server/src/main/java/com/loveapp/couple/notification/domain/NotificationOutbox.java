package com.loveapp.couple.notification.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "notification_outbox")
public class NotificationOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_id", nullable = false)
    private Long recipientId;

    @Column(name = "couple_id")
    private Long coupleId;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String body;

    @Column(name = "payload_json")
    private String payloadJson;

    @Column(nullable = false)
    private String status = "PENDING";

    /** 스케줄러 재실행에도 같은 알림을 두 번 넣지 않기 위한 키 (nullable, unique). */
    @Column(name = "dedup_key")
    private String dedupKey;

    @Column(name = "created_at", nullable = false, updatable = false, insertable = false)
    private OffsetDateTime createdAt;

    protected NotificationOutbox() {}

    public NotificationOutbox(Long recipientId, Long coupleId, String type,
                              String title, String body, String payloadJson) {
        this(recipientId, coupleId, type, title, body, payloadJson, null);
    }

    public NotificationOutbox(Long recipientId, Long coupleId, String type,
                              String title, String body, String payloadJson, String dedupKey) {
        this.recipientId = recipientId;
        this.coupleId = coupleId;
        this.type = type;
        this.title = title;
        this.body = body;
        this.payloadJson = payloadJson;
        this.dedupKey = dedupKey;
    }

    public void markSent() { this.status = "SENT"; }
    public void markFailed() { this.status = "FAILED"; }
    public void markNoToken() { this.status = "NO_TOKEN"; }

    public Long getId() { return id; }
    public Long getRecipientId() { return recipientId; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getStatus() { return status; }
}
