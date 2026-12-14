import { Platform } from 'react-native';
import Constants from 'expo-constants';
import { tokenStorage } from '../storage/tokenStorage';

/**
 * API base URL.
 * - web/시뮬레이터: localhost
 * - 실기기(Expo Go/Dev Build): Metro를 서빙하는 맥의 IP를 hostUri에서 자동으로 얻는다.
 *   → 같은 Wi-Fi면 아이폰에서 별도 설정 없이 로컬 서버(8090)에 붙는다.
 */
const devHost = Constants.expoConfig?.hostUri?.split(':')[0];
const BASE_URL = Platform.select({
  web: 'http://localhost:8090',
  default: devHost ? `http://${devHost}:8090` : 'http://localhost:8090',
});

export class ApiError extends Error {
  constructor(
    public status: number,
    public code: string,
    message: string,
  ) {
    super(message);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = await tokenStorage.get();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string>),
  };
  if (token) headers.Authorization = `Bearer ${token}`;

  const res = await fetch(`${BASE_URL}${path}`, { ...options, headers });
  if (res.status === 204) return undefined as T;

  const body = await res.json().catch(() => null);
  if (!res.ok) {
    throw new ApiError(res.status, body?.code ?? 'UNKNOWN', body?.message ?? 'request failed');
  }
  return body as T;
}

export const api = {
  get: <T>(path: string) => request<T>(path),
  post: <T>(path: string, data?: unknown) =>
    request<T>(path, { method: 'POST', body: data ? JSON.stringify(data) : undefined }),
  put: <T>(path: string, data?: unknown) =>
    request<T>(path, { method: 'PUT', body: data ? JSON.stringify(data) : undefined }),
  patch: <T>(path: string, data?: unknown) =>
    request<T>(path, { method: 'PATCH', body: data ? JSON.stringify(data) : undefined }),
  delete: <T>(path: string) => request<T>(path, { method: 'DELETE' }),
};
