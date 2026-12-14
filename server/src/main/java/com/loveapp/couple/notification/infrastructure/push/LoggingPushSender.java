package com.loveapp.couple.notification.infrastructure.push;

import com.loveapp.couple.notification.application.PushSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/** 로컬 기본 채널: 발송 대신 로그. (app.push.mode 미설정 시 사용) */
@Component
@ConditionalOnProperty(name = "app.push.mode", havingValue = "log", matchIfMissing = true)
public class LoggingPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingPushSender.class);

    @Override
    public List<String> send(List<PushMessage> messages) {
        messages.forEach(m -> log.info("[PUSH:log] to={} title={} body={}",
                m.token(), m.title(), m.body()));
        return List.of();
    }
}
