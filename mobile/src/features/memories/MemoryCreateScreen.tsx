import React, { useState } from 'react';
import { Image, Pressable, ScrollView, Switch, Text, View } from 'react-native';
import * as ImagePicker from 'expo-image-picker';
import { useQueryClient } from '@tanstack/react-query';
import { useNavigation, useRoute } from '@react-navigation/native';
import { memoriesApi, uploadPhoto } from './api';
import { placesApi, PlaceResult } from '../couple-home/api';
import { Button, Card, ErrorText, Input, Muted, Screen, Title } from '../../shared/components';
import { radius, spacing, typography, useTheme } from '../../shared/theme';

interface Picked {
  uri: string;
  contentType: string;
}

/** 하트 1~5 평가 — 비공개, 다음 추천에 반영된다. */
function HeartRating({ value, onChange }: { value: number; onChange: (v: number) => void }) {
  return (
    <View style={{ flexDirection: 'row', gap: spacing.sm }}>
      {[1, 2, 3, 4, 5].map((n) => (
        <Pressable key={n} testID={`heart-${n}`} onPress={() => onChange(n === value ? 0 : n)}>
          <Text style={{ fontSize: 28 }}>{n <= value ? '💖' : '🤍'}</Text>
        </Pressable>
      ))}
    </View>
  );
}

/**
 * 추억 남기기 (스펙 화면 18).
 * 캘린더 약속에서 오면 제목·날짜가 미리 채워지고, 저장 시 약속과 연결된다.
 */
