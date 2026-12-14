package com.loveapp.couple.notification.application;

import java.util.List;

/** 실제 발송 채널 추상화. 로컬은 로그, 운영/실기기는 Expo Push API. */
public interface PushSender {

    record PushMessage(String token, String title, String body, String payloadJson) {}

    /** 발송 실패한 token 목록을 반환한다 (없으면 빈 목록). */
    List<String> send(List<PushMessage> messages);
}
