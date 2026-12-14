package com.loveapp.couple.adreward.presentation;

import com.loveapp.couple.adreward.application.RewardService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class AdController {

    private final RewardService rewardService;

    public AdController(RewardService rewardService) {
        this.rewardService = rewardService;
    }

    public record CreateRewardIntentRequest(@Min(1) long sessionId, @Min(1) int candidateVersion) {}

    @GetMapping("/api/v1/ads/policy")
    public RewardService.AdPolicyView policy(@AuthenticationPrincipal Long userId) {
        return rewardService.policy(userId);
    }

    @PostMapping("/api/v1/ads/reward-intents")
    @ResponseStatus(HttpStatus.CREATED)
    public RewardService.CreateIntentResult createIntent(@AuthenticationPrincipal Long userId,
                                                         @Valid @RequestBody CreateRewardIntentRequest req) {
        return rewardService.createIntent(userId, req.sessionId(), req.candidateVersion());
    }

    /** AdMob SSV 콜백 (스펙 24.2): 서명 검증 전용 — 앱 토큰 불필요. */
    @GetMapping("/webhooks/admob/ssv")
    public Map<String, String> ssv(@RequestParam("intent_id") long intentId,
                                   @RequestParam("transaction_id") String transactionId,
                                   @RequestParam("signature") String signature) {
        return rewardService.handleSsv(intentId, transactionId, signature);
    }
}
