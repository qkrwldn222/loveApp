package com.loveapp.couple.billing.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

/** 스토어 서버 알림 멱등 기록 (스펙 21.1). 알림은 상태 조회 트리거다. */
@Entity
@Table(name = "billing_events")
public class BillingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String provider;

    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Column(name = "payload_json")
    private String payloadJson;

    @Column(name = "processed_at")
    private OffsetDateTime processedAt;

    protected BillingEvent() {}

    public BillingEvent(String provider, String eventId, String payloadJson) {
        this.provider = provider;
        this.eventId = eventId;
        this.payloadJson = payloadJson;
    }

    public void markProcessed() {
        this.processedAt = OffsetDateTime.now();
    }
}
