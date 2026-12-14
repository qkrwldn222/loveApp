import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';
import { api } from '../api/client';
import { DEFAULT_THEME, resolveTheme, ThemeId, THEMES, ThemeTokens } from './tokens';

const CACHE_KEY = 'themeId';

/** 테마 로컬 캐시 platform adapter — 최초 실행 깜빡임을 줄인다 (스펙 37장). */
const themeCache = {
  get(): string | null {
    if (Platform.OS === 'web') {
      return typeof localStorage !== 'undefined' ? localStorage.getItem(CACHE_KEY) : null;
    }
    // native: SecureStore 동기 API가 없어 초기값은 warm, 이후 hydrate에서 갱신
    return null;
  },
  async getAsync(): Promise<string | null> {
    if (Platform.OS === 'web') return this.get();
    return SecureStore.getItemAsync(CACHE_KEY);
  },
  async set(id: ThemeId): Promise<void> {
    if (Platform.OS === 'web') {
      localStorage.setItem(CACHE_KEY, id);
      return;
    }
    await SecureStore.setItemAsync(CACHE_KEY, id);
  },
};

interface PreferenceView {
  themeId: string;
  revision: number;
}

interface ThemeContextValue {
  t: ThemeTokens;
  themeId: ThemeId;
  /** 적용: 즉시 반영 + 로컬 저장 + (로그인 시) 서버 동기화 (스펙 36장 4~5단계). */
  applyTheme: (id: ThemeId) => Promise<void>;
  /** 로그인 후 서버 설정을 로컬로 동기화. */
  syncFromServer: () => Promise<void>;
}

const ThemeContext = createContext<ThemeContextValue | null>(null);

export function ThemeProvider({ children }: { children: React.ReactNode }) {
  const [themeId, setThemeId] = useState<ThemeId>(
    () => resolveTheme(themeCache.get()).id ?? DEFAULT_THEME,
  );
  const [revision, setRevision] = useState<number | null>(null);

  // native 초기 hydrate (web은 동기 로드 완료)
  useEffect(() => {
    themeCache.getAsync().then((cached) => {
      if (cached) setThemeId(resolveTheme(cached).id);
    });
  }, []);

  const syncFromServer = useCallback(async () => {
    try {
      const pref = await api.get<PreferenceView>('/api/v1/me/preferences');
      const resolved = resolveTheme(pref.themeId).id;
      setThemeId(resolved);
      setRevision(pref.revision);
      await themeCache.set(resolved);
    } catch {
      // 오프라인/미로그인 — 기기 설정 유지 (스펙 36장)
    }
  }, []);

  const applyTheme = useCallback(
    async (id: ThemeId) => {
      setThemeId(id);            // 앱 전체 즉시 반영, 재시작 불필요
      await themeCache.set(id);  // 로컬 저장
      try {
        const pref = await api.patch<PreferenceView>('/api/v1/me/preferences', {
          themeId: id,
          expectedRevision: revision,
        });
        setRevision(pref.revision);
      } catch {
        // 오프라인이면 '이 기기에 적용됨' 상태 — 다음 sync에서 재시도 (스펙 36장 5단계)
        setRevision(null);
      }
    },
    [revision],
  );

  const value = useMemo(
    () => ({ t: THEMES[themeId], themeId, applyTheme, syncFromServer }),
    [themeId, applyTheme, syncFromServer],
  );

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

export function useTheme(): ThemeContextValue {
  const ctx = useContext(ThemeContext);
  if (!ctx) throw new Error('useTheme must be used within ThemeProvider');
  return ctx;
}
