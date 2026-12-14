/**
 * 디자인 토큰 (스펙 34~35장).
 * 세 테마는 레이아웃·기능이 같고 색상만 다르다. 화면 안에서 HEX를 직접 쓰지 않는다 (스펙 37장).
 * 값은 구현용 초안 — 시안·실기기 검증 후 확정한다 (스펙 34.1).
 */

export type ThemeId = 'warm' | 'sage' | 'midnight';

export interface ThemeTokens {
  id: ThemeId;
  displayName: string;
  isDark: boolean;
  background: string;
  surface: string;
  surfaceMuted: string;
  textPrimary: string;
  textSecondary: string;
  primary: string;
  onPrimary: string;
  accentSoft: string;
  border: string;
  focusRing: string;
  danger: string;
  success: string;
}

export const THEMES: Record<ThemeId, ThemeTokens> = {
  warm: {
    id: 'warm',
    displayName: '따뜻한 기록',
    isDark: false,
    background: '#FFF8F2',
    surface: '#FFFFFF',
    surfaceMuted: '#F8ECE4',
    textPrimary: '#302723',
    textSecondary: '#716158',
    primary: '#A94235',
    onPrimary: '#FFFFFF',
    accentSoft: '#F9DDD4',
    border: '#E8D9CF',
    focusRing: '#873529',
    danger: '#B3261E',
    success: '#286340',
  },
  sage: {
    id: 'sage',
    displayName: '초록빛 산책',
    isDark: false,
    background: '#F4F7F2',
    surface: '#FFFFFF',
    surfaceMuted: '#E7EEE4',
    textPrimary: '#243328',
    textSecondary: '#5C6B60',
    primary: '#386448',
    onPrimary: '#FFFFFF',
    accentSoft: '#DCEADD',
    border: '#D4DFD2',
    focusRing: '#274F36',
    danger: '#B3261E',
    success: '#286340',
  },
  midnight: {
    id: 'midnight',
    displayName: '우리의 밤',
    isDark: true,
    background: '#121826',
    surface: '#1D2638',
    surfaceMuted: '#28344A',
    textPrimary: '#F5F3EF',
    textSecondary: '#B5BED0',
    primary: '#D0BFFF',
    onPrimary: '#181226',
    accentSoft: '#38304F',
    border: '#46516A',
    focusRing: '#E0D4FF',
    danger: '#FFB4AB',
    success: '#A2D7B4',
  },
};

export const DEFAULT_THEME: ThemeId = 'warm';

export function resolveTheme(id: string | null | undefined): ThemeTokens {
  // 부재/잘못된 ID는 warm으로 fallback (스펙 37장)
  return THEMES[(id as ThemeId) ?? 'warm'] ?? THEMES.warm;
}

/**
 * Film player/editor 전용 고정 미디어 토큰 (스펙 35.4).
 * 모든 테마에서 동일한 어두운 스타일 — 문서화된 HEX 예외.
 */
export const MEDIA_DARK = {
  background: '#14100F',
  text: '#FFFFFF',
  textMuted: '#D8CFCB',
} as const;

/** 간격 단위: 4, 8, 12, 16, 24, 32. 기본 좌우 여백 20, 카드 내부 16 (스펙 35.1). */
export const spacing = {
  xs: 4,
  sm: 8,
  smd: 12,
  md: 16,
  screenH: 20,
  lg: 24,
  xl: 32,
} as const;

/** 카드 20, 입력/버튼 12, 태그 pill (스펙 35.1). */
export const radius = {
  card: 20,
  control: 12,
  pill: 999,
  // 사진 썸네일 등 스펙 미규정 보조 요소용 별칭
  sm: 8,
  md: 12,
  lg: 16,
} as const;

/** 제목 28/36, 섹션 20/28, 본문 16/24, 보조 14/20 (스펙 35.1). */
export const typography = {
  title: { fontSize: 28, lineHeight: 36, fontWeight: '700' as const },
  section: { fontSize: 20, lineHeight: 28, fontWeight: '700' as const },
  body: { fontSize: 16, lineHeight: 24, fontWeight: '400' as const },
  caption: { fontSize: 14, lineHeight: 20, fontWeight: '400' as const },
} as const;

/** 버튼 최소 높이 48, 독립 아이콘 조작 영역 48×48 (스펙 35.1). */
export const touchTarget = 48;
