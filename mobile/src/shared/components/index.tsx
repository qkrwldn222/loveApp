import React from 'react';
import {
  ActivityIndicator,
  Pressable,
  Text,
  TextInput,
  TextInputProps,
  View,
  ViewProps,
} from 'react-native';
import { radius, spacing, touchTarget, typography, useTheme } from '../theme';

/**
 * 공통 컴포넌트 (스펙 35장). 색은 전부 테마 토큰에서 온다 — HEX 직접 사용 금지 (스펙 37장).
 * 크기: 좌우 여백 20, 카드 radius 20·내부 16, 버튼 최소 높이 48 (스펙 35.1).
 */

export function Screen({ children, style, ...rest }: ViewProps) {
  const { t } = useTheme();
  return (
    <View
      style={[
        {
          flex: 1,
          backgroundColor: t.background,
          paddingHorizontal: spacing.screenH,
          paddingVertical: spacing.lg,
          justifyContent: 'center',
          maxWidth: 480,
          width: '100%',
          alignSelf: 'center',
        },
        style,
      ]}
      {...rest}
    >
      {children}
    </View>
  );
}

export function Card({ children, style, ...rest }: ViewProps) {
  const { t } = useTheme();
  return (
    <View
      style={[
        {
          backgroundColor: t.surface,
          borderRadius: radius.card,
          borderWidth: 1,
          borderColor: t.border,
          padding: spacing.md,
          gap: spacing.smd,
        },
        style,
      ]}
      {...rest}
    >
      {children}
    </View>
  );
}

export function Title({ children }: { children: React.ReactNode }) {
  const { t } = useTheme();
  return <Text style={[typography.title, { color: t.textPrimary }]}>{children}</Text>;
}

export function SectionTitle({ children }: { children: React.ReactNode }) {
  const { t } = useTheme();
  return <Text style={[typography.section, { color: t.textPrimary }]}>{children}</Text>;
}

export function Body({ children }: { children: React.ReactNode }) {
  const { t } = useTheme();
  return <Text style={[typography.body, { color: t.textPrimary }]}>{children}</Text>;
}

export function Muted({ children }: { children: React.ReactNode }) {
  const { t } = useTheme();
  return <Text style={[typography.caption, { color: t.textSecondary }]}>{children}</Text>;
}

export function Button({
  label,
  onPress,
  loading,
  variant = 'primary',
  disabled,
  testID,
}: {
  label: string;
  onPress: () => void;
  loading?: boolean;
  variant?: 'primary' | 'ghost';
  disabled?: boolean;
  testID?: string;
}) {
  const { t } = useTheme();
  const isDisabled = disabled || loading;
  const primary = variant === 'primary';
  return (
    <Pressable
      testID={testID}
      accessibilityRole="button"
      accessibilityLabel={label}
      onPress={onPress}
      disabled={isDisabled}
      style={({ pressed }) => [
        {
          minHeight: touchTarget,
          borderRadius: radius.control,
          justifyContent: 'center',
          alignItems: 'center',
          paddingHorizontal: spacing.md,
          backgroundColor: primary ? t.primary : 'transparent',
          borderWidth: primary ? 0 : 1,
          borderColor: t.primary,
        },
        pressed && { opacity: 0.85 },
        isDisabled && { opacity: 0.5 },
      ]}
    >
      {loading ? (
        <ActivityIndicator color={primary ? t.onPrimary : t.primary} />
      ) : (
        <Text
          style={[
            typography.body,
            { fontWeight: '600', color: primary ? t.onPrimary : t.primary },
          ]}
        >
          {label}
        </Text>
      )}
    </Pressable>
  );
}

export function Input(props: TextInputProps) {
  const { t } = useTheme();
  return (
    <TextInput
      placeholderTextColor={t.textSecondary}
      {...props}
      style={[
        {
          borderWidth: 1,
          borderColor: t.border,
          borderRadius: radius.control,
          backgroundColor: t.surface,
          padding: spacing.smd,
          minHeight: touchTarget,
          ...typography.body,
          color: t.textPrimary,
        },
        props.style,
      ]}
    />
  );
}

/** 오류는 색상뿐 아니라 아이콘·설명으로도 전달한다 (스펙 34.1). */
export function ErrorText({ message }: { message: string | null }) {
  const { t } = useTheme();
  if (!message) return null;
  return (
    <Text style={[typography.caption, { color: t.danger }]}>⚠ {message}</Text>
  );
}

/** 선택 칩 — 선택 상태는 색 + 체크로 구분한다 (스펙 35.1). */
export function Chip({
  label,
  selected,
  onPress,
  testID,
}: {
  label: string;
  selected?: boolean;
  onPress: () => void;
  testID?: string;
}) {
  const { t } = useTheme();
  return (
    <Pressable
      testID={testID}
      accessibilityRole="button"
      accessibilityState={{ selected: !!selected }}
      onPress={onPress}
      style={{
        borderWidth: 1,
        borderColor: selected ? t.primary : t.border,
        borderRadius: radius.pill,
        paddingVertical: spacing.sm,
        paddingHorizontal: spacing.md,
        backgroundColor: selected ? t.primary : t.surface,
        minHeight: 40,
        justifyContent: 'center',
      }}
    >
      <Text
        style={[
          typography.caption,
          selected
            ? { color: t.onPrimary, fontWeight: '600' }
            : { color: t.textPrimary },
        ]}
      >
        {selected ? `✓ ${label}` : label}
      </Text>
    </Pressable>
  );
}

/** "상대에게 공개되지 않아요" 안내 — 잠금 아이콘과 함께 재사용 (스펙 35.3). */
export function PrivacyNotice({ children }: { children: React.ReactNode }) {
  const { t } = useTheme();
  return (
    <View
      style={{
        flexDirection: 'row',
        gap: spacing.sm,
        backgroundColor: t.accentSoft,
        borderRadius: radius.control,
        padding: spacing.smd,
        alignItems: 'center',
      }}
    >
      <Text style={{ fontSize: 14 }}>🔒</Text>
      <Text style={[typography.caption, { color: t.textSecondary, flex: 1 }]}>{children}</Text>
    </View>
  );
}
