package com.loveapp.couple.user.application;

import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.user.domain.UserPreference;
import com.loveapp.couple.user.domain.UserPreferenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * 테마 개인 설정 (스펙 36~37장).
 * revision 충돌 시 자동 덮어쓰기하지 않고 클라이언트가 해결하게 한다.
 */
@Service
public class UserPreferenceService {

    public static final Set<String> THEMES = Set.of("warm", "sage", "midnight");

    private final UserPreferenceRepository repository;

    public UserPreferenceService(UserPreferenceRepository repository) {
        this.repository = repository;
    }

    public record PreferenceView(String themeId, long revision, String updatedAt) {}

    public record UpdateThemeCommand(long userId, String themeId, Long expectedRevision) {}

    @Transactional
    public PreferenceView get(long userId) {
        // 서버 설정이 없으면 기본값(warm)을 생성해 반환 — 신규 계정 초기화 (스펙 36장)
        UserPreference pref = repository.findById(userId)
                .orElseGet(() -> repository.save(new UserPreference(userId, "warm")));
        return toView(pref);
    }

    @Transactional
    public PreferenceView update(UpdateThemeCommand cmd) {
        if (!THEMES.contains(cmd.themeId())) {
            throw new ApiException(ErrorCode.INVALID_THEME, "지원하지 않는 테마예요");
        }
        UserPreference pref = repository.findById(cmd.userId())
                .orElseGet(() -> repository.save(new UserPreference(cmd.userId(), "warm")));
        if (cmd.expectedRevision() != null && !cmd.expectedRevision().equals(pref.getRevision())) {
            throw new ApiException(ErrorCode.PREFERENCE_REVISION_CONFLICT,
                    "다른 기기에서 설정이 변경됐어요");
        }
        pref.changeTheme(cmd.themeId());
        return toView(pref);
    }

    private PreferenceView toView(UserPreference pref) {
        return new PreferenceView(pref.getThemeId(), pref.getRevision(), pref.getUpdatedAt().toString());
    }
}
