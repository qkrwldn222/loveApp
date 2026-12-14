package com.loveapp.couple.connection.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.connection.application.query.InvitePreviewView;
import com.loveapp.couple.connection.infrastructure.mybatis.InviteQueryMapper;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
public class InviteQueryService {

    private final InviteQueryMapper inviteQueryMapper;
    private final InviteTokenGenerator tokenGenerator;

    public InviteQueryService(InviteQueryMapper inviteQueryMapper, InviteTokenGenerator tokenGenerator) {
        this.inviteQueryMapper = inviteQueryMapper;
        this.tokenGenerator = tokenGenerator;
    }

    public InvitePreviewView previewByToken(String token) {
        return validate(inviteQueryMapper
                .findPreviewByTokenHash(tokenGenerator.sha256(token))
                .orElseThrow(() -> new ApiException(ErrorCode.INVITE_NOT_FOUND, "invite not found")));
    }

    public InvitePreviewView previewByCode(String shortCode) {
        return validate(inviteQueryMapper
                .findPendingPreviewByCodeHash(tokenGenerator.sha256(shortCode))
                .orElseThrow(() -> new ApiException(ErrorCode.INVITE_NOT_FOUND, "invite not found")));
    }

    private InvitePreviewView validate(InvitePreviewView view) {
        if (!"PENDING".equals(view.getStatus())) {
            throw new ApiException(ErrorCode.INVITE_ALREADY_USED, "invite is no longer valid");
        }
        if (OffsetDateTime.now().isAfter(view.getExpiresAt())) {
            throw new ApiException(ErrorCode.INVITE_EXPIRED, "invite expired");
        }
        return view;
    }
}
