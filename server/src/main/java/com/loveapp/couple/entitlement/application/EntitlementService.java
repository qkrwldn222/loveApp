package com.loveapp.couple.entitlement.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.loveapp.couple.billing.application.port.BillingAccessPort;
import com.loveapp.couple.entitlement.application.port.EntitlementPort;
import com.loveapp.couple.entitlement.domain.PlanPolicy;
import com.loveapp.couple.entitlement.domain.PlanPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * entitlement 판정 (스펙 20.2).
 * 검증된 구독 상태(billing) + 활성 membership 기준으로 계산한다.
 * 프리미엄 구독이 여러 개여도 한도를 합산하지 않는다.
 */
@Service
public class EntitlementService implements EntitlementPort {

    private final PlanPolicyRepository policyRepository;
    private final BillingAccessPort billingAccessPort;
    private final ObjectMapper objectMapper;

    public EntitlementService(PlanPolicyRepository policyRepository,
                              BillingAccessPort billingAccessPort,
                              ObjectMapper objectMapper) {
        this.policyRepository = policyRepository;
        this.billingAccessPort = billingAccessPort;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Entitlements forCouple(long coupleId) {
        String code = billingAccessPort.isCoupleActivePremium(coupleId) ? "PREMIUM" : "FREE";
        PlanPolicy policy = policyRepository.findTopByCodeOrderByVersionDesc(code)
                .orElseThrow(() -> new IllegalStateException("plan policy missing: " + code));
        try {
            JsonNode limits = objectMapper.readTree(policy.getLimitsJson());
            JsonNode features = objectMapper.readTree(policy.getFeaturesJson());
            return new Entitlements(
                    policy.getCode(),
                    policy.getVersion(),
                    limits.get("storageLimitBytes").asLong(),
                    limits.get("monthlyUploadLimitBytes").asLong(),
                    limits.get("photoMaxBytes").asLong(),
                    limits.get("rerollLimit").asInt(),
                    limits.get("batchPhotoLimit").asInt(),
                    features.get("adsDisabled").asBoolean());
        } catch (Exception e) {
            throw new IllegalStateException("plan policy parse failed", e);
        }
    }
}
