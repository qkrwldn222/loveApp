import React, { useEffect, useState } from 'react';
import { Image, ScrollView, StyleSheet, View } from 'react-native';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigation, useRoute } from '@react-navigation/native';
import { memoriesApi } from './api';
import { Button, Card, ErrorText, Input, Muted, Screen, Title } from '../../shared/components';
import { radius, spacing, useTheme, ThemeTokens } from '../../shared/theme';

/** Memory 상세 (스펙 화면 18): 사진·장소·공동 캡션 + 본인만 보는 개인 메모. */
export function MemoryDetailScreen() {
  const { t } = useTheme();
  const styles = make_styles(t);
  const navigation = useNavigation<any>();
  const route = useRoute<any>();
  const memoryId: number = route.params.memoryId;
  const queryClient = useQueryClient();

  const { data, isLoading } = useQuery({
    queryKey: ['memory', memoryId],
    queryFn: () => memoriesApi.detail(memoryId),
  });

  const [note, setNote] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (data) setNote(data.myNote ?? '');
  }, [data]);

  const saveNote = async () => {
    if (!note.trim()) return;
    setSaving(true);
    setError(null);
    try {
      await memoriesApi.saveMyNote(memoryId, note.trim());
      await queryClient.invalidateQueries({ queryKey: ['memory', memoryId] });
    } catch {
      setError('메모 저장에 실패했어요.');
    } finally {
      setSaving(false);
    }
  };

  const remove = async () => {
    try {
      await memoriesApi.remove(memoryId);
      await queryClient.invalidateQueries({ queryKey: ['memories'] });
      await queryClient.invalidateQueries({ queryKey: ['story'] });
      navigation.goBack();
    } catch {
      setError('삭제에 실패했어요.');
    }
  };

  if (isLoading || !data) {
    return (
      <Screen>
        <Muted>불러오는 중...</Muted>
      </Screen>
    );
  }

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <ScrollView contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}>
        <Title>{data.title}</Title>
        <Muted>
          {data.occurredOn}
          {data.places.length ? ` · 📍 ${data.places.join(', ')}` : ''}
        </Muted>
        {data.caption ? <Muted>{data.caption}</Muted> : null}

        {data.assets.length > 0 && (
          <ScrollView horizontal showsHorizontalScrollIndicator={false}>
            {data.assets.map((a) => (
              <Image key={a.assetId} source={{ uri: a.url }} style={styles.photo} />
            ))}
          </ScrollView>
        )}

        <Card>
          <Muted>나만 보는 메모 — 상대에게는 보이지 않아요.</Muted>
          <Input
            testID="myNote"
            placeholder="이날의 내 마음을 남겨보세요"
            value={note}
            onChangeText={setNote}
            multiline
          />
          <ErrorText message={error} />
          <Button testID="saveNote" label="메모 저장" onPress={saveNote} loading={saving} variant="ghost" />
        </Card>

        <View style={{ gap: spacing.sm }}>
          <Button label="닫기" onPress={() => navigation.goBack()} variant="ghost" />
          <Button testID="deleteMemory" label="이 추억 삭제" onPress={remove} variant="ghost" />
        </View>
      </ScrollView>
    </Screen>
  );
}

const make_styles = (t: ThemeTokens) => StyleSheet.create({
  photo: { width: 240, height: 240, borderRadius: radius.md, marginRight: spacing.md },
});
