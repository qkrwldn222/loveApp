import { api } from '../../shared/api/client';

export interface BirthdayBadge {
  displayName: string;
  birthday: string;
  dday: number;
  internationalAge: number;
}

export interface AnniversaryBadge {
  title: string;
  date: string;
  dday: number;
}

export interface CurrentCouple {
  coupleId: number;
  name: string | null;
  startedOn: string;
  daysTogether: number;
  myDisplayName: string;
  partnerDisplayName: string;
  myAvatarUrl: string | null;
  partnerAvatarUrl: string | null;
  coverUrl: string | null;
  /** PERSONAL = 나만 보는 커버, SHARED = 둘이 공유하는 커버 */
  coverScope: 'PERSONAL' | 'SHARED' | null;
  birthdays: BirthdayBadge[];
  nextAnniversary: AnniversaryBadge | null;
}

export interface CalendarItem {
  type: 'EVENT' | 'BIRTHDAY' | 'ANNIVERSARY';
  eventId: number | null;
  title: string;
  date: string;
  memo: string | null;
  status: string | null;
  memoryId: number | null;
}

export const coupleApi = {
  current: () => api.get<CurrentCouple>('/api/v1/couples/current'),
  update: (body: { name?: string; startedOn?: string; coverAssetId?: number }) =>
    api.patch<CurrentCouple>('/api/v1/couples/current', body),
  updateMyProfile: (body: { displayName?: string; birthday?: string; avatarAssetId?: number }) =>
    api.patch<void>('/api/v1/me/profile', body),
  // 나만 보는 커버 (개인 오버라이드) — 상대 화면은 그대로
  setMyCover: (coverAssetId: number) =>
    api.put<CurrentCouple>('/api/v1/couples/current/my-cover', { coverAssetId }),
  clearMyCover: () => api.delete<CurrentCouple>('/api/v1/couples/current/my-cover'),
};

export const calendarApi = {
  month: (yearMonth: string) =>
    api.get<{ month: string; items: CalendarItem[] }>(
      `/api/v1/couples/current/events?month=${yearMonth}`,
    ),
  glance: () =>
    api.get<{ upcoming: CalendarItem[]; unrecorded: CalendarItem[] }>(
      '/api/v1/couples/current/events/glance',
    ),
  create: (body: { title: string; eventOn: string; memo?: string }) =>
    api.post<CalendarItem>('/api/v1/couples/current/events', body),
  cancel: (eventId: number) => api.delete<void>(`/api/v1/couples/current/events/${eventId}`),
};

export interface ExpenseItem {
  expenseId: number;
  title: string;
  amount: number;
  spentOn: string;
  paidByMe: boolean;
}

export interface ExpenseSummary {
  month: string;
  total: number;
  myPaid: number;
  partnerPaid: number;
  settlement: string | null;
  items: ExpenseItem[];
}

export const expenseApi = {
  month: (yearMonth: string) =>
    api.get<ExpenseSummary>(`/api/v1/couples/current/expenses?month=${yearMonth}`),
  add: (body: { title: string; amount: number; spentOn?: string; payerRole?: 'ME' | 'PARTNER'; memoryId?: number }) =>
    api.post<void>('/api/v1/couples/current/expenses', body),
  remove: (expenseId: number) => api.delete<void>(`/api/v1/couples/current/expenses/${expenseId}`),
};

export interface PlaceResult {
  provider: string;
  providerPlaceId: string;
  name: string;
  address: string;
  lat: number | null;
  lng: number | null;
  categoryLabel: string | null;
  dateCategory: string | null;
}

export const placesApi = {
  search: (query: string) =>
    api.get<{ enabled: boolean; items: PlaceResult[] }>(
      `/api/v1/places/search?query=${encodeURIComponent(query)}`,
    ),
};
