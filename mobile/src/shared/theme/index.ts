/**
 * 테마 진입점 (스펙 34~37장).
 * 색상은 useTheme()의 토큰으로만 접근한다 — 정적 colors export는 제거됐다.
 */
export { THEMES, DEFAULT_THEME, MEDIA_DARK, resolveTheme, spacing, radius, typography, touchTarget } from './tokens';
export type { ThemeId, ThemeTokens } from './tokens';
export { ThemeProvider, useTheme } from './ThemeContext';
