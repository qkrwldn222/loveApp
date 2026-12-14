import React, { useState } from 'react';
import { View } from 'react-native';
import { api } from '../../shared/api/client';
import { useSession } from '../../shared/state/session';
import { Button, Card, ErrorText, Input, Muted, Screen, Title } from '../../shared/components';
import { spacing } from '../../shared/theme';

interface TestUserResponse {
  userId: number;
  displayName: string;
  accessToken: string;
}

/**
 * dev 로그인 (소셜 로그인 전 임시).
 * Apple/Google/이메일 로그인은 Phase 1에서 이 화면을 교체한다.
 */
export function DevLoginScreen() {
  const signIn = useSession((s) => s.signIn);
  const [name, setName] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const login = async () => {
    if (!name.trim()) return;
    setLoading(true);
    setError(null);
    try {
      const res = await api.post<TestUserResponse>('/dev/test-users', { displayName: name.trim() });
      await signIn(res.accessToken);
    } catch (e) {
      setError(e instanceof Error ? e.message : '로그인에 실패했어요');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Screen>
      <Card>
        <Title>우리, 시작해볼까요</Title>
        <Muted>개발용 로그인이에요. 이름만 입력하면 테스트 계정이 만들어져요.</Muted>
        <Input
          testID="displayName"
          placeholder="표시 이름"
          value={name}
          onChangeText={setName}
          autoFocus
        />
        <ErrorText message={error} />
        <View style={{ gap: spacing.sm }}>
          <Button testID="loginButton" label="시작하기" onPress={login} loading={loading} />
        </View>
      </Card>
    </Screen>
  );
}
