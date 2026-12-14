import React, { useState } from 'react';
import { Image, Pressable, ScrollView, Text, View } from 'react-native';
import * as ImagePicker from 'expo-image-picker';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigation } from '@react-navigation/native';
import { coupleApi } from '../couple-home/api';
import { uploadPhoto } from '../memories/api';
import { useSession } from '../../shared/state/session';
import { Button, Card, ErrorText, Input, Muted, Screen, SectionTitle, Title } from '../../shared/components';
import { radius, spacing, typography, useTheme } from '../../shared/theme';

/** My / 설정 (스펙 화면 23). 관리 기능은 전부 여기로 — 홈은 둘만의 공간으로 유지한다. */
export function MyScreen() {
  const navigation = useNavigation<any>();
  const { t } = useTheme();
  const queryClient = useQueryClient();
  const signOut = useSession((s) => s.signOut);

  const { data: couple, refetch } = useQuery({
    queryKey: ['couples', 'current'],
    queryFn: coupleApi.current,
  });

  const [editing, setEditing] = useState(false);
  const [name, setName] = useState('');
  const [birthday, setBirthday] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const startEdit = () => {
    setName(couple?.myDisplayName ?? '');
    const mine = couple?.birthdays.find((b) => b.displayName === couple?.myDisplayName);
    setBirthday(mine?.birthday ?? '');
    setEditing(true);
  };

  const saveProfile = async () => {
    if (birthday && !/^\d{4}-\d{2}-\d{2}$/.test(birthday)) {
      setError('생일은 YYYY-MM-DD 형식으로 입력해주세요.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await coupleApi.updateMyProfile({
        displayName: name.trim() || undefined,
        birthday: birthday || undefined,
      });
      await queryClient.invalidateQueries({ queryKey: ['couples', 'current'] });
      await refetch();
      setEditing(false);
    } catch {
      setError('저장에 실패했어요.');
    } finally {
      setBusy(false);
    }
  };

  const changeAvatar = async () => {
    const result = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ['images'],
      allowsEditing: true,
      aspect: [1, 1],
      quality: 0.9,
    });
    if (result.canceled) return;
    setBusy(true);
    setError(null);
    try {
      const asset = result.assets[0];
      const assetId = await uploadPhoto(asset.uri, asset.mimeType ?? 'image/jpeg');
      await coupleApi.updateMyProfile({ avatarAssetId: assetId });
      await queryClient.invalidateQueries({ queryKey: ['couples', 'current'] });
      await refetch();
    } catch {
      setError('사진 변경에 실패했어요.');
    } finally {
      setBusy(false);
    }
  };

  const MenuRow = ({ icon, label, onPress }: { icon: string; label: string; onPress: () => void }) => (
    <Pressable
      onPress={onPress}
      accessibilityRole="button"
      accessibilityLabel={label}
      style={({ pressed }) => [
        {
          flexDirection: 'row',
          alignItems: 'center',
          gap: spacing.smd,
          paddingVertical: spacing.smd,
          minHeight: 48,
        },
        pressed && { opacity: 0.7 },
      ]}
    >
      <Text style={{ fontSize: 18 }}>{icon}</Text>
      <Text style={[typography.body, { color: t.textPrimary, flex: 1 }]}>{label}</Text>
      <Text style={{ color: t.textSecondary }}>›</Text>
    </Pressable>
  );

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <ScrollView contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}>
        <Title>My</Title>

        {/* 내 프로필 */}
        <Card>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: spacing.md }}>
            <Pressable testID="changeAvatar" onPress={changeAvatar} accessibilityLabel="프로필 사진 변경">
              {couple?.myAvatarUrl ? (
                <Image
                  source={{ uri: couple.myAvatarUrl }}
                  style={{ width: 64, height: 64, borderRadius: 32 }}
                />
              ) : (
                <View
                  style={{
                    width: 64,
                    height: 64,
                    borderRadius: 32,
                    backgroundColor: t.accentSoft,
                    alignItems: 'center',
                    justifyContent: 'center',
                  }}
                >
                  <Text style={{ fontSize: 24 }}>🙂</Text>
                </View>
              )}
            </Pressable>
            <View style={{ flex: 1 }}>
              <SectionTitle>{couple?.myDisplayName ?? '...'}</SectionTitle>
              <Muted>사진을 눌러 프로필을 바꿔보세요</Muted>
            </View>
          </View>

          {editing ? (
            <View style={{ gap: spacing.sm }}>
              <Input testID="editName" placeholder="표시 이름" value={name} onChangeText={setName} />
              <Input
                testID="editBirthday"
                placeholder="생일 YYYY-MM-DD"
                value={birthday}
                onChangeText={setBirthday}
              />
              <Button testID="saveProfile" label="저장" onPress={saveProfile} loading={busy} />
              <Button label="취소" onPress={() => setEditing(false)} variant="ghost" />
            </View>
          ) : (
            <Button testID="editProfile" label="이름·생일 수정" onPress={startEdit} variant="ghost" />
          )}
          <ErrorText message={error} />
        </Card>

        {/* 설정 메뉴 */}
        <Card style={{ gap: 0 }}>
          <MenuRow icon="🎨" label="화면 테마" onPress={() => navigation.navigate('ThemeSettings')} />
          <MenuRow icon="✨" label="Premium" onPress={() => navigation.navigate('Paywall')} />
          <MenuRow icon="📦" label="지난 기록" onPress={() => navigation.navigate('Archive')} />
          <MenuRow icon="🔗" label="연결 관리" onPress={() => navigation.navigate('Disconnect')} />
        </Card>

        <Button label="로그아웃" onPress={signOut} variant="ghost" />
      </ScrollView>
    </Screen>
  );
}
