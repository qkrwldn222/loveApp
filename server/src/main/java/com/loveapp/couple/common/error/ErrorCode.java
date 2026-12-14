package com.loveapp.couple.common.error;

import org.springframework.http.HttpStatus;

/**
 * 표준 오류 코드. 오류 메시지에는 본인에게 공개 가능한 정보만 담는다.
 * 상대방 관련 정보(상대 상태, 상대 용량 등)는 코드/메시지 어디에도 넣지 않는다.
 */
public enum ErrorCode {
    // common
    INVALID_REQUEST(HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    CONFLICT(HttpStatus.CONFLICT),

    // connection
    INVITE_NOT_FOUND(HttpStatus.NOT_FOUND),
    INVITE_EXPIRED(HttpStatus.GONE),
    INVITE_ALREADY_USED(HttpStatus.CONFLICT),
    SELF_INVITE_FORBIDDEN(HttpStatus.BAD_REQUEST),
    ALREADY_COUPLED(HttpStatus.CONFLICT),
    // 상대가 이미 다른 관계인 경우에도 상대를 특정하는 정보는 담지 않는다
    ACCEPT_NOT_POSSIBLE(HttpStatus.CONFLICT),
    BLOCKED(HttpStatus.FORBIDDEN),
    NO_ACTIVE_COUPLE(HttpStatus.NOT_FOUND),

    // media / quota (스펙 24.2 표준 오류)
    STORAGE_QUOTA_EXCEEDED(HttpStatus.CONFLICT),
    MONTHLY_UPLOAD_LIMIT(HttpStatus.CONFLICT),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE),
    UNSUPPORTED_MEDIA(HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    UPLOAD_NOT_FOUND(HttpStatus.NOT_FOUND),
    UPLOAD_INVALID(HttpStatus.CONFLICT),

    // billing / ads (스펙 24.2 표준 오류)
    PURCHASE_PENDING(HttpStatus.CONFLICT),
    PURCHASE_ACCOUNT_MISMATCH(HttpStatus.CONFLICT),
    ENTITLEMENT_CHANGED(HttpStatus.CONFLICT),
    REWARD_PENDING(HttpStatus.CONFLICT),
    AD_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE),

    // preferences (스펙 37장)
    INVALID_THEME(HttpStatus.BAD_REQUEST),
    PREFERENCE_REVISION_CONFLICT(HttpStatus.CONFLICT);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
