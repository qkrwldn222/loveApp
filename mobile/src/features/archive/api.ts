import { api } from '../../shared/api/client';

export interface ArchiveListItem {
  archiveId: number;
  title: string;
  startedOn: string | null;
  endedAt: string;
  memoryCount: number;
}

export interface ArchiveMemoryItem {
  memoryId: number;
  title: string;
  occurredOn: string;
  caption: string | null;
  placeName: string | null;
  assetCount: number;
}

export interface ArchiveDetail {
  archiveId: number;
  title: string;
  startedOn: string | null;
  endedAt: string;
  memories: ArchiveMemoryItem[];
}

export interface ArchiveMemoryDetail {
  memoryId: number;
  title: string;
  occurredOn: string;
  caption: string | null;
  photoUrls: string[];
  myNote: string | null;
}

export const archiveApi = {
  disconnect: (blockPartner: boolean) =>
    api.post<{ myArchiveId: number }>('/api/v1/couples/current/disconnect', { blockPartner }),
  list: () => api.get<ArchiveListItem[]>('/api/v1/me/archives'),
  detail: (id: number) => api.get<ArchiveDetail>(`/api/v1/me/archives/${id}`),
  memoryDetail: (archiveId: number, memoryId: number) =>
    api.get<ArchiveMemoryDetail>(`/api/v1/me/archives/${archiveId}/memories/${memoryId}`),
};
