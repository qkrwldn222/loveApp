import React, { useMemo } from 'react';
import { FlatList, Image, StyleSheet, Text, View } from 'react-native';
import { useQuery } from '@tanstack/react-query';
import { useNavigation } from '@react-navigation/native';
import { memoriesApi, MapPlaceItem } from '../memories/api';
import { Button, Card, Muted, Screen, Title } from '../../shared/components';
import { radius, spacing, typography, useTheme, ThemeTokens } from '../../shared/theme';

const TILE = 256;

/** slippy map 수식: 위경도 → zoom 타일/픽셀 좌표. */
function lngToX(lng: number, z: number) {
  return ((lng + 180) / 360) * Math.pow(2, z);
}
function latToY(lat: number, z: number) {
  const rad = (lat * Math.PI) / 180;
  return ((1 - Math.log(Math.tan(rad) + 1 / Math.cos(rad)) / Math.PI) / 2) * Math.pow(2, z);
}

/**
 * 우리의 장소 실지도 (스펙 4.9).
 * OpenStreetMap 타일 위에 방문 핀을 올린다 — 네이티브 빌드에서는 카카오/네이버 지도
 * SDK adapter로 교체하며, 이 구현이 웹 폴백으로 유지된다.
 */
function RealMap({ places }: { places: MapPlaceItem[] }) {
  const { t } = useTheme();
  const located = places.filter((p) => p.lat != null && p.lng != null);

  const view = useMemo(() => {
    if (located.length === 0) return null;
    const lats = located.map((p) => p.lat!);
    const lngs = located.map((p) => p.lng!);
    const cLat = (Math.min(...lats) + Math.max(...lats)) / 2;
    const cLng = (Math.min(...lngs) + Math.max(...lngs)) / 2;
    // 퍼짐 정도에 따라 줌 선택 (동네 수준 ~ 도시 수준)
    const span = Math.max(Math.max(...lats) - Math.min(...lats), Math.max(...lngs) - Math.min(...lngs));
    const z = span < 0.01 ? 15 : span < 0.05 ? 13 : span < 0.2 ? 11 : 10;
    return { cLat, cLng, z };
  }, [located]);

  if (!view || located.length === 0) return null;

  const H = 220;
  const W_PX = 440;   // 렌더 기준 폭 (컨테이너가 넘치면 중앙 crop)
  const cx = lngToX(view.cLng, view.z) * TILE;
  const cy = latToY(view.cLat, view.z) * TILE;
  const originX = cx - W_PX / 2;
  const originY = cy - H / 2;
  const tx0 = Math.floor(originX / TILE);
  const ty0 = Math.floor(originY / TILE);
  const tiles: { x: number; y: number; left: number; top: number }[] = [];
  for (let x = tx0; x * TILE < originX + W_PX; x++) {
    for (let y = ty0; y * TILE < originY + H; y++) {
      tiles.push({ x, y, left: x * TILE - originX, top: y * TILE - originY });
    }
  }

  return (
    <View
      style={{
        height: H,
        borderRadius: radius.card,
        backgroundColor: t.surfaceMuted,
        borderWidth: 1,
        borderColor: t.border,
        overflow: 'hidden',
      }}
      accessibilityLabel="우리가 갔던 장소 지도"
    >
      {tiles.map((tile) => (
        <Image
          key={`${tile.x}-${tile.y}`}
          source={{ uri: `https://tile.openstreetmap.org/${view.z}/${tile.x}/${tile.y}.png` }}
          style={{ position: 'absolute', left: tile.left, top: tile.top, width: TILE, height: TILE }}
        />
      ))}
      {located.map((p) => {
        const left = lngToX(p.lng!, view.z) * TILE - originX;
        const top = latToY(p.lat!, view.z) * TILE - originY;
        return (
          <View
            key={p.placeId}
            style={{ position: 'absolute', left: left - 45, top: top - 26, width: 90, alignItems: 'center' }}
          >
            <Text style={{ fontSize: 18 }}>📍</Text>
            <Text
              numberOfLines={1}
              style={[
                typography.caption,
                {
                  color: t.textPrimary,
                  fontWeight: '700',
                  backgroundColor: t.surface,
                  paddingHorizontal: 6,
                  borderRadius: radius.pill,
                  overflow: 'hidden',
                },
              ]}
            >
              {p.name}
              {p.memoryCount > 1 ? ` ×${p.memoryCount}` : ''}
            </Text>
          </View>
        );
      })}
      <Text
        style={[
          typography.caption,
          {
            position: 'absolute',
            right: 6,
            bottom: 4,
            fontSize: 9,
            color: t.textSecondary,
            backgroundColor: t.surface,
            paddingHorizontal: 4,
            borderRadius: 4,
            overflow: 'hidden',
          },
        ]}
      >
        © OpenStreetMap
      </Text>
    </View>
  );
}

export function MapListScreen() {
  const { t } = useTheme();
  const styles = make_styles(t);
  const navigation = useNavigation<any>();
  const { data, isLoading } = useQuery({
    queryKey: ['map'],
    queryFn: memoriesApi.map,
  });

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <Title>우리의 장소</Title>
      {isLoading ? (
        <Muted>불러오는 중...</Muted>
      ) : !data?.length ? (
        <Muted>장소가 기록된 추억이 아직 없어요.</Muted>
      ) : (
        <FlatList
          data={data}
          keyExtractor={(p) => String(p.placeId)}
          ListHeaderComponent={
            <View style={{ marginBottom: spacing.md }}>
              <RealMap places={data} />
            </View>
          }
          contentContainerStyle={{ gap: spacing.md, paddingVertical: spacing.lg }}
          renderItem={({ item }) => (
            <Card>
              <View style={styles.row}>
                <Text style={styles.name}>📍 {item.name}</Text>
                <Text style={styles.count}>{item.memoryCount}번</Text>
              </View>
              <Muted>
                마지막 방문 {item.lastVisitedOn}
                {item.categoryLabel ? ` · ${item.categoryLabel}` : ''}
              </Muted>
            </Card>
          )}
        />
      )}
      <Button label="닫기" onPress={() => navigation.goBack()} variant="ghost" />
    </Screen>
  );
}

const make_styles = (t: ThemeTokens) =>
  StyleSheet.create({
    row: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
    name: { fontSize: 17, fontWeight: '700', color: t.textPrimary },
    count: { fontSize: 15, fontWeight: '600', color: t.primary },
  });
