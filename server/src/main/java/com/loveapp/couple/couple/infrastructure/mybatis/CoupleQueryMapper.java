package com.loveapp.couple.couple.infrastructure.mybatis;

import com.loveapp.couple.couple.application.query.CurrentCoupleView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface CoupleQueryMapper {
    Optional<CurrentCoupleView> findCurrentCouple(@Param("userId") long userId);
}
