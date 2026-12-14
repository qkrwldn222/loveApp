import React, { useState } from 'react';
import { FlatList, Image, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigation } from '@react-navigation/native';
import { memoriesApi } from '../memories/api';
import { filmsApi } from '../films/api';
import { Button, ErrorText, Muted, Screen, Title } from '../../shared/components';
import { radius, spacing, useTheme, ThemeTokens } from '../../shared/theme';

/** OUR FILM 진입부 (스펙 화면 31 축소판): 만들기 + 프로젝트 목록. */
function FilmSection() {
  const { t } = useTheme();
  const filmStyles = make_filmStyles(t);
  const navigation = useNavigation<any>();
  const queryClient = useQueryClient();
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { data: films } = useQuery({ queryKey: ['films'], queryFn: filmsApi.list });

  const createFilm = async () => {
    setCreating(true);
    setError(null);
    try {
      const result = await filmsApi.create();
      await queryClient.invalidateQueries({ queryKey: ['films'] });
      navigation.navigate('FilmPlayer', { projectId: result.projectId });
    } catch (e) {
      setError(e instanceof Error ? e.message : '영상 생성에 실패했어요.');
    } finally {
      setCreating(false);
    }
  };

  return (
    <View style={{ gap: spacing.sm, marginVertical: spacing.md }}>
      <Button testID="createFilm" label="▶ 우리 영상 만들기" onPress={createFilm} loading={creating} />
      <ErrorText message={error} />
      {films?.map((f) => (
        <Pressable
          key={f.projectId}
          testID={`film-${f.projectId}`}
          onPress={() => navigation.navigate('FilmPlayer', { projectId: f.projectId })}
        >
          <Text style={filmStyles.item}>🎞 {f.title}</Text>
        </Pressable>
      ))}
    </View>
  );
}

const make_filmStyles = (t: ThemeTokens) => StyleSheet.create({
  item: { fontSize: 15, color: t.primary, paddingVertical: 4 },
});

/** OUR STORY v0: 오늘의 한 장 스트립 + 날짜순 타임라인 (스펙 4.10). */
export function StoryScreen() {
  const { t } = useTheme();
  const styles = make_styles(t);
  const { data, isLoading } = useQuery({
    queryKey: ['story'],
    queryFn: memoriesApi.story,
  });

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <Title>우리의 이야기</Title>
      <FilmSection />

      {isLoading ? (
        <Muted>불러오는 중...</Muted>
      ) : (
        <FlatList
          data={data?.timeline ?? []}
          keyExtractor={(m) => String(m.memoryId)}
          ListHeaderComponent={
            data?.dailyPhotos?.length ? (
              <View style={{ marginVertical: spacing.md }}>
                <Muted>오늘의 한 장</Muted>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ marginTop: spacing.sm }}>
                  {data.dailyPhotos.map((d) => (
                    <View key={d.photoOn} style={styles.dailyItem}>
                      <Image source={{ uri: d.url }} style={styles.dailyPhoto} />
                      <Muted>{d.photoOn.slice(5)}</Muted>
                    </View>
                  ))}
                </ScrollView>
              </View>
            ) : (
              <View style={{ marginVertical: spacing.md }} />
            )
          }
          renderItem={({ item }) => (
            <View style={styles.timelineRow}>
              <View style={styles.timelineDot} />
              <View style={styles.timelineCard}>
                <Muted>{item.occurredOn}</Muted>
                <Text style={styles.timelineTitle}>{item.title}</Text>
                {item.placeName ? <Muted>📍 {item.placeName}</Muted> : null}
              </View>
            </View>
          )}
          contentContainerStyle={{ paddingBottom: spacing.xl }}
          ListEmptyComponent={<Muted>추억이 쌓이면 이야기가 시작돼요.</Muted>}
        />
      )}
    </Screen>
  );
}

const make_styles = (t: ThemeTokens) => StyleSheet.create({
  dailyItem: { marginRight: spacing.md, alignItems: 'center', gap: 4 },
  dailyPhoto: { width: 84, height: 84, borderRadius: radius.md },
  timelineRow: { flexDirection: 'row', gap: spacing.md, marginBottom: spacing.md },
  timelineDot: {
    width: 10,
    height: 10,
    borderRadius: 5,
    backgroundColor: t.primary,
    marginTop: 6,
  },
  timelineCard: { flex: 1, gap: 2 },
  timelineTitle: { fontSize: 16, fontWeight: '600', color: t.textPrimary },
});
