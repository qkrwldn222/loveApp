package com.loveapp.couple.connection.application.port;

/** 다른 모듈(archive 등)이 차단을 등록할 때 쓰는 진입점 (스펙 5.3). */
public interface BlockAccessPort {

    /** 차단 등록 — 이후 상대의 초대·재연결 시도가 거절된다. 멱등. */
    void block(long blockerId, long blockedId);
}