export function MemoryCreateScreen() {
  const { t } = useTheme();
  const navigation = useNavigation<any>();
  const route = useRoute<any>();
  const queryClient = useQueryClient();

  const prefill = route.params ?? {};
  const eventId: number | undefined = prefill.eventId;

  const [title, setTitle] = useState<string>(prefill.title ?? '');
  const [occurredOn, setOccurredOn] = useState<string>(
    prefill.occurredOn ?? new Date().toISOString().slice(0, 10),
  );
  const [caption, setCaption] = useState('');
  const [photos, setPhotos] = useState<Picked[]>([]);
  const [asDailyPhoto, setAsDailyPhoto] = useState(false);
  const [rating, setRating] = useState(0);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // 장소 검색
  const [placeQuery, setPlaceQuery] = useState('');
  const [searching, setSearching] = useState(false);
  const [searchEnabled, setSearchEnabled] = useState(true);
  const [results, setResults] = useState<PlaceResult[]>([]);
  const [pickedPlaces, setPickedPlaces] = useState<PlaceResult[]>([]);

  const addManualPlace = () => {
    const name = placeQuery.trim();
    if (!name) return;
    setPickedPlaces((prev) => [
      ...prev,
      {
        provider: 'MANUAL',
        providerPlaceId: `manual-${Date.now()}`,
        name,
        address: '',
        lat: null,
        lng: null,
        categoryLabel: null,
        dateCategory: null,
      },
    ]);
    setPlaceQuery('');
    setResults([]);
  };

  const searchPlaces = async () => {
    if (!placeQuery.trim()) return;
    setSearching(true);
    try {
      const res = await placesApi.search(placeQuery.trim());
      setSearchEnabled(res.enabled);
      setResults(res.items);
      if (!res.enabled) addManualPlace();   // 검색이 꺼져 있으면 수기 장소로 저장
    } finally {
      setSearching(false);
    }
  };

  const pickPlace = (p: PlaceResult) => {
    setPickedPlaces((prev) =>
      prev.some((x) => x.providerPlaceId === p.providerPlaceId) ? prev : [...prev, p],
    );
    setResults([]);
    setPlaceQuery('');
  };

  const pickPhotos = async () => {
    const result = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ['images'],
      allowsMultipleSelection: true,
      selectionLimit: 10,
      quality: 0.9,
    });
    if (result.canceled) return;
    setPhotos(result.assets.map((a) => ({ uri: a.uri, contentType: a.mimeType ?? 'image/jpeg' })));
  };

  const save = async () => {
    if (!title.trim()) {
      setError('제목을 입력해주세요.');
      return;
    }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(occurredOn)) {
      setError('날짜를 YYYY-MM-DD 형식으로 입력해주세요.');
      return;
    }
    setSaving(true);
    setError(null);
    try {
      const assetIds: number[] = [];
      for (const p of photos) {
        assetIds.push(await uploadPhoto(p.uri, p.contentType));
      }
      await memoriesApi.create({
        title: title.trim(),
        occurredOn,
        caption: caption.trim() || undefined,
        assetIds,
        dailyPhotoAssetId: asDailyPhoto && assetIds.length ? assetIds[0] : undefined,
        places: pickedPlaces.length
          ? pickedPlaces.map((p) => ({
              name: p.name,
              lat: p.lat,
              lng: p.lng,
              provider: p.provider,
              providerPlaceId: p.providerPlaceId,
              categoryLabel: p.categoryLabel,
              dateCategory: p.dateCategory,
            }))
          : undefined,
        eventId,
        myRating: rating > 0 ? rating : undefined,
      });
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['memories'] }),
        queryClient.invalidateQueries({ queryKey: ['story'] }),
        queryClient.invalidateQueries({ queryKey: ['glance'] }),
      ]);
      navigation.goBack();
    } catch (e) {
      setError(e instanceof Error ? e.message : '저장에 실패했어요.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Screen style={{ justifyContent: 'flex-start', paddingTop: spacing.xl }}>
      <ScrollView contentContainerStyle={{ gap: spacing.md, paddingBottom: spacing.xl }}>
        <Title>{eventId ? '그날의 추억 남기기' : '새 추억'}</Title>
        {eventId ? <Muted>약속 「{prefill.title}」이 이 추억으로 이어져요.</Muted> : null}
        <Card>
          <Input testID="memoryTitle" placeholder="제목" value={title} onChangeText={setTitle} />
          <Input testID="memoryDate" placeholder="YYYY-MM-DD" value={occurredOn} onChangeText={setOccurredOn} />
          <Input
            testID="memoryCaption"
            placeholder="함께 남길 한 줄 (선택)"
            value={caption}
            onChangeText={setCaption}
          />

          {/* 장소 검색 */}
          <Muted>어디에 다녀왔나요?</Muted>
          <View style={{ flexDirection: 'row', gap: spacing.sm }}>
            <Input
              testID="placeQuery"
              placeholder="장소 검색 (예: 성수 카페)"
              value={placeQuery}
              onChangeText={setPlaceQuery}
              style={{ flex: 1 }}
              onSubmitEditing={searchPlaces}
            />
            <Button testID="searchPlace" label="검색" onPress={searchPlaces} loading={searching} variant="ghost" />
          </View>
          {!searchEnabled && <Muted>장소 검색이 꺼져 있어 입력한 이름 그대로 담았어요.</Muted>}
          {results.map((r) => (
            <Pressable
              key={r.providerPlaceId}
              testID={`place-${r.providerPlaceId}`}
              onPress={() => pickPlace(r)}
              style={{
                padding: spacing.smd,
                borderWidth: 1,
                borderColor: t.border,
                borderRadius: radius.control,
                backgroundColor: t.surface,
              }}
            >
              <Text style={[typography.body, { color: t.textPrimary, fontWeight: '600' }]}>📍 {r.name}</Text>
              <Muted>
                {r.address}
                {r.categoryLabel ? ` · ${r.categoryLabel}` : ''}
              </Muted>
            </Pressable>
          ))}
          {pickedPlaces.length > 0 && (
            <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm }}>
              {pickedPlaces.map((p, i) => (
                <Pressable
                  key={i}
                  onPress={() => setPickedPlaces((prev) => prev.filter((_, idx) => idx !== i))}
                  style={{
                    backgroundColor: t.accentSoft,
                    borderRadius: radius.pill,
                    paddingVertical: 6,
                    paddingHorizontal: 12,
                  }}
                >
                  <Text style={[typography.caption, { color: t.textPrimary }]}>📍 {p.name} ✕</Text>
                </Pressable>
              ))}
            </View>
          )}

          <Button
            testID="pickPhotos"
            label={photos.length ? `사진 ${photos.length}장 선택됨 · 다시 선택` : '사진 담기'}
            onPress={pickPhotos}
            variant="ghost"
          />
          {photos.length > 0 && (
            <>
              <View style={{ flexDirection: 'row', gap: spacing.sm }}>
                {photos.slice(0, 5).map((p, i) => (
                  <Image
                    key={i}
                    source={{ uri: p.uri }}
                    style={{ width: 56, height: 56, borderRadius: radius.sm }}
                  />
                ))}
              </View>
              <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
                <Muted>첫 사진을 오늘의 한 장으로</Muted>
                <Switch value={asDailyPhoto} onValueChange={setAsDailyPhoto} trackColor={{ true: t.primary }} />
              </View>
            </>
          )}

          {/* 개인 평가 */}
          <Muted>이곳, 나에겐 어땠나요? (나만 보여요 · 다음 추천에 반영) 🔒</Muted>
          <HeartRating value={rating} onChange={setRating} />

          <ErrorText message={error} />
          <Button testID="saveMemory" label="추억 저장하기" onPress={save} loading={saving} />
          <Button label="취소" onPress={() => navigation.goBack()} variant="ghost" />
        </Card>
      </ScrollView>
    </Screen>
  );
}
