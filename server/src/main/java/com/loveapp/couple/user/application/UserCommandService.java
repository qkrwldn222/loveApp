package com.loveapp.couple.user.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.user.application.command.CreateDevUserCommand;
import com.loveapp.couple.user.application.command.CreateDevUserResult;
import com.loveapp.couple.user.domain.User;
import com.loveapp.couple.user.domain.UserProfile;
import com.loveapp.couple.user.domain.UserProfileRepository;
import com.loveapp.couple.user.domain.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserCommandService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final CoupleAccessPort coupleAccessPort;

    public UserCommandService(UserRepository userRepository,
                              UserProfileRepository userProfileRepository,
                              CoupleAccessPort coupleAccessPort) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.coupleAccessPort = coupleAccessPort;
    }

    /** 계정 삭제 (스펙 13장). 활성 관계가 있으면 먼저 연결 종료를 요구한다. */
    @Transactional
    public void deleteAccount(long userId) {
        if (coupleAccessPort.hasActiveCouple(userId)) {
            throw new ApiException(ErrorCode.CONFLICT, "먼저 커플 연결을 종료해주세요");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "user not found"));
        user.markDeleted();
    }

    /** 프로필 수정 (스펙 10.1 PATCH /me/profile). 생일은 커플 간 공유되는 공개 정보다. */
    @Transactional
    public void updateProfile(long userId, String displayName, java.time.LocalDate birthday, Long avatarAssetId) {
        UserProfile profile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "profile not found"));
        profile.update(displayName, birthday, avatarAssetId);
    }

    /** dev 전용: 소셜 로그인 우회 테스트 계정. 운영 빌드에서 호출 경로(DevController)가 존재하지 않는다. */
    @Transactional
    public CreateDevUserResult createDevUser(CreateDevUserCommand cmd) {
        User user = userRepository.save(User.socialUser("DEV", UUID.randomUUID().toString(), null));
        userProfileRepository.save(new UserProfile(user.getId(), cmd.displayName()));
        return new CreateDevUserResult(user.getId(), cmd.displayName());
    }
}
