import React, { useEffect, useState } from 'react';
import { Image, ImageBackground, Pressable, ScrollView, Text, View } from 'react-native';
import * as ImagePicker from 'expo-image-picker';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigation } from '@react-navigation/native';
import { calendarApi, coupleApi, CurrentCouple } from './api';
import { dateApi } from '../date/api';
import { memoriesApi, uploadPhoto } from '../memories/api';
import { Button, Card, Input, Muted, Screen } from '../../shared/components';
import { radius, spacing, typography, useTheme } from '../../shared/theme';
import { syncWidget } from '../../shared/widget/widgetSync';

/** 동그란 아바타 — 내 것은 탭해서 바로 변경(카톡 프로필처럼). */
function Avatar({
  url,
  size = 56,
  onPress,
  editable,
}: {
  url: string | null;
  size?: number;
  onPress?: () => void;
  editable?: boolean;
}) {
  const { t } = useTheme();
  const body = url ? (
    <Image
      source={{ uri: url }}
      style={{ width: size, height: size, borderRadius: size / 2, borderWidth: 2, borderColor: t.surface }}
    />
  ) : (
    <View
      style={{
        width: size,
        height: size,
        borderRadius: size / 2,
        backgroundColor: t.accentSoft,
        borderWidth: 2,
        borderColor: t.surface,
        alignItems: 'center',
        justifyContent: 'center',
      }}
    >
      <Text style={{ fontSize: size * 0.45 }}>🙂</Text>
    </View>
  );
  if (!onPress) return body;
  return (
    <Pressable onPress={onPress} accessibilityLabel="내 프로필 사진 변경" testID="myAvatar">
      {body}
      {editable && (
        <View
          style={{
            position: 'absolute',
            right: -2,
            bottom: -2,
            width: 20,
            height: 20,
            borderRadius: 10,
            backgroundColor: t.primary,
            alignItems: 'center',
            justifyContent: 'center',
          }}
        >
          <Text style={{ fontSize: 11 }}>📷</Text>
        </View>
      )}
    </Pressable>
  );
}

