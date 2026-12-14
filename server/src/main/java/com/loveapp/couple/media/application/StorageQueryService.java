package com.loveapp.couple.media.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.entitlement.application.port.EntitlementPort;
import com.loveapp.couple.media.domain.StorageQuotaRepository;
import com.loveapp.couple.media.domain.StorageQuota;
import com.loveapp.couple.media.domain.UsageLedgerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.ZoneOffset;

@Service
public class StorageQueryService {

    private final StorageQuotaRepository quotaRepository;
    private final UsageLedgerRepository ledgerRepository;
    private final CoupleAccessPort coupleAccessPort;
    private final EntitlementPort entitlementPort;

    public StorageQueryService(StorageQuotaRepository quotaRepository,
                               UsageLedgerRepository ledgerRepository,
                               CoupleAccessPort coupleAccessPort,
                               EntitlementPort entitlementPort) {
        this.quotaRepository = quotaRepository;
        this.ledgerRepository = ledgerRepository;
        this.coupleAccessPort = coupleAccessPort;
        this.entitlementPort = entitlementPort;
    }

    /** 다음 초기화 시각은 UTC 달력월 기준 (스펙 20.1). */
    public record StorageView(long usedBytes, long reservedBytes, long storageLimitBytes,
                              long monthlyUploadedBytes, long monthlyUploadLimitBytes,
                              String monthlyResetAtUtc) {}

    @Transactional(readOnly = true)
    public StorageView getStorage(long userId) {
        long coupleId = coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));

        var limits = entitlementPort.forCouple(coupleId);
        var quota = quotaRepository.findById(new StorageQuota.Pk("COUPLE", coupleId)).orElse(null);
        YearMonth now = YearMonth.now(ZoneOffset.UTC);
        long monthly = ledgerRepository.sumMonthlyUpload("COUPLE", coupleId, now.toString());

        return new StorageView(
                quota == null ? 0 : quota.getUsedBytes(),
                quota == null ? 0 : quota.getReservedBytes(),
                limits.storageLimitBytes(),
                monthly,
                limits.monthlyUploadLimitBytes(),
                now.plusMonths(1).atDay(1) + "T00:00:00Z");
    }
}
