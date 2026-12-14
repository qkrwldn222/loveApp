package com.loveapp.couple.date.application.port;

/** 다른 모듈(archive 등)이 date 모듈에 접근하는 유일한 진입점. */
public interface DateAccessPort {

    /**
     * 연결 종료 시 진행 중 세션을 자동 취소한다 (스펙 14.1).
     * 확정된 과거 계획(COMPLETED)은 보존된다.
     */
    void cancelActiveSession(long coupleId);
}
