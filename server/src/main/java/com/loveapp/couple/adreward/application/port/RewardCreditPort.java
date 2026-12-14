package com.loveapp.couple.adreward.application.port;

/** date 모듈이 재생성 시 보상 크레딧을 소비하는 진입점 (스펙 23.3-6). */
public interface RewardCreditPort {

    /** 세션의 GRANTED 크레딧 1개를 소비한다. 없으면 false. */
    boolean consumeCredit(long sessionId);
}