/** 커버 + 아바타 + D-day — 우리만의 공간 상단 (커버를 길게 눌러 변경). */
function CoupleHeader({
  couple,
  onCoverChanged,
  onOpenProfile,
}: {
  couple: CurrentCouple;
  onCoverChanged: () => void;
  onOpenProfile: (who: 'me' | 'partner') => void;
}) {
  const { t } = useTheme();
  const [busy, setBusy] = useState(false);
  // 업로드는 끝났고 "누구에게 보일지" 선택을 기다리는 커버 asset
  const [pendingAssetId, setPendingAssetId] = useState<number | null>(null);

  const changeCover = async () => {
    if (busy || pendingAssetId != null) return;
    const result = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ['images'],
      allowsEditing: true,
      aspect: [4, 3],
      quality: 0.9,
    });
    if (result.canceled) return;
    setBusy(true);
    try {
      const asset = result.assets[0];
      const assetId = await uploadPhoto(asset.uri, asset.mimeType ?? 'image/jpeg');
      setPendingAssetId(assetId); // 적용 범위는 사용자가 고른 뒤에
    } finally {
      setBusy(false);
    }
  };

  const applyCover = async (scope: 'SHARED' | 'PERSONAL') => {
    if (pendingAssetId == null || busy) return;
    setBusy(true);
    try {
      if (scope === 'SHARED') await coupleApi.update({ coverAssetId: pendingAssetId });
      else await coupleApi.setMyCover(pendingAssetId);
      setPendingAssetId(null);
      onCoverChanged();
    } finally {
      setBusy(false);
    }
  };

  const revertToShared = async () => {
    if (busy) return;
    setBusy(true);
    try {
      await coupleApi.clearMyCover();
      onCoverChanged();
    } finally {
      setBusy(false);
    }
  };

  const light = !couple.coverUrl;
  const inner = (
    <View style={{ padding: spacing.md, gap: spacing.smd, alignItems: 'center' }}>
      <View style={{ flexDirection: 'row' }}>
        <Avatar url={couple.myAvatarUrl} onPress={() => onOpenProfile('me')} editable />
        <View style={{ marginLeft: -14 }}>
          <Avatar url={couple.partnerAvatarUrl} onPress={() => onOpenProfile('partner')} />
        </View>
      </View>
      <Text style={[typography.section, { color: light ? t.textPrimary : '#FFFFFF' }]}>
        {couple.name ?? `${couple.myDisplayName} ❤ ${couple.partnerDisplayName}`}
      </Text>
      <Text style={{ fontSize: 34, fontWeight: '800', color: light ? t.primary : '#FFFFFF' }}>
        {couple.daysTogether}일째 함께
      </Text>
      {busy ? <Muted>사진 바꾸는 중...</Muted> : null}
      {couple.coverScope === 'PERSONAL' && (
        <Pressable
          testID="revertCover"
          onPress={revertToShared}
          accessibilityLabel="공유 커버로 되돌리기"
          style={{
            backgroundColor: 'rgba(0,0,0,0.45)',
            borderRadius: radius.pill,
            paddingVertical: 4,
            paddingHorizontal: 10,
          }}
        >
          <Text style={[typography.caption, { color: '#FFFFFF' }]}>
            🔒 나만 보는 커버 · 눌러서 공유 커버로
          </Text>
        </Pressable>
      )}
      {pendingAssetId != null && (
        <View
          style={{
            backgroundColor: t.surface,
            borderRadius: radius.card,
            padding: spacing.smd,
            gap: spacing.sm,
            alignSelf: 'stretch',
            borderWidth: 1,
            borderColor: t.border,
          }}
        >
          <Text style={[typography.caption, { color: t.textPrimary, fontWeight: '700', textAlign: 'center' }]}>
            이 커버, 누구에게 보일까요?
          </Text>
          <View style={{ flexDirection: 'row', gap: spacing.sm }}>
            <Pressable
              testID="coverShared"
              onPress={() => applyCover('SHARED')}
              style={{
                flex: 1,
                backgroundColor: t.primary,
                borderRadius: radius.pill,
                paddingVertical: 8,
                alignItems: 'center',
              }}
            >
              <Text style={[typography.caption, { color: '#FFFFFF', fontWeight: '700' }]}>우리 둘 다 💑</Text>
            </Pressable>
            <Pressable
              testID="coverPersonal"
              onPress={() => applyCover('PERSONAL')}
              style={{
                flex: 1,
                borderWidth: 1,
                borderColor: t.primary,
                borderRadius: radius.pill,
                paddingVertical: 8,
                alignItems: 'center',
              }}
            >
              <Text style={[typography.caption, { color: t.primary, fontWeight: '700' }]}>나만 보기 🔒</Text>
            </Pressable>
          </View>
          <Pressable testID="coverCancel" onPress={() => setPendingAssetId(null)} style={{ alignItems: 'center' }}>
            <Text style={[typography.caption, { color: t.textSecondary }]}>취소</Text>
          </Pressable>
        </View>
      )}
    </View>
  );

  return (
    <Pressable onLongPress={changeCover} accessibilityLabel="길게 눌러 커버 사진 변경" testID="coupleHeader">
      {couple.coverUrl ? (
        <ImageBackground
          source={{ uri: couple.coverUrl }}
          style={{ borderRadius: radius.card, overflow: 'hidden' }}
          imageStyle={{ borderRadius: radius.card }}
        >
          {/* 사진 위 텍스트는 scrim 위에 (스펙 34.1) */}
          <View style={{ backgroundColor: 'rgba(0,0,0,0.35)' }}>{inner}</View>
        </ImageBackground>
      ) : (
        <View
          style={{
            borderRadius: radius.card,
            backgroundColor: t.accentSoft,
            borderWidth: 1,
            borderColor: t.border,
          }}
        >
          {inner}
          <Text
            style={[
              typography.caption,
              { color: t.textSecondary, textAlign: 'center', paddingBottom: spacing.sm },
            ]}
          >
            길게 눌러 우리만의 커버 사진을 걸어보세요 🖼
          </Text>
        </View>
      )}
    </Pressable>
  );
}

/**
 * 오늘의 질문 카드.
 * PREFERENCE: 내 답 비공개(추천 학습용).
 * RELATIONSHIP: 둘 다 답하면 서로 공개 — 제출 전 고지 (스펙 4.2 v1.2.1).
 */
