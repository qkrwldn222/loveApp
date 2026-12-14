import { api } from '../../shared/api/client';

export interface MemoryListItem {
  memoryId: number;
  title: string;
  occurredOn: string;
  caption: string | null;
  assetCount: number;
  placeName: string | null;
  coverUrl: string | null;
}

export interface MemoryDetail {
  memoryId: number;
  title: string;
  occurredOn: string;
  caption: string | null;
  assets: { assetId: number; sequence: number; url: string }[];
  places: string[];
  /** 본인 개인 메모 — 상대에게는 어떤 API로도 전달되지 않는다. */
  myNote: string | null;
}

export interface StoryView {
  timeline: MemoryListItem[];
  dailyPhotos: { photoOn: string; assetId: number; memoryId: number | null; url: string }[];
}

export interface MapPlaceItem {
  placeId: number;
  name: string;
  memoryCount: number;
  lastVisitedOn: string;
  lat: number | null;
  lng: number | null;
  categoryLabel: string | null;
}

export const memoriesApi = {
  list: () => api.get<MemoryListItem[]>('/api/v1/couples/current/memories'),
  detail: (id: number) => api.get<MemoryDetail>(`/api/v1/couples/current/memories/${id}`),
  story: () => api.get<StoryView>('/api/v1/couples/current/story'),
  map: () => api.get<MapPlaceItem[]>('/api/v1/couples/current/map'),

  saveMyNote: (memoryId: number, body: string) =>
    api.put<void>(`/api/v1/couples/current/memories/${memoryId}/my-note`, { body }),

  remove: (memoryId: number) => api.delete<void>(`/api/v1/couples/current/memories/${memoryId}`),

  create: (body: {
    title: string;
    occurredOn: string;
    caption?: string;
    assetIds: number[];
    placeNames?: string[];
    dailyPhotoAssetId?: number;
    places?: {
      name: string;
      lat: number | null;
      lng: number | null;
      provider: string;
      providerPlaceId: string;
      categoryLabel: string | null;
      dateCategory: string | null;
    }[];
    eventId?: number;
    myRating?: number;
  }) => api.post<{ memoryId: number }>('/api/v1/couples/current/memories', body),

  rate: (memoryId: number, rating: number) =>
    api.put<void>(`/api/v1/couples/current/memories/${memoryId}/my-rating`, { rating }),
};

/**
 * 사진 업로드 3단계: 예약(intent) → presigned PUT → 확정(complete).
 * 서버가 magic bytes·크기·quota를 재검증한다 (TESTING.md / 스펙 22.2).
 */
export async function uploadPhoto(uri: string, contentType: string): Promise<number> {
  const blob = await (await fetch(uri)).blob();

  const intent = await api.post<{ intentId: number; uploadUrl: string }>(
    '/api/v1/couples/current/upload-intents',
    { contentType, expectedBytes: blob.size },
  );

  const putRes = await fetch(intent.uploadUrl, {
    method: 'PUT',
    body: blob,
    headers: { 'Content-Type': contentType },
  });
  if (!putRes.ok) throw new Error('사진 전송에 실패했어요');

  const complete = await api.post<{ assetId: number }>(
    `/api/v1/upload-intents/${intent.intentId}/complete`,
  );
  return complete.assetId;
}
