package com.loveapp.couple.user.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.user.application.query.MeView;
import com.loveapp.couple.user.infrastructure.mybatis.UserQueryMapper;
import org.springframework.stereotype.Service;

@Service
public class UserQueryService {

    private final UserQueryMapper userQueryMapper;

    public UserQueryService(UserQueryMapper userQueryMapper) {
        this.userQueryMapper = userQueryMapper;
    }

    public MeView getMe(long userId) {
        return userQueryMapper.findMe(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "user not found"));
    }
}
