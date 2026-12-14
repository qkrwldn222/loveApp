import { api } from '../../shared/api/client';

export interface FilmListItem {
  projectId: number;
  title: string;
  currentRevision: number;
}

export interface FilmScene {
  assetId: number;
  caption: string;
  captionSub: string;
  url: string;
}

export interface FilmDetail {
  projectId: number;
  title: string;
  revision: number;
  template: string;
  canvas: string;
  transition: string;
  sceneDurationMs: number;
  totalDurationMs: number;
  scenes: FilmScene[];
}

export const filmsApi = {
  list: () => api.get<FilmListItem[]>('/api/v1/couples/current/films'),
  detail: (id: number) => api.get<FilmDetail>(`/api/v1/couples/current/films/${id}`),
  create: (title?: string) =>
    api.post<{ projectId: number; revision: number; sceneCount: number }>(
      '/api/v1/couples/current/films',
      { title },
    ),
};
