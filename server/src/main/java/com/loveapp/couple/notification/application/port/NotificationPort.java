package com.loveapp.couple.notification.application.port;

/**
 * 다른 모듈이 알림을 발행할 때 쓰는 유일한 진입점.
 * outbox에 적재만 하며 실제 발송은 worker가 담당한다 (MVP 로컬에서는 dev 조회로 검증).
 * title/body/payload에 민감정보(설문 답변, 토큰, 초대코드)를 넣지 않는다 — 스펙 8장.
 */
public interface NotificationPort {

    void publish(PublishNotificationCommand command);

    /** dedupKey가 이미 적재돼 있으면 무시한다 — 스케줄러성 알림(리마인드·기념일)용. */
    void publishOnce(PublishNotificationCommand command, String dedupKey);

    record PublishNotificationCommand(
            long recipientId,
            Long coupleId,
            String type,
            String title,
            String body,
            String payloadJson) {

        public static PublishNotificationCommand coupleConnected(long recipientId, long coupleId) {
            return new PublishNotificationCommand(
                    recipientId, coupleId, "COUPLE_CONNECTED",
                    "커플 연결 완료", "두 분의 공간이 만들어졌어요.",
                    "{\"coupleId\":" + coupleId + "}");
        }
    }
}
