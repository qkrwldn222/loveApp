package com.loveapp.couple.connection.infrastructure.mybatis;

import com.loveapp.couple.connection.application.query.InvitePreviewView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface InviteQueryMapper {

    Optional<InvitePreviewView> findPreviewByTokenHash(@Param("tokenHash") String tokenHash);

    Optional<InvitePreviewView> findPendingPreviewByCodeHash(@Param("codeHash") String codeHash);
}
