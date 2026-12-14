import React, { useState } from 'react';
import { StyleSheet, Switch, View } from 'react-native';
import { useNavigation } from '@react-navigation/native';
import { useQueryClient } from '@tanstack/react-query';
import { archiveApi } from './api';
import { useSession } from '../../shared/state/session';
import { Button, Card, ErrorText, Muted, Screen, Title } from '../../shared/components';
import { spacing, useTheme, ThemeTokens } from '../../shared/theme';

/**
 * 연결 종료 (스펙 화면 24, 5.1).
 * 상대 동의는 필요 없지만, 실수 방지를 위해 안내 → 최종 확인 2단계를 거친다.
 * TODO(출시 전): 비밀번호/생체 인증 단계 추가.
 */
export function DisconnectScreen() {
  const { t } = useTheme();
  const styles = make_styles(t);
  const navigation = useNavigation<any>();
  const queryClient = useQueryClient();
  const refreshMe = useSession((s) => s.refreshMe);

  const [confirming, setConfirming] = useState(false);
  const [blockPartner, setBlockPartner] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const disconnect = async () => {
    setLoading(true);
    setError(null);
    try {
      await archiveApi.disconnect(blockPartner);
      queryClient.clear();
      await refreshMe();   // hasActiveCouple=false → ConnectionGate로 전환
    } catch {
      setError('연결 종료에 실패했어요. 잠시 후 다시 시도해주세요.');
      setLoading(false);
    }
  };

  return (
    <Screen>
      <Card>
        <Title>연결 종료</Title>
        <Muted>종료하면 바로 아래와 같이 처리돼요:</Muted>
        <Muted>· 공동 기록 작성은 즉시 중단돼요.</Muted>
        <Muted>· 함께 만든 추억과 사진은 각자의 지난 기록에서 볼 수 있어요.</Muted>
        <Muted>· 내 개인 메모는 나만 볼 수 있고, 상대의 개인 기록은 포함되지 않아요.</Muted>
        <Muted>· 진행 중인 데이트는 자동으로 취소돼요.</Muted>
        <Muted>· 상대에게는 사실만 간단히 알려져요.</Muted>

        <View style={styles.blockRow}>
          <Muted>상대의 재연결 시도 차단하기</Muted>
          <Switch value={blockPartner} onValueChange={setBlockPartner} trackColor={{ true: t.primary }} />
        </View>

        <ErrorText message={error} />

        {!confirming ? (
          <Button testID="disconnectStep1" label="연결 종료 진행" onPress={() => setConfirming(true)} />
        ) : (
          <View style={{ gap: spacing.sm }}>
            <Muted>정말 종료할까요? 이 동작은 되돌릴 수 없어요.</Muted>
            <Button testID="disconnectConfirm" label="네, 종료할게요" onPress={disconnect} loading={loading} />
          </View>
        )}
        <Button label="돌아가기" onPress={() => navigation.goBack()} variant="ghost" />
      </Card>
    </Screen>
  );
}

const make_styles = (t: ThemeTokens) => StyleSheet.create({
  blockRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginTop: spacing.sm,
  },
});
