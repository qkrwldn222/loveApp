package com.loveapp.couple.notification.infrastructure.push;

import com.loveapp.couple.notification.application.PushSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Expo Push API (https://docs.expo.dev/push-notifications/sending-notifications/).
 * Expo 앱이라 FCM/APNs 키 없이 ExponentPushToken으로 발송 가능 — Dev Build/실기기에서 동작.
 * payload에는 화면 라우팅용 최소 정보만 담는다 (민감정보 금지 — 스펙 8장).
 */
@Component
@ConditionalOnProperty(name = "app.push.mode", havingValue = "expo")
public class ExpoPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(ExpoPushSender.class);

    private final RestClient client = RestClient.builder()
            .baseUrl("https://exp.host/--/api/v2/push")
            .build();

    @Override
    @SuppressWarnings("unchecked")
    public List<String> send(List<PushMessage> messages) {
        List<String> failed = new ArrayList<>();
        // Expo는 100개까지 배치 허용 — 우리 디스패처 배치(20)면 충분
        List<Map<String, Object>> body = messages.stream()
                .map(m -> Map.<String, Object>of(
                        "to", m.token(),
                        "title", m.title(),
                        "body", m.body(),
                        "sound", "default"))
                .toList();
        try {
            Map<String, Object> res = client.post().uri("/send")
                    .header("Content-Type", "application/json")
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            List<Map<String, Object>> data = res == null ? List.of()
                    : (List<Map<String, Object>>) res.getOrDefault("data", List.of());
            for (int i = 0; i < data.size() && i < messages.size(); i++) {
                if (!"ok".equals(data.get(i).get("status"))) {
                    failed.add(messages.get(i).token());
                }
            }
        } catch (Exception e) {
            log.warn("expo push send failed: {}", e.getMessage());
            messages.forEach(m -> failed.add(m.token()));
        }
        return failed;
    }
}
