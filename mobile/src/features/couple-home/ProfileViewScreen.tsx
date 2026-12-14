import React, { useState } from 'react';
import { Image, Pressable, Text, View } from 'react-native';
import * as ImagePicker from 'expo-image-picker';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigation, useRoute } from '@react-navigation/native';
import { coupleApi } from './api';
import { uploadPhoto } from '../memories/api';
import { Button, Card, ErrorText, Input, Muted } from '../../shared/components';
import { MEDIA_DARK, radius, spacing, typography, useTheme } from '../../shared/theme';

/**
 * 프로필 보기 (카톡 프로필 느낌): 큰 사진 + 이름·생일.
 * 내 프로필이면 사진 변경·정보 수정 가능, 상대는 보기 전용.
 */
export function ProfileViewScreen() {
  const { t } = useTheme();
  const navigation = useNavigation<any>();
  const route = useRoute<any>();
  const who: 'me' | 'partner' = route.params?.who ?? 'me';
  const queryClient = useQueryClient();

  const { data: couple, refetch } = useQuery({
    queryKey: ['couples', 'current'],
    queryFn: coupleApi.current,
  });

  const [editing, setEditing] = useState(false);
  const [name, setName] = useState('');
  const [birthday, setBirthday] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (!couple) return null;

  const isMe = who === 'me';
  const displayName = isMe ? couple.myDisplayName : couple.partnerDisplayName;
  const avatarUrl = isMe ? couple.myAvatarUrl : couple.partnerAvatarUrl;
  const birthdayInfo = couple.birthdays.find((b) => b.displayName === displayName);

  const refresh = async () => {
    await queryClient.invalidateQueries({ queryKey: ['couples', 'current'] });
    await refetch();
  };

  const changePhoto = async () => {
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
      await refresh();
    } catch {
      setError('사진 변경에 실패했어요.');
    } finally {
      setBusy(false);
    }
  };

  const startEdit = () => {
    setName(displayName ?? '');
    setBirthday(birthdayInfo?.birthday ?? '');
    setEditing(true);
  };

  const saveInfo = async () => {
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
      await refresh();
      setEditing(false);
    } catch {
      setError('저장에 실패했어요.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={{ flex: 1, backgroundColor: MEDIA_DARK.background }}>
      {/* 큰 사진 영역 */}
      <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center' }}>
        {avatarUrl ? (
          <Image
            source={{ uri: avatarUrl }}
            style={{ width: '100%', height: '100%', maxWidth: 480 }}
            resizeMode="contain"
          />
        ) : (
          <Text style={{ fontSize: 96 }}>🙂</Text>
        )}
        <Pressable
          testID="closeProfile"
          onPress={() => navigation.goBack()}
          accessibilityLabel="닫기"
          style={{ position: 'absolute', top: spacing.lg, right: spacing.screenH, padding: spacing.sm }}
        >
          <Text style={{ color: MEDIA_DARK.text, fontSize: 22 }}>✕</Text>
        </Pressable>
      </View>

      {/* 정보 + 행동 영역 */}
      <View
        style={{
          backgroundColor: t.surface,
          borderTopLeftRadius: radius.card,
          borderTopRightRadius: radius.card,
          padding: spacing.screenH,
          gap: spacing.smd,
          maxWidth: 480,
          width: '100%',
          alignSelf: 'center',
        }}
      >
        <Text style={[typography.section, { color: t.textPrimary, textAlign: 'center' }]}>
          {displayName}
        </Text>
        {birthdayInfo ? (
          <Muted>
            🎂 {birthdayInfo.birthday} · {birthdayInfo.dday === 0 ? '오늘 생일!' : `생일 D-${birthdayInfo.dday}`} · 만{' '}
            {birthdayInfo.internationalAge}세
          </Muted>
        ) : (
          <Muted>{isMe ? '생일을 등록해보세요 🎂' : '아직 생일이 등록되지 않았어요'}</Muted>
        )}

        {isMe && !editing && (
          <View style={{ flexDirection: 'row', gap: spacing.sm }}>
            <View style={{ flex: 1 }}>
              <Button testID="changePhoto" label="📷 사진 변경" onPress={changePhoto} loading={busy} variant="ghost" />
            </View>
            <View style={{ flex: 1 }}>
              <Button testID="editInfo" label="✏️ 정보 수정" onPress={startEdit} variant="ghost" />
            </View>
          </View>
        )}

        {isMe && editing && (
          <View style={{ gap: spacing.sm }}>
            <Input testID="editName" placeholder="표시 이름" value={name} onChangeText={setName} />
            <Input testID="editBirthday" placeholder="생일 YYYY-MM-DD" value={birthday} onChangeText={setBirthday} />
            <Button testID="saveInfo" label="저장" onPress={saveInfo} loading={busy} />
            <Button label="취소" onPress={() => setEditing(false)} variant="ghost" />
          </View>
        )}

        <ErrorText message={error} />
      </View>
    </View>
  );
}