function TodayQuestionCard({ partnerName }: { partnerName?: string }) {
  const { t } = useTheme();
  const queryClient = useQueryClient();
  const { data: q, refetch } = useQuery({ queryKey: ['todayQuestion'], queryFn: dateApi.todayQuestion });
  const [done, setDone] = useState(false);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);

  if (!q) return null;

  // ── RELATIONSHIP: 상호 공개 플로우 ──
  if (q.type === 'RELATIONSHIP') {
    if (q.bothAnswered) {
      return (
        <Card testID="questionRevealed">
          <Muted>오늘의 질문 · 둘 다 답해서 공개됐어요 💌</Muted>
          <Text style={[typography.body, { fontWeight: '700', color: t.textPrimary }]}>{q.prompt}</Text>
          <View style={{ gap: spacing.sm }}>
            <View style={{ backgroundColor: t.accentSoft, borderRadius: radius.card, padding: spacing.smd }}>
              <Muted>나</Muted>
              <Text style={[typography.body, { color: t.textPrimary }]}>{q.myAnswerText}</Text>
            </View>
            <View style={{ backgroundColor: t.accentSoft, borderRadius: radius.card, padding: spacing.smd }}>
              <Muted>{partnerName ?? '상대'}</Muted>
              <Text style={[typography.body, { color: t.textPrimary }]}>{q.partnerAnswerText}</Text>
            </View>
          </View>
        </Card>
      );
    }
    if (q.myAnswered) {
      return (
        <Card testID="questionWaiting">
          <Muted>오늘의 질문 · 응답 대기 중</Muted>
          <Text style={[typography.body, { fontWeight: '700', color: t.textPrimary }]}>{q.prompt}</Text>
          <View style={{ backgroundColor: t.accentSoft, borderRadius: radius.card, padding: spacing.smd }}>
            <Muted>나</Muted>
            <Text style={[typography.body, { color: t.textPrimary }]}>{q.myAnswerText}</Text>
          </View>
          <Muted>둘 다 답하면 서로의 답이 공개돼요 💌</Muted>
        </Card>
      );
    }
    const submitText = async () => {
      if (!text.trim() || busy) return;
      setBusy(true);
      try {
        await dateApi.answerQuestionText(q.instanceId, text.trim());
        setText('');
        await queryClient.invalidateQueries({ queryKey: ['todayQuestion'] });
        await refetch();
      } finally {
        setBusy(false);
      }
    };
    return (
      <Card>
        <Muted>오늘의 질문 · 둘 다 답하면 서로 공개돼요 💌</Muted>
        <Text style={[typography.body, { fontWeight: '700', color: t.textPrimary }]}>{q.prompt}</Text>
        <Input
          testID="questionText"
          placeholder="내 답을 남겨보세요"
          value={text}
          onChangeText={setText}
        />
        <Button testID="questionSubmit" label="답변 보내기" onPress={submitText} loading={busy} />
      </Card>
    );
  }

  // ── PREFERENCE: 비공개, 선택형 ──
  if (q.myAnswered || done) return null;
  let options: { value: number; label: string }[] = [];
  try {
    options = JSON.parse(q.answerSchema).options ?? [];
  } catch {
    return null;
  }
  if (!options.length) return null;

  const answer = async (value: number) => {
    await dateApi.answerQuestion(q.instanceId, value);
    setDone(true);
    queryClient.invalidateQueries({ queryKey: ['todayQuestion'] });
  };

  return (
    <Card>
      <Muted>오늘의 질문 · 내 답은 비공개예요 🔒</Muted>
      <Text style={[typography.body, { fontWeight: '700', color: t.textPrimary }]}>{q.prompt}</Text>
      <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm }}>
        {options.map((o) => (
          <Pressable
            key={o.value}
            testID={`qa-${o.value}`}
            onPress={() => answer(o.value)}
            style={{
              borderWidth: 1,
              borderColor: t.primary,
              borderRadius: radius.pill,
              paddingVertical: 8,
              paddingHorizontal: 14,
            }}
          >
            <Text style={[typography.caption, { color: t.primary, fontWeight: '600' }]}>{o.label}</Text>
          </Pressable>
        ))}
      </View>
    </Card>
  );
}

