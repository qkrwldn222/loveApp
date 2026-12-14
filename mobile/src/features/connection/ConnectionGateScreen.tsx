import React, { useState } from 'react';
import { Text, View } from 'react-native';
import { api, ApiError } from '../../shared/api/client';
import { useNavigation } from '@react-navigation/native';
import { useSession } from '../../shared/state/session';
import { Button, Card, ErrorText, Input, Muted, Screen, Title } from '../../shared/components';
import { spacing, useTheme, ThemeTokens } from '../../shared/theme';

interface CreateInviteResult {
  inviteId: number;
  inviteToken: string;
  shortCode: string;
  expiresAt: string;
}

const ERROR_MESSAGES: Record<string, string> = {
  INVITE_NOT_FOUND: '초대를 찾을 수 없어요. 코드를 확인해주세요.',
  INVITE_EXPIRED: '초대가 만료됐어요. 새 초대를 요청해주세요.',
  INVITE_ALREADY_USED: '이미 사용된 초대예요.',
  SELF_INVITE_FORBIDDEN: '내가 만든 초대는 수락할 수 없어요.',
  ALREADY_COUPLED: '이미 연결된 상태예요.',
  ACCEPT_NOT_POSSIBLE: '지금은 연결할 수 없어요.',
};

function toMessage(e: unknown): string {
  if (e instanceof ApiError) return ERROR_MESSAGES[e.code] ?? '요청에 실패했어요.';
  return '요청에 실패했어요.';
}

interface InvitePreview {
  inviterDisplayName: string;
  expiresAt: string;
}

/** 딥링크로 받은 초대 (스펙 화면 6): 초대자 확인 후 명시적 수락. */
function PendingInviteCard() {
  const { t } = useTheme();
  const pendingToken = useSession((s) => s.pendingInviteToken);
  const setPendingInvite = useSession((s) => s.setPendingInvite);
  const refreshMe = useSession((s) => s.refreshMe);
  const [preview, setPreview] = useState<InvitePreview | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  React.useEffect(() => {
    if (!pendingToken) return;
    api
      .get<InvitePreview>(`/api/v1/couple-invites/${pendingToken}/preview`)
      .then(setPreview)
      .catch((e) => setError(toMessage(e)));
  }, [pendingToken]);

  if (!pendingToken) return null;

  const accept = async () => {
    setLoading(true);
    setError(null);
    try {
      await api.post(`/api/v1/couple-invites/${pendingToken}/accept`);
      setPendingInvite(null);
      await refreshMe();
    } catch (e) {
      setError(toMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card>
      <Title>받은 초대</Title>
      {preview ? (
        <Muted>{preview.inviterDisplayName}님과 커플 공간을 만들까요?</Muted>
      ) : (
        <Muted>초대를 확인하는 중...</Muted>
      )}
      <ErrorText message={error} />
      <Button testID="acceptPending" label="연결하기" onPress={accept} loading={loading} disabled={!preview} />
      <Button label="아니요" onPress={() => setPendingInvite(null)} variant="ghost" />
    </Card>
  );
}

/** Connection Gate (스펙 화면 4·5): 초대 만들기 또는 코드 입력. */
export function ConnectionGateScreen() {
  const { t } = useTheme();
  const navigation = useNavigation<any>();
  const refreshMe = useSession((s) => s.refreshMe);
  const signOut = useSession((s) => s.signOut);

  const [invite, setInvite] = useState<CreateInviteResult | null>(null);
  const [code, setCode] = useState('');
  const [loading, setLoading] = useState<'create' | 'accept' | null>(null);
  const [error, setError] = useState<string | null>(null);

  const createInvite = async () => {
    setLoading('create');
    setError(null);
    try {
      setInvite(await api.post<CreateInviteResult>('/api/v1/couple-invites'));
    } catch (e) {
      setError(toMessage(e));
    } finally {
      setLoading(null);
    }
  };

  const acceptByCode = async () => {
    if (!/^\d{6}$/.test(code)) {
      setError('6자리 숫자 코드를 입력해주세요.');
      return;
    }
    setLoading('accept');
    setError(null);
    try {
      await api.post('/api/v1/couple-invites/code/accept', { code });
      await refreshMe(); // hasActiveCouple=true → Home으로 전환
    } catch (e) {
      setError(toMessage(e));
    } finally {
      setLoading(null);
    }
  };

  return (
    <Screen>
      <View style={{ gap: spacing.lg }}>
        <PendingInviteCard />
        <Card>
          <Title>상대와 연결하기</Title>
          <Muted>초대를 보내거나, 받은 6자리 코드를 입력해주세요.</Muted>
          <Button
            testID="createInvite"
            label="상대 초대하기"
            onPress={createInvite}
            loading={loading === 'create'}
          />
          {invite && (
            <View style={{ gap: spacing.xs }}>
              <Muted>이 코드를 상대에게 알려주세요 (24시간 유효):</Muted>
              <Text testID="shortCode" style={{ fontSize: 34, fontWeight: '800', letterSpacing: 6, color: t.primary }}>
                {invite.shortCode}
              </Text>
            </View>
          )}
        </Card>

        <Card>
          <Muted>초대 코드를 받았나요?</Muted>
          <Input
            testID="codeInput"
            placeholder="6자리 코드"
            value={code}
            onChangeText={setCode}
            keyboardType="number-pad"
            maxLength={6}
          />
          <Button
            testID="acceptCode"
            label="연결하기"
            onPress={acceptByCode}
            loading={loading === 'accept'}
            variant="ghost"
          />
        </Card>

        <ErrorText message={error} />
        <Button testID="viewArchives" label="지난 기록 보기" onPress={() => navigation.navigate('Archive')} variant="ghost" />
        <Button label="로그아웃" onPress={signOut} variant="ghost" />
      </View>
    </Screen>
  );
}
