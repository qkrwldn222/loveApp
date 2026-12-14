package com.loveapp.couple.notification.application;

import com.loveapp.couple.notification.domain.PushToken;
import com.loveapp.couple.notification.domain.PushTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PushTokenCommandService {

    private final PushTokenRepository pushTokenRepository;

    public PushTokenCommandService(PushTokenRepository pushTokenRepository) {
        this.pushTokenRepository = pushTokenRepository;
    }

    public record RegisterTokenCommand(long requesterId, String token, String platform) {}

    /** 같은 토큰이 이미 있으면 소유자를 갱신한다 (기기 재로그인). */
    @Transactional
    public void register(RegisterTokenCommand cmd) {
        pushTokenRepository.findByToken(cmd.token())
                .ifPresentOrElse(
                        t -> t.reassign(cmd.requesterId(), cmd.platform()),
                        () -> pushTokenRepository.save(
                                new PushToken(cmd.requesterId(), cmd.token(), cmd.platform())));
    }
}
