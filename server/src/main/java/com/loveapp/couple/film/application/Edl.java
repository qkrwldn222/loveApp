package com.loveapp.couple.film.application;

import java.util.List;

/**
 * Edit Decision List (스펙 32.1).
 * asset_id만 저장하고 signed URL은 영구 저장하지 않는다 — URL은 조회 시점에 발급한다.
 */
public record Edl(
        int version,
        String template,
        String canvas,             // "9:16"
        String transition,         // FADE
        long sceneDurationMs,
        long totalDurationMs,
        List<Scene> scenes) {

    /** caption은 기록에 있는 값(제목·날짜)만 사용한다. 사건을 지어내지 않는다 (스펙 29.1). */
    public record Scene(long assetId, long memoryId, String caption, String captionSub) {}
}
