import React, { useState } from 'react';
import { Pressable, ScrollView, Text, View } from 'react-native';
import { useNavigation } from '@react-navigation/native';
import { Button, Muted, Screen, Title } from '../../shared/components';
import { radius, spacing, THEMES, ThemeId, ThemeTokens, typography, useTheme } from '../../shared/theme';

/**
 * 테마 선택 (스펙 화면 36, 36장).
 * - 카드를 눌러도 미리보기만 바뀐다. '적용하기'를 눌러야 저장된다.
 * - 취소/뒤로 가기는 기존 테마를 유지한다.
 * - 개인 설정 — 상대의 화면에는 영향이 없다.
 */

/** 동일한 샘플 내용으로 테마 차이만 비교한다 (스펙 35.3). 실제 개인 데이터를 쓰지 않는다. */
function ThemePreviewCard({
  tokens,
  selected,
  current,
  onPress,
}: {
  tokens: ThemeTokens;
  selected: boolean;
  current: boolean;
  onPress: () => void;
}) {
  return (
    <Pressable
      testID={`theme-${tokens.id}`}
      accessibilityRole="button"
      accessibilityState={{ selected }}
      onPress={onPress}
      style={{
        borderRadius: radius.card,
        borderWidth: selected ? 3 : 1,
        borderColor: selected ? tokens.focusRing : tokens.border,
        backgroundColor: tokens.background,
        padding: spacing.md,
        gap: spacing.sm,
      }}
    >
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
        <Text style={[typography.body, { fontWeight: '700', color: tokens.textPrimary }]}>
          {tokens.displayName}
        </Text>
        {current && (
          <Text style={[typography.caption, { color: tokens.primary, fontWeight: '600' }]}>
            ✓ 사용 중
          </Text>
        )}
      </View>
      {/* 샘플 Home 축소판 */}
      <View
        style={{
          backgroundColor: tokens.surface,
          borderRadius: radius.control,
          borderWidth: 1,
          borderColor: tokens.border,
          padding: spacing.smd,
          gap: 6,
        }}
      >
        <Text style={[typography.caption, { color: tokens.textPrimary, fontWeight: '700' }]}>
          우리 ❤ 함께한 234일
        </Text>
        <Text style={[typography.caption, { color: tokens.textSecondary }]}>
          오늘의 질문에 답해볼까요?
        </Text>
        <View
          style={{
            backgroundColor: tokens.primary,
            borderRadius: radius.control,
            paddingVertical: 8,
            alignItems: 'center',
          }}
        >
          <Text style={[typography.caption, { color: tokens.onPrimary, fontWeight: '600' }]}>
            데이트 정하러 가기
          </Text>
        </View>
      </View>
    </Pressable>
  );
}

export function ThemeScreen() {
  const navigation = useNavigation<any>();
  const { t, themeId, applyTheme } = useTheme();
  // 선택(미리보기)과 적용을 분리 (스펙 36장 2단계)
  const [previewId, setPreviewId] = useState<ThemeId>(themeId);
  const [applying, setApplying] = useState(false);

  const dirty = previewId !== themeId;

  const apply = async () => {
    setApplying(true);
    await applyTheme(previewId);   // 즉시 반영 + 로컬 저장 + 서버 동기화
    setApplying(false);
    navigation.goBack();
  };

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <ScrollView contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}>
        <Title>화면 테마</Title>
        <Muted>
          현재 테마: {THEMES[themeId].displayName} · 테마는 나만의 설정이에요. 상대의 화면은 바뀌지
          않아요.
        </Muted>

        {(Object.keys(THEMES) as ThemeId[]).map((id) => (
          <ThemePreviewCard
            key={id}
            tokens={THEMES[id]}
            selected={previewId === id}
            current={themeId === id}
            onPress={() => setPreviewId(id)}
          />
        ))}

        <Button
          testID="applyTheme"
          label={dirty ? `'${THEMES[previewId].displayName}' 적용하기` : '적용하기'}
          onPress={apply}
          loading={applying}
          disabled={!dirty}
        />
        <Button label="취소" onPress={() => navigation.goBack()} variant="ghost" />
      </ScrollView>
    </Screen>
  );
}
