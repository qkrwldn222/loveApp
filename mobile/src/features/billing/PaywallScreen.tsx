import React, { useState } from 'react';
import { ScrollView, StyleSheet, Text, View } from 'react-native';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigation } from '@react-navigation/native';
import { api, ApiError } from '../../shared/api/client';
import { Button, Card, ErrorText, Muted, Screen, Title } from '../../shared/components';
import { spacing, useTheme, ThemeTokens } from '../../shared/theme';

interface Entitlements {
  planCode: string;
  storageLimitBytes: number;
  monthlyUploadLimitBytes: number;
  photoMaxBytes: number;
  rerollLimit: number;
  adsDisabled: boolean;
}

const gb = (bytes: number) => `${Math.round(bytes / 1_000_000_000)}GB`;
const mb = (bytes: number) => `${Math.round(bytes / 1_000_000)}MB`;

/**
 * Premium / Paywall (스펙 화면 25).
 * 실제 결제는 StoreKit/Play Billing — 여기서는 dev 구매로 서버 검증 플로우를 사용한다.
 * 표시 가격은 출시 시 Store SDK에서 조회한다 (스펙 21.1).
 */
export function PaywallScreen() {
  const { t } = useTheme();
  const styles = make_styles(t);
  const navigation = useNavigation<any>();
  const queryClient = useQueryClient();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { data: ent, refetch } = useQuery({
    queryKey: ['entitlements'],
    queryFn: () => api.get<Entitlements>('/api/v1/couples/current/entitlements'),
  });

  const act = async (fn: () => Promise<unknown>) => {
    setBusy(true);
    setError(null);
    try {
      await fn();
      await queryClient.invalidateQueries({ queryKey: ['entitlements'] });
      await refetch();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : '요청에 실패했어요.');
    } finally {
      setBusy(false);
    }
  };

  const isPremium = ent?.planCode === 'PREMIUM';

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <ScrollView contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}>
        <Title>{isPremium ? 'Premium 이용 중 ✨' : 'Couple Premium'}</Title>
        <Muted>한 명이 구독하면 두 사람 모두 혜택을 받아요.</Muted>

        <Card style={isPremium ? styles.activeCard : undefined}>
          <Text style={styles.planName}>Premium · 월 5,900원 제안가</Text>
          <Muted>· 공동 저장공간 20GB (Free 1GB)</Muted>
          <Muted>· 월 업로드 5GB (Free 500MB)</Muted>
          <Muted>· 사진 원본 25MB (Free 5MB)</Muted>
          <Muted>· 추천 재생성 광고 없이 4회 (Free 1회 + 광고 보상)</Muted>
          <Muted>· 모든 광고 제거</Muted>
          {!isPremium ? (
            <Button
              testID="buyPremium"
              label="구독하기 (dev 결제)"
              onPress={() =>
                act(() =>
                  api.post('/api/v1/billing/verify', {
                    platform: 'DEV',
                    purchaseToken: `dev-ok-${Date.now()}`,
                  }),
                )
              }
              loading={busy}
            />
          ) : (
            <Muted>지금 두 분 모두 Premium 혜택을 받고 있어요.</Muted>
          )}
        </Card>

        <Card>
          <Muted>현재 적용 중인 한도</Muted>
          {ent ? (
            <>
              <Text style={styles.planName}>{ent.planCode}</Text>
              <Muted>
                저장 {gb(ent.storageLimitBytes)} · 월 업로드 {gb(ent.monthlyUploadLimitBytes)} · 사진{' '}
                {mb(ent.photoMaxBytes)} · 재생성 {ent.rerollLimit}회
              </Muted>
            </>
          ) : (
            <Muted>불러오는 중...</Muted>
          )}
        </Card>

        <Muted>
          개인정보 보호, 기존 기록 열람·삭제·내보내기는 요금제와 관계없이 동일하게 제공돼요.
        </Muted>

        <Button
          label="이전 구독 혜택 연결"
          onPress={() => act(() => api.post('/api/v1/billing/beneficiary'))}
          variant="ghost"
        />
        <ErrorText message={error} />
        <Button label="닫기" onPress={() => navigation.goBack()} variant="ghost" />
      </ScrollView>
    </Screen>
  );
}

const make_styles = (t: ThemeTokens) => StyleSheet.create({
  planName: { fontSize: 18, fontWeight: '700', color: t.textPrimary },
  activeCard: { borderColor: t.primary, borderWidth: 2 },
});
