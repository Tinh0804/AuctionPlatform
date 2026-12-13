// ============================================================
// src/store/useAuthStore.js
// Zustand store quản lý trạng thái xác thực toàn cục
// ============================================================
import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import { REFRESH_TOKEN_KEY, TOKEN_KEY, USER_KEY } from '@/config/constants';

const useAuthStore = create(
  persist(
    (set) => ({
      token: localStorage.getItem(TOKEN_KEY) || null,
      user: null,
      isHydrating: false,

      setToken: (token) => {
        localStorage.setItem(TOKEN_KEY, token);
        set({ token });
      },

      setUser: (user) => set({ user, isHydrating: false }),

      setHydrating: (isHydrating) => set({ isHydrating }),

      logout: () => {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(REFRESH_TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
        set({ token: null, user: null, isHydrating: false });
      },

      isAuthenticated: () => {
        const state = useAuthStore.getState();
        return !!state.token;
      },
    }),
    {
      name: 'auth-storage',
      partialize: (state) => ({ token: state.token }),
    }
  )
);

export default useAuthStore;
