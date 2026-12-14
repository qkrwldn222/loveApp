import { Platform } from 'react-native';
import { api } from '../api/client';

/**
 * 푸시 토큰 등록 platform adapter (TESTING.md L3).
 * - web: no-op (Expo Web은 배포하지 않는 로컬 검증 타깃)
 * - native: Expo push token을 받아 서버에 등록 — 서버는 Expo Push API로 발송한다.
 * 권한 거부/에뮬레이터 미지원은 조용히 넘어간다 (알림은 부가 기능, 앱 흐름을 막지 않는다).
 */
export async function registerPushToken(): Promise<void> {
  if (Platform.OS === 'web') return;
  try {
    const Notifications = await import('expo-notifications');
    const Device = await import('expo-device');
    if (!Device.isDevice) return; // 시뮬레이터는 푸시 토큰 발급 불가

    const { status } = await Notifications.getPermissionsAsync();
    let granted = status === 'granted';
    if (!granted) {
      const req = await Notifications.requestPermissionsAsync();
      granted = req.status === 'granted';
    }
    if (!granted) return;

    const token = (await Notifications.getExpoPushTokenAsync()).data;
    await api.post<void>('/api/v1/me/push-tokens', {
      token,
      platform: Platform.OS === 'ios' ? 'IOS' : 'ANDROID',
    });
  } catch {
    // 네트워크/모듈 문제로 등록 실패해도 앱 사용에는 지장 없음
  }
}
