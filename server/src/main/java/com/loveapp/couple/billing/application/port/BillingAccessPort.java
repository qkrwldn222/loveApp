package com.loveapp.couple.billing.application.port;

/** 다른 모듈(entitlement/archive 등)이 billing에 접근하는 유일한 진입점. */
public interface BillingAccessPort {

    /** 커플에 유효(ACTIVE/GRACE, 기간 내) 구독 혜택이 연결되어 있는가. */
    boolean isCoupleActivePremium(long coupleId);

    /**
     * 관계 종료 시 공동 혜택 연결 해제 (스펙 21.2).
     * 결제자의 남은 유효기간은 개인 계정에 남는다 — 구독 자체는 건드리지 않는다.
     */
    void detachBeneficiariesByCouple(long coupleId);
}
