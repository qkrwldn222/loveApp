package com.loveapp.couple.billing.presentation;

import com.loveapp.couple.billing.application.BillingCommandService;
import com.loveapp.couple.billing.domain.Subscription;
import com.loveapp.couple.billing.domain.SubscriptionRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class BillingController {

    private final BillingCommandService commandService;
    private final SubscriptionRepository subscriptionRepository;

    public BillingController(BillingCommandService commandService,
                             SubscriptionRepository subscriptionRepository) {
        this.commandService = commandService;
        this.subscriptionRepository = subscriptionRepository;
    }

    public record VerifyRequest(@NotBlank String platform, @NotBlank String purchaseToken) {}

    /** 실제 표시 가격은 Store SDK에서 조회한다 (스펙 24.2) — 여기는 정책 비교만. */
    @GetMapping("/plans")
    public List<Map<String, Object>> plans() {
        return List.of(
                Map.of("code", "FREE", "productId", "", "priceHint", "무료",
                        "storage", "1GB", "monthlyUpload", "500MB", "reroll", "무료 1회 + 광고 보상"),
                Map.of("code", "PREMIUM", "productId", "couple.premium.monthly", "priceHint", "월 5,900원 제안가",
                        "storage", "20GB", "monthlyUpload", "5GB", "reroll", "광고 없이 추가 3회"));
    }

    /** 본인 구독 상태 — 결제 정보는 결제자만 조회한다 (스펙 21.2). */
    @GetMapping("/me/subscription")
    public Map<String, Object> mySubscription(@AuthenticationPrincipal Long userId) {
        OffsetDateTime now = OffsetDateTime.now();
        return subscriptionRepository.findBySubscriberUserId(userId).stream()
                .filter(s -> s.benefitsActive(now))
                .findFirst()
                .<Map<String, Object>>map(s -> Map.of(
                        "status", s.getStatus(),
                        "platform", s.getPlatform(),
                        "validUntil", s.getValidUntil().toString(),
                        "autoRenew", s.getAutoRenew()))
                .orElse(Map.of("status", "NONE"));
    }

    @PostMapping("/billing/verify")
    public BillingCommandService.VerifyResult verify(@AuthenticationPrincipal Long userId,
                                                     @Valid @RequestBody VerifyRequest req) {
        return commandService.verify(new BillingCommandService.VerifyCommand(
                userId, req.platform(), req.purchaseToken()));
    }

    @PostMapping("/billing/restore")
    public BillingCommandService.VerifyResult restore(@AuthenticationPrincipal Long userId,
                                                      @Valid @RequestBody VerifyRequest req) {
        return commandService.restore(new BillingCommandService.VerifyCommand(
                userId, req.platform(), req.purchaseToken()));
    }

    /** 새 관계에 본인 유효 구독 혜택을 명시적으로 연결 (스펙 21.2). */
    @PostMapping("/billing/beneficiary")
    public BillingCommandService.VerifyResult attachBeneficiary(@AuthenticationPrincipal Long userId) {
        return commandService.attachBeneficiary(userId);
    }
}
