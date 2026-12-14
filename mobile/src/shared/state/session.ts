import { create } from 'zustand';
import { tokenStorage } from '../storage/tokenStorage';
import { api } from '../api/client';
import { registerPushToken } from '../notifications/registerPush';

export interface Me {
  userId: number;
  displayName: string;
  hasActiveCouple: boolean;
}

interface SessionState {
  hydrated: boolean;
  me: Me | null;
  /** 딥링크로 받은 초대 토큰. 로그인 후 수락 화면으로 복귀한다 (스펙 3.4). */
  pendingInviteToken: string | null;
  hydrate: () => Promise<void>;
  signIn: (token: string) => Promise<void>;
  refreshMe: () => Promise<void>;
  signOut: () => Promise<void>;
  setPendingInvite: (token: string | null) => void;
}

export const useSession = create<SessionState>((set) => ({
  hydrated: false,
  me: null,
  pendingInviteToken: null,
  setPendingInvite: (token) => set({ pendingInviteToken: token }),

  hydrate: async () => {
    const token = await tokenStorage.get();
    if (!token) {
      set({ hydrated: true, me: null });
      return;
    }
    try {
      const me = await api.get<Me>('/api/v1/me');
      set({ hydrated: true, me });
      void registerPushToken(); // 로그인 상태로 복원되면 기기 토큰 갱신 (native 전용)
    } catch {
      await tokenStorage.clear();
      set({ hydrated: true, me: null });
    }
  },

  signIn: async (token) => {
    await tokenStorage.set(token);
    const me = await api.get<Me>('/api/v1/me');
    set({ me });
    void registerPushToken();
  },

  refreshMe: async () => {
    const me = await api.get<Me>('/api/v1/me');
    set({ me });
  },

  signOut: async () => {
    await tokenStorage.clear();
    set({ me: null });
  },
}));
