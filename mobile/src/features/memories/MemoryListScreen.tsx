import React from 'react';
import { FlatList, Image, Pressable, StyleSheet, Text, View } from 'react-native';
import { useQuery } from '@tanstack/react-query';
import { useNavigation } from '@react-navigation/native';
import { memoriesApi, MemoryListItem } from './api';
import { Button, Muted, Screen, Title } from '../../shared/components';
import { radius, spacing, useTheme, ThemeTokens } from '../../shared/theme';

function MemoryCard({ item, onPress }: { item: MemoryListItem; onPress: () => void }) {
  const { t } = useTheme();
  const styles = make_styles(t);
  return (
    <Pressable testID={`memory-${item.memoryId}`} onPress={onPress} style={styles.card}>
      {item.coverUrl ? (
        <Image source={{ uri: item.coverUrl }} style={styles.cover} resizeMode="cover" />
      ) : (
        <View style={[styles.cover, styles.coverEmpty]} />
      )}
      <View style={{ padding: spacing.md, gap: 2 }}>
        <Text style={styles.cardTitle}>{item.title}</Text>
        <Muted>
          {item.occurredOn}
          {item.placeName ? ` · ${item.placeName}` : ''}
          {item.assetCount > 1 ? ` · 사진 ${item.assetCount}장` : ''}
        </Muted>
        {item.caption ? <Muted>{item.caption}</Muted> : null}
      </View>
    </Pressable>
  );
}

/** 월 헤더 라벨: 2026-09 → 2026년 9월 */
function monthLabel(ym: string) {
  const [y, m] = ym.split('-');
  return `${y}년 ${Number(m)}월`;
}

type Row = { kind: 'header'; label: string; key: string } | { kind: 'memory'; item: MemoryListItem };

export function MemoryListScreen() {
  const { t } = useTheme();
  const styles = make_styles(t);
  const navigation = useNavigation<any>();
  const { data, isLoading, refetch } = useQuery({
    queryKey: ['memories'],
    queryFn: memoriesApi.list,
  });
  const [placeFilter, setPlaceFilter] = React.useState<string | null>(null);

  // 장소 필터 칩: 등록된 장소들 (등장 횟수순)
  const placeChips = React.useMemo(() => {
    const counts = new Map<string, number>();
    (data ?? []).forEach((m) => {
      if (m.placeName) counts.set(m.placeName, (counts.get(m.placeName) ?? 0) + 1);
    });
    return [...counts.entries()].sort((a, b) => b[1] - a[1]).map(([name]) => name);
  }, [data]);

  // 월별 그룹 (서버가 최신순으로 주는 것을 그대로 헤더로 구분)
  const rows = React.useMemo<Row[]>(() => {
    const filtered = (data ?? []).filter((m) => !placeFilter || m.placeName === placeFilter);
    const out: Row[] = [];
    let currentMonth = '';
    for (const m of filtered) {
      const ym = m.occurredOn.slice(0, 7);
      if (ym !== currentMonth) {
        currentMonth = ym;
        out.push({ kind: 'header', label: monthLabel(ym), key: `h-${ym}` });
      }
      out.push({ kind: 'memory', item: m });
    }
    return out;
  }, [data, placeFilter]);

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <View style={styles.header}>
        <Title>우리의 추억</Title>
        <View style={{ flexDirection: 'row', gap: spacing.sm }}>
          <Button testID="storyEntry" label="이야기" onPress={() => navigation.navigate('Story')} variant="ghost" />
          <Button testID="mapList" label="장소" onPress={() => navigation.navigate('MapList')} variant="ghost" />
          <Button testID="newMemory" label="+ 새 추억" onPress={() => navigation.navigate('MemoryCreate')} />
        </View>
      </View>

      {placeChips.length > 0 && (
        <View style={styles.chipRow}>
          <Pressable
            testID="placeAll"
            onPress={() => setPlaceFilter(null)}
            style={[styles.chip, !placeFilter && styles.chipActive]}
          >
            <Text style={[styles.chipText, !placeFilter && styles.chipTextActive]}>전체</Text>
          </Pressable>
          {placeChips.map((name) => (
            <Pressable
              key={name}
              testID={`place-${name}`}
              onPress={() => setPlaceFilter(placeFilter === name ? null : name)}
              style={[styles.chip, placeFilter === name && styles.chipActive]}
            >
              <Text style={[styles.chipText, placeFilter === name && styles.chipTextActive]}>📍 {name}</Text>
            </Pressable>
          ))}
        </View>
      )}

      {isLoading ? (
        <Muted>불러오는 중...</Muted>
      ) : !rows.length ? (
        <Muted>아직 추억이 없어요. 첫 추억을 남겨볼까요?</Muted>
      ) : (
        <FlatList
          data={rows}
          keyExtractor={(r) => (r.kind === 'header' ? r.key : String(r.item.memoryId))}
          renderItem={({ item: row }) =>
            row.kind === 'header' ? (
              <Text style={styles.monthHeader}>{row.label}</Text>
            ) : (
              <MemoryCard
                item={row.item}
                onPress={() => navigation.navigate('MemoryDetail', { memoryId: row.item.memoryId })}
              />
            )
          }
          contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}
          onRefresh={refetch}
          refreshing={false}
        />
      )}
    </Screen>
  );
}

const make_styles = (t: ThemeTokens) => StyleSheet.create({
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: spacing.lg,
  },
  card: {
    backgroundColor: t.surface,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: t.border,
    overflow: 'hidden',
  },
  cover: { width: '100%', height: 180 },
  coverEmpty: { backgroundColor: t.border },
  cardTitle: { fontSize: 17, fontWeight: '700', color: t.textPrimary },
  chipRow: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm, marginBottom: spacing.md },
  chip: {
    borderWidth: 1,
    borderColor: t.border,
    borderRadius: radius.pill,
    paddingVertical: 6,
    paddingHorizontal: 12,
    backgroundColor: t.surface,
  },
  chipActive: { backgroundColor: t.primary, borderColor: t.primary },
  chipText: { fontSize: 13, color: t.textSecondary },
  chipTextActive: { color: t.onPrimary, fontWeight: '700' },
  monthHeader: { fontSize: 15, fontWeight: '800', color: t.textSecondary, marginTop: spacing.sm },
});
