package com.loveapp.couple.media.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.entitlement.application.port.EntitlementPort;
import com.loveapp.couple.media.application.command.*;
import com.loveapp.couple.media.application.port.MediaAccessPort;
import com.loveapp.couple.media.domain.*;
import com.loveapp.couple.media.infrastructure.storage.ObjectStorageAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MediaCommandService implements MediaAccessPort {

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(MediaCommandService.class);
    private static final String SCOPE_COUPLE = "COUPLE";

    private final UploadIntentRepository intentRepository;
    private final MediaAssetRepository assetRepository;
    private final StorageQuotaRepository quotaRepository;
    private final UsageLedgerRepository ledgerRepository;
    private final CoupleAccessPort coupleAccessPort;
    private final EntitlementPort entitlementPort;   // 한도는 요금제 정책에서 매 요청 재검증 (스펙 20.2)
    private final ObjectStorageAdapter storage;
    private final ImageSignatureValidator signatureValidator;

    private final long intentTtlMinutes;

    public MediaCommandService(UploadIntentRepository intentRepository,
                               MediaAssetRepository assetRepository,
                               StorageQuotaRepository quotaRepository,
                               UsageLedgerRepository ledgerRepository,
                               CoupleAccessPort coupleAccessPort,
                               EntitlementPort entitlementPort,
                               ObjectStorageAdapter storage,
                               ImageSignatureValidator signatureValidator,
                               @Value("${app.quota.intent-ttl-minutes}") long intentTtlMinutes) {
        this.intentRepository = intentRepository;
        this.assetRepository = assetRepository;
        this.quotaRepository = quotaRepository;
        this.ledgerRepository = ledgerRepository;
        this.coupleAccessPort = coupleAccessPort;
        this.entitlementPort = entitlementPort;
        this.storage = storage;
        this.signatureValidator = signatureValidator;
        this.intentTtlMinutes = intentTtlMinutes;
    }

    /**
     * 업로드 예약 (스펙 22.2).
     * quota 행을 잠근 뒤 `used + reserved + requested <= limit`을 검사하고 원자적으로 예약한다.
     * 커플 양쪽의 동시 업로드도 같은 행 잠금으로 직렬화된다.
     */
    @Transactional
    public CreateUploadIntentResult createIntent(CreateUploadIntentCommand cmd) {
        long coupleId = requireActiveCoupleId(cmd.uploaderId());
        var limits = entitlementPort.forCouple(coupleId);

        if (!signatureValidator.isAllowedContentType(cmd.contentType())) {
            throw new ApiException(ErrorCode.UNSUPPORTED_MEDIA, "unsupported content type");
        }
        if (cmd.expectedBytes() <= 0 || cmd.expectedBytes() > limits.photoMaxBytes()) {
            throw new ApiException(ErrorCode.FILE_TOO_LARGE, "photo limit is " + limits.photoMaxBytes() + " bytes");
        }

        StorageQuota quota = lockOrCreateQuota(coupleId);

        long monthlyUsed = ledgerRepository.sumMonthlyUpload(SCOPE_COUPLE, coupleId, currentMonthUtc());
        if (monthlyUsed + cmd.expectedBytes() > limits.monthlyUploadLimitBytes()) {
            throw new ApiException(ErrorCode.MONTHLY_UPLOAD_LIMIT, "monthly upload limit exceeded");
        }
        if (quota.getUsedBytes() + quota.getReservedBytes() + cmd.expectedBytes() > limits.storageLimitBytes()) {
            throw new ApiException(ErrorCode.STORAGE_QUOTA_EXCEEDED, "storage limit exceeded");
        }

        quota.reserve(cmd.expectedBytes());

        String storageKey = "couples/%d/%s".formatted(coupleId, UUID.randomUUID());
        UploadIntent intent = intentRepository.save(new UploadIntent(
                cmd.uploaderId(), coupleId, storageKey, cmd.contentType(),
                cmd.expectedBytes(), OffsetDateTime.now().plusMinutes(intentTtlMinutes)));

        String uploadUrl = storage.presignPut(storageKey, cmd.contentType());
        return new CreateUploadIntentResult(intent.getId(), uploadUrl, intent.getExpiresAt());
    }

    /**
     * 업로드 확정: 실제 객체 검증(존재·크기·magic bytes) 후
     * 예약 해제 + 사용량 증가 + 멱등 원장 기록을 한 트랜잭션으로 처리한다 (스펙 22.2).
     */
    @Transactional
    public CompleteUploadResult complete(CompleteUploadCommand cmd) {
        UploadIntent intent = intentRepository.lockById(cmd.intentId())
                .orElseThrow(() -> new ApiException(ErrorCode.UPLOAD_NOT_FOUND, "upload intent not found"));
        if (!intent.getUploaderId().equals(cmd.uploaderId())) {
            throw new ApiException(ErrorCode.UPLOAD_NOT_FOUND, "upload intent not found");
        }

        // 멱등: 이미 확정된 intent의 재호출은 기존 asset을 반환한다 (재시도 대비)
        if ("COMPLETED".equals(intent.getStatus())) {
            return assetRepository.findByStorageKey(intent.getStorageKey())
                    .map(a -> new CompleteUploadResult(a.getId(), a.getSizeBytes()))
                    .orElseThrow(() -> new ApiException(ErrorCode.UPLOAD_INVALID, "asset missing"));
        }
        if (!intent.isReserved()) {
            throw new ApiException(ErrorCode.UPLOAD_INVALID, "upload intent is not active");
        }
        // 관계 종료가 전송 중 발생한 경우 finalize에서 재검증 (스펙 22.2)
        coupleAccessPort.validateActiveMember(intent.getCoupleId(), cmd.uploaderId());

        StorageQuota quota = lockOrCreateQuota(intent.getCoupleId());

        if (intent.isExpired(OffsetDateTime.now())) {
            intent.expire();
            quota.release(intent.getReservedBytes());
            throw new ApiException(ErrorCode.UPLOAD_INVALID, "upload intent expired");
        }

        var stat = storage.stat(intent.getStorageKey())
                .orElseThrow(() -> new ApiException(ErrorCode.UPLOAD_INVALID, "file not uploaded yet"));
        // 구독 만료가 전송 중 발생한 경우 finalize에서 재검증 (스펙 22.2)
        long photoMaxBytes = entitlementPort.forCouple(intent.getCoupleId()).photoMaxBytes();
        if (stat.sizeBytes() > intent.getReservedBytes() || stat.sizeBytes() > photoMaxBytes) {
            failAndCleanup(intent, quota);
            throw new ApiException(ErrorCode.FILE_TOO_LARGE, "uploaded file exceeds limit");
        }
        byte[] head = storage.readHead(intent.getStorageKey(), ImageSignatureValidator.HEAD_LENGTH);
        if (!signatureValidator.hasValidImageSignature(head)) {
            failAndCleanup(intent, quota);
            throw new ApiException(ErrorCode.UNSUPPORTED_MEDIA, "file is not a supported image");
        }

        MediaAsset asset = assetRepository.save(new MediaAsset(
                intent.getUploaderId(), intent.getCoupleId(),
                intent.getStorageKey(), intent.getContentType(), stat.sizeBytes()));

        quota.confirm(intent.getReservedBytes(), stat.sizeBytes());
        intent.complete();

        // 멱등 원장: operation_id unique — 재시도 중복 차감 방지 (스펙 22.1)
        String operationId = "upload-intent-" + intent.getId();
        if (!ledgerRepository.existsByOperationId(operationId)) {
            try {
                ledgerRepository.save(new UsageLedgerEntry(SCOPE_COUPLE, intent.getCoupleId(),
                        currentMonthUtc(), operationId, stat.sizeBytes(), "UPLOAD"));
            } catch (DataIntegrityViolationException ignored) {
                // 동시 재시도 — unique가 멱등을 보장
            }
        }

        return new CompleteUploadResult(asset.getId(), stat.sizeBytes());
    }

    /** 검증 실패: 초과/위조 파일은 폐기하고 예약을 복구한다. */
    private void failAndCleanup(UploadIntent intent, StorageQuota quota) {
        intent.cancel();
        quota.release(intent.getReservedBytes());
        storage.delete(intent.getStorageKey());
    }

    // ── MediaAccessPort ──────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<AssetRef> validateReadyAssets(long coupleId, List<Long> assetIds) {
        if (assetIds.isEmpty()) return List.of();
        Map<Long, MediaAsset> found = assetRepository
                .findByIdInAndCoupleIdAndStatus(assetIds, coupleId, "READY").stream()
                .collect(Collectors.toMap(MediaAsset::getId, Function.identity()));
        if (found.size() != assetIds.stream().distinct().count()) {
            // 어떤 asset이 문제인지 특정하지 않는다 — 타 커플 asset 탐색 방지
            throw new ApiException(ErrorCode.INVALID_REQUEST, "some assets are not available");
        }
        return assetIds.stream().distinct()
                .map(id -> new AssetRef(id, found.get(id).getStorageKey()))
                .toList();
    }

    @Override
    public String presignGet(String storageKey) {
        return storage.presignGet(storageKey);
    }

    /**
     * 고아 asset 영구 삭제 + quota 회복 (스펙 22.3).
     * TODO(추후): 휴지통 7일 보관 도입 시 이 즉시 삭제를 지연 삭제로 전환한다.
     */
    @Override
    @Transactional
    public void deleteAssets(long coupleId, List<Long> assetIds) {
        if (assetIds.isEmpty()) return;
        List<MediaAsset> assets = assetRepository
                .findByIdInAndCoupleIdAndStatus(assetIds, coupleId, "READY");
        if (assets.isEmpty()) return;   // 멱등 — 이미 삭제됨

        StorageQuota quota = lockOrCreateQuota(coupleId);
        for (MediaAsset asset : assets) {
            String operationId = "asset-delete-" + asset.getId();
            if (ledgerRepository.existsByOperationId(operationId)) continue;

            asset.markDeleted();
            quota.confirm(0, -asset.getSizeBytes());   // used 감소, 예약 변화 없음
            ledgerRepository.save(new UsageLedgerEntry(SCOPE_COUPLE, coupleId,
                    currentMonthUtc(), operationId, -asset.getSizeBytes(), "DELETE"));
            try {
                storage.delete(asset.getStorageKey());
            } catch (Exception e) {
                // 물리 삭제는 best-effort — 원장이 진실이며 잔존 객체는 청소 배치가 처리한다 (스펙 22.2)
                log.warn("storage delete failed for {}: {}", asset.getStorageKey(), e.getMessage());
            }
        }
    }

    // ── helpers ──────────────────────────────────────────

    private long requireActiveCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }

    private StorageQuota lockOrCreateQuota(long coupleId) {
        // upsert 후 잠금 — 동시 생성 경합에서도 예외 없이 한 행으로 수렴한다
        quotaRepository.insertIfAbsent(SCOPE_COUPLE, coupleId);
        return quotaRepository.lockByScope(SCOPE_COUPLE, coupleId)
                .orElseThrow(() -> new IllegalStateException("quota row must exist"));
    }

    private String currentMonthUtc() {
        return YearMonth.now(ZoneOffset.UTC).toString();
    }
}