export function HomeScreen() {
  const { t } = useTheme();
  const navigation = useNavigation<any>();
  const queryClient = useQueryClient();

  const { data: couple, refetch } = useQuery({ queryKey: ['couples', 'current'], queryFn: coupleApi.current });
  const { data: glance } = useQuery({ queryKey: ['glance'], queryFn: calendarApi.glance });

  // 홈 위젯 데이터 동기화 (iOS 전용, 그 외 no-op)
  useEffect(() => {
    if (couple) void syncWidget(couple);
  }, [couple]);
  const { data: memories } = useQuery({ queryKey: ['memories'], queryFn: memoriesApi.list });

  const refreshCouple = () => {
    queryClient.invalidateQueries({ queryKey: ['couples', 'current'] });
    refetch();
  };

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.lg }}>
      <ScrollView
        contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}
        showsVerticalScrollIndicator={false}
      >
        {couple ? (
          <CoupleHeader
            couple={couple}
            onCoverChanged={refreshCouple}
            onOpenProfile={(who) => navigation.navigate('ProfileView', { who })}
          />
        ) : (
          <Muted>불러오는 중...</Muted>
        )}

        {/* 기념일 + 생일 배지 */}
        {couple && (couple.nextAnniversary || couple.birthdays?.length) ? (
          <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm }}>
            {couple.nextAnniversary && (
              <View
                style={{
                  flexDirection: 'row',
                  gap: 6,
                  backgroundColor: t.primary,
                  borderRadius: radius.pill,
                  paddingVertical: 8,
                  paddingHorizontal: 14,
                  alignItems: 'center',
                }}
              >
                <Text style={[typography.caption, { color: '#FFFFFF', fontWeight: '700' }]}>
                  {couple.nextAnniversary.title}{' '}
                  {couple.nextAnniversary.dday === 0 ? '오늘이에요!' : `D-${couple.nextAnniversary.dday}`}
                </Text>
              </View>
            )}
            {couple.birthdays.map((b) => (
              <View
                key={b.displayName}
                style={{
                  flexDirection: 'row',
                  gap: 6,
                  backgroundColor: t.surface,
                  borderWidth: 1,
                  borderColor: t.border,
                  borderRadius: radius.pill,
                  paddingVertical: 8,
                  paddingHorizontal: 14,
                  alignItems: 'center',
                }}
              >
                <Text>🎂</Text>
                <Text style={[typography.caption, { color: t.textPrimary }]}>
                  {b.displayName} {b.dday === 0 ? '오늘 생일!' : `생일 D-${b.dday}`}
                  <Text style={{ color: t.textSecondary }}> · 만 {b.internationalAge}세</Text>
                </Text>
              </View>
            ))}
          </View>
        ) : null}

        {/* 다녀온 약속 → 기록으로 잇기 */}
        {glance?.unrecorded?.length ? (
          <Card style={{ backgroundColor: t.accentSoft, borderColor: t.border }}>
            <Muted>다녀온 약속이 있어요. 어디 갔는지 남겨볼까요?</Muted>
            {glance.unrecorded.map((e) => (
              <Pressable
                key={e.eventId}
                testID={`record-${e.eventId}`}
                onPress={() =>
                  navigation.navigate('MemoryCreate', {
                    eventId: e.eventId,
                    title: e.title,
                    occurredOn: e.date,
                  })
                }
              >
                <Text style={[typography.body, { color: t.primary, fontWeight: '600' }]}>
                  ✏️ {e.title} · {e.date.slice(5).replace('-', '/')}
                </Text>
              </Pressable>
            ))}
          </Card>
        ) : null}

        {/* 다가오는 약속 */}
        {glance?.upcoming?.length ? (
          <Card>
            <Muted>다가오는 약속</Muted>
            {glance.upcoming.slice(0, 3).map((e) => (
              <Text key={e.eventId} style={[typography.body, { color: t.textPrimary }]}>
                📌 {e.title} · {e.date.slice(5).replace('-', '/')}
              </Text>
            ))}
          </Card>
        ) : (
          <Pressable testID="goCalendar" onPress={() => navigation.navigate('Calendar')}>
            <Card>
              <Muted>다음 약속을 달력에 남겨볼까요? →</Muted>
            </Card>
          </Pressable>
        )}

        <TodayQuestionCard partnerName={couple?.partnerDisplayName} />

        {/* 최근 추억 스트립 */}
        {memories?.length ? (
          <View style={{ gap: spacing.sm }}>
            <Muted>최근 추억</Muted>
            <ScrollView horizontal showsHorizontalScrollIndicator={false}>
              {memories.slice(0, 6).map((m) => (
                <Pressable
                  key={m.memoryId}
                  onPress={() => navigation.navigate('MemoryDetail', { memoryId: m.memoryId })}
                  style={{ marginRight: spacing.sm, width: 96 }}
                >
                  {m.coverUrl ? (
                    <Image
                      source={{ uri: m.coverUrl }}
                      style={{ width: 96, height: 96, borderRadius: radius.md }}
                    />
                  ) : (
                    <View
                      style={{
                        width: 96,
                        height: 96,
                        borderRadius: radius.md,
                        backgroundColor: t.surfaceMuted,
                        alignItems: 'center',
                        justifyContent: 'center',
                      }}
                    >
                      <Text>📷</Text>
                    </View>
                  )}
                  <Text
                    numberOfLines={1}
                    style={[typography.caption, { color: t.textSecondary, marginTop: 4 }]}
                  >
                    {m.title}
                  </Text>
                </Pressable>
              ))}
            </ScrollView>
          </View>
        ) : null}
      </ScrollView>
    </Screen>
  );
}
