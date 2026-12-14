import React, { useState } from 'react';
import { FlatList, Image, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useQuery } from '@tanstack/react-query';
import { useNavigation } from '@react-navigation/native';
import { archiveApi, ArchiveMemoryItem } from './api';
import { Button, Card, Muted, Screen, Title } from '../../shared/components';
import { radius, spacing, useTheme, ThemeTokens } from '../../shared/theme';

/** 지난 기록 (스펙 화면 24): 종료된 관계의 읽기 전용 Archive. */
export function ArchiveScreen() {
  const { t } = useTheme();
  const styles = make_styles(t);
  const navigation = useNavigation<any>();
  const { data: archives, isLoading } = useQuery({ queryKey: ['archives'], queryFn: archiveApi.list });
  const [openArchiveId, setOpenArchiveId] = useState<number | null>(null);
  const [openMemoryId, setOpenMemoryId] = useState<number | null>(null);

  const { data: detail } = useQuery({
    queryKey: ['archive', openArchiveId],
    queryFn: () => archiveApi.detail(openArchiveId!),
    enabled: openArchiveId != null,
  });
  const { data: memory } = useQuery({
    queryKey: ['archiveMemory', openArchiveId, openMemoryId],
    queryFn: () => archiveApi.memoryDetail(openArchiveId!, openMemoryId!),
    enabled: openArchiveId != null && openMemoryId != null,
  });

  // 3단계 drill-down: 목록 → 상세 → 추억
  if (openArchiveId != null && openMemoryId != null) {
    return (
      <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
        {!memory ? (
          <Muted>불러오는 중...</Muted>
        ) : (
          <ScrollView contentContainerStyle={{ gap: spacing.md }}>
            <Title>{memory.title}</Title>
            <Muted>{memory.occurredOn}</Muted>
            {memory.caption ? <Muted>{memory.caption}</Muted> : null}
            {memory.photoUrls.length > 0 && (
              <ScrollView horizontal showsHorizontalScrollIndicator={false}>
                {memory.photoUrls.map((url, i) => (
                  <Image key={i} source={{ uri: url }} style={styles.photo} />
                ))}
              </ScrollView>
            )}
            {memory.myNote ? (
              <Card>
                <Muted>나만 보는 메모</Muted>
                <Text style={styles.note}>{memory.myNote}</Text>
              </Card>
            ) : null}
            <Button label="뒤로" onPress={() => setOpenMemoryId(null)} variant="ghost" />
          </ScrollView>
        )}
      </Screen>
    );
  }

  if (openArchiveId != null) {
    return (
      <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
        <Title>{detail?.title ?? '지난 기록'}</Title>
        {detail?.startedOn ? <Muted>{detail.startedOn}부터 함께한 기록 · 읽기 전용</Muted> : null}
        <FlatList
          data={detail?.memories ?? []}
          keyExtractor={(m: ArchiveMemoryItem) => String(m.memoryId)}
          contentContainerStyle={{ gap: spacing.md, paddingVertical: spacing.lg }}
          renderItem={({ item }) => (
            <Pressable testID={`archiveMemory-${item.memoryId}`} onPress={() => setOpenMemoryId(item.memoryId)}>
              <Card>
                <Text style={styles.memoryTitle}>{item.title}</Text>
                <Muted>
                  {item.occurredOn}
                  {item.placeName ? ` · 📍 ${item.placeName}` : ''}
                  {item.assetCount > 0 ? ` · 사진 ${item.assetCount}장` : ''}
                </Muted>
              </Card>
            </Pressable>
          )}
          ListEmptyComponent={<Muted>기록이 없어요.</Muted>}
        />
        <Button label="뒤로" onPress={() => setOpenArchiveId(null)} variant="ghost" />
      </Screen>
    );
  }

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <Title>지난 기록</Title>
      {isLoading ? (
        <Muted>불러오는 중...</Muted>
      ) : !archives?.length ? (
        <Muted>보관된 기록이 없어요.</Muted>
      ) : (
        <FlatList
          data={archives}
          keyExtractor={(a) => String(a.archiveId)}
          contentContainerStyle={{ gap: spacing.md, paddingVertical: spacing.lg }}
          renderItem={({ item }) => (
            <Pressable testID={`archive-${item.archiveId}`} onPress={() => setOpenArchiveId(item.archiveId)}>
              <Card>
                <Text style={styles.memoryTitle}>{item.title}</Text>
                <Muted>추억 {item.memoryCount}개 · {item.endedAt.slice(0, 10)} 종료</Muted>
              </Card>
            </Pressable>
          )}
        />
      )}
      <Button label="닫기" onPress={() => navigation.goBack()} variant="ghost" />
    </Screen>
  );
}

const make_styles = (t: ThemeTokens) => StyleSheet.create({
  photo: { width: 220, height: 220, borderRadius: radius.md, marginRight: spacing.md },
  memoryTitle: { fontSize: 17, fontWeight: '700', color: t.textPrimary },
  note: { fontSize: 15, color: t.textPrimary, lineHeight: 22 },
});
