package com.loveapp.couple.film.application;

import com.loveapp.couple.memory.application.port.MemoryAccessPort.FilmSourceAsset;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 자동 장면 구성 (스펙 29.1).
 * - 기본 정렬은 날짜순 (입력이 이미 정렬됨)
 * - 같은 Memory가 화면을 독점하지 않도록 memory당 장수를 제한한다
 * - 장면 3초, 최대 30장 (Free 로컬 출력 한도와 정합 — 스펙 31)
 * - 얼굴 인식·감정 점수·연애의 질 평가는 하지 않는다
 */
@Component
public class FilmPlanner {

    public static final int MIN_PHOTOS = 3;
    static final int MAX_SCENES = 30;
    static final int MAX_PER_MEMORY = 3;
    static final long SCENE_DURATION_MS = 3000;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    /** 사진이 MIN_PHOTOS 미만이면 null — 호출자가 안내한다 (스펙 28.1). */
    public Edl plan(List<FilmSourceAsset> sources) {
        List<FilmSourceAsset> selected = selectWithDiversity(sources);
        if (selected.size() < MIN_PHOTOS) return null;

        List<Edl.Scene> scenes = selected.stream()
                .map(s -> new Edl.Scene(s.assetId(), s.memoryId(),
                        s.memoryTitle(), s.occurredOn().format(DATE)))
                .toList();

        return new Edl(1, "basic-v1", "9:16", "FADE",
                SCENE_DURATION_MS, SCENE_DURATION_MS * scenes.size(), scenes);
    }

    /** 1차: memory당 MAX_PER_MEMORY 제한으로 다양성 확보. 상한 미달이면 그대로 자른다. */
    private List<FilmSourceAsset> selectWithDiversity(List<FilmSourceAsset> sources) {
        Map<Long, Integer> perMemory = new HashMap<>();
        List<FilmSourceAsset> result = new ArrayList<>();
        for (FilmSourceAsset s : sources) {
            if (result.size() >= MAX_SCENES) break;
            int used = perMemory.getOrDefault(s.memoryId(), 0);
            if (used >= MAX_PER_MEMORY) continue;
            perMemory.put(s.memoryId(), used + 1);
            result.add(s);
        }
        return result;
    }
}
