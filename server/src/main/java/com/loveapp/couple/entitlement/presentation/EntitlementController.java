package com.loveapp.couple.entitlement.presentation;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.entitlement.application.port.EntitlementPort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/couples/current/entitlements")
public class EntitlementController {

    private final EntitlementPort entitlementPort;
    private final CoupleAccessPort coupleAccessPort;

    public EntitlementController(EntitlementPort entitlementPort, CoupleAccessPort coupleAccessPort) {
        this.entitlementPort = entitlementPort;
        this.coupleAccessPort = coupleAccessPort;
    }

    /** 공동 혜택·정책 버전만 — 결제자 영수증/가격 정보는 제외한다 (스펙 24.2). */
    @GetMapping
    public EntitlementPort.Entitlements entitlements(@AuthenticationPrincipal Long userId) {
        long coupleId = coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
        return entitlementPort.forCouple(coupleId);
    }
}
