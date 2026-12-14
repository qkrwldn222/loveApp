package com.loveapp.couple.billing.presentation;

import com.loveapp.couple.billing.application.BillingCommandService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 스토어 서버 알림 (스펙 21.1, 24.2). 서버 간 검증 전용 — 앱 토큰으로 접근 불가.
 * v1: event_id 멱등 기록. TODO(출시 전): 서명 검증 + 최신 스토어 상태 재조회 + 일일 대사.
 */
@RestController
@RequestMapping("/webhooks")
public class BillingWebhookController {

    private final BillingCommandService commandService;

    public BillingWebhookController(BillingCommandService commandService) {
        this.commandService = commandService;
    }

    @PostMapping("/apple")
    public Map<String, String> apple(@RequestBody Map<String, Object> payload) {
        String eventId = String.valueOf(payload.getOrDefault("notificationUUID", "unknown"));
        commandService.recordWebhookEvent("APPLE", eventId, payload.toString());
        return Map.of("status", "ok");
    }

    @PostMapping("/google")
    public Map<String, String> google(@RequestBody Map<String, Object> payload) {
        String eventId = String.valueOf(payload.getOrDefault("messageId", "unknown"));
        commandService.recordWebhookEvent("GOOGLE", eventId, payload.toString());
        return Map.of("status", "ok");
    }
}
