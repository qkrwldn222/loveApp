import React, { useEffect, useRef, useState } from 'react';
import { Animated, Pressable, StyleSheet, Text, View } from 'react-native';
import { useQuery } from '@tanstack/react-query';
import { useNavigation, useRoute } from '@react-navigation/native';
import { filmsApi } from './api';
import { Muted, Screen } from '../../shared/components';
import { MEDIA_DARK, spacing, useTheme } from '../../shared/theme';

/**
 * OUR FILM 1단계 (스펙 28, 4.10): EDL을 앱에서 직접 재생한다. MP4 없음.
 * 사진 움직임은 미세 확대, 전환은 페이드로 제한한다 (스펙 29.1).
 */
export function FilmPlayerScreen() {
  const { t } = useTheme();
  const navigation = useNavigation<any>();
  const route = useRoute<any>();
  const projectId: number = route.params.projectId;

  const { data: film, isLoading, error } = useQuery({
    queryKey: ['film', projectId],
    queryFn: () => filmsApi.detail(projectId),
  });

  const [index, setIndex] = useState(0);
  const [playing, setPlaying] = useState(true);
  const opacity = useRef(new Animated.Value(0)).current;
  const scale = useRef(new Animated.Value(1)).current;

  const sceneMs = film?.sceneDurationMs ?? 3000;

  // 장면 재생: 페이드인 → 미세 확대 → 다음 장면
  useEffect(() => {
    if (!film || !playing) return;
    opacity.setValue(0);
    scale.setValue(1);
    Animated.parallel([
      Animated.timing(opacity, { toValue: 1, duration: 600, useNativeDriver: true }),
      Animated.timing(scale, { toValue: 1.06, duration: sceneMs, useNativeDriver: true }),
    ]).start();

    const timer = setTimeout(() => {
      setIndex((i) => (i + 1 < film.scenes.length ? i + 1 : i));
      if (index + 1 >= film.scenes.length) setPlaying(false);
    }, sceneMs);
    return () => clearTimeout(timer);
  }, [film, index, playing, sceneMs, opacity, scale]);

  if (isLoading) {
    return (
      <Screen>
        <Muted>영상을 준비하는 중...</Muted>
      </Screen>
    );
  }
  if (error || !film) {
    return (
      <Screen>
        <Muted>영상을 불러오지 못했어요. 빠진 사진이 있는지 확인해주세요.</Muted>
        <Pressable onPress={() => navigation.goBack()}>
          <Text style={[styles.close, { color: t.primary }]}>닫기</Text>
        </Pressable>
      </Screen>
    );
  }

  const scene = film.scenes[index];
  const finished = !playing && index + 1 >= film.scenes.length;

  return (
    <View style={styles.stage}>
      <Animated.Image
        source={{ uri: scene.url }}
        style={[styles.photo, { opacity, transform: [{ scale }] }]}
        resizeMode="contain"
      />
      <View style={styles.captionBox}>
        <Text style={styles.caption}>{scene.caption}</Text>
        <Text style={styles.captionSub}>{scene.captionSub}</Text>
      </View>

      <View style={styles.controls}>
        <Text style={styles.progress}>
          {index + 1} / {film.scenes.length}
        </Text>
        {finished ? (
          <Pressable
            testID="replay"
            onPress={() => {
              setIndex(0);
              setPlaying(true);
            }}
          >
            <Text style={styles.controlText}>⟲ 다시 보기</Text>
          </Pressable>
        ) : (
          <Pressable testID="pause" onPress={() => setPlaying((p) => !p)}>
            <Text style={styles.controlText}>{playing ? '⏸ 일시정지' : '▶ 재생'}</Text>
          </Pressable>
        )}
        <Pressable testID="closeFilm" onPress={() => navigation.goBack()}>
          <Text style={styles.controlText}>✕ 닫기</Text>
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  stage: { flex: 1, backgroundColor: MEDIA_DARK.background, justifyContent: 'center' },
  photo: { width: '100%', height: '70%' },
  captionBox: { position: 'absolute', bottom: 110, width: '100%', alignItems: 'center', gap: 4 },
  caption: { color: MEDIA_DARK.text, fontSize: 22, fontWeight: '700' },
  captionSub: { color: MEDIA_DARK.textMuted, fontSize: 14 },
  controls: {
    position: 'absolute',
    bottom: spacing.xl,
    width: '100%',
    flexDirection: 'row',
    justifyContent: 'space-evenly',
    alignItems: 'center',
  },
  progress: { color: MEDIA_DARK.textMuted, fontSize: 14 },
  controlText: { color: MEDIA_DARK.text, fontSize: 16 },
  close: { fontSize: 16, marginTop: spacing.md },
});
