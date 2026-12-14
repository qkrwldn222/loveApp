package com.loveapp.couple.user.infrastructure.mybatis;

import com.loveapp.couple.user.application.query.MeView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface UserQueryMapper {
    Optional<MeView> findMe(@Param("userId") long userId);
}
