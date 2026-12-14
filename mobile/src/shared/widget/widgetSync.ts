import { Platform } from 'react-native';
import type { CurrentCouple } from '../../features/couple-home/api';

/**
 * 홈 위젯 데이터 동기화 platform adapter (TESTING.md L3).
 * - web/미지원 환경: no-op
 * - iOS: App Group UserDefaults에 D-day 재료를 쓰고 위젯 타임라인을 리로드한다.
 * 위젯에는 이름·날짜만 — 사진·개인 답변 같은 민감 데이터는 넣지 않는다.
 */
export async function syncWidget(couple: CurrentCouple): Promise<void> {
  if (Platform.OS !== 'ios') return;
  try {
    const { ExtensionStorage } = await import('@bacons/apple-targets');
    const storage = new ExtensionStorage('group.com.loveapp.couple');
    storage.set('coupleName', couple.name ?? `${couple.myDisplayName} ❤ ${couple.partnerDisplayName}`);
    storage.set('startedOn', couple.startedOn);
    storage.set('anniversaryTitle', couple.nextAnniversary?.title ?? undefined);
    storage.set('anniversaryDate', couple.nextAnniversary?.date ?? undefined);
    ExtensionStorage.reloadWidget();
  } catch {
    // 위젯 미설치/모듈 부재는 앱 흐름에 영향 없음
  }
}
