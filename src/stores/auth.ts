import { defineStore } from 'pinia';
import { computed, ref } from 'vue';
import type { RegisterPayload, UpdateProfilePayload, UserMe } from '@/types/api';
import { authApi } from '@/api';
import { clearStoredToken, getStoredToken, setStoredToken } from '@/api/http';

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(getStoredToken());
  const user = ref<UserMe | null>(null);

  const isLogin = computed(() => Boolean(token.value));
  const isAdmin = computed(() => user.value?.role === 'ADMIN');

  function setSession(newToken: string, newUser: UserMe) {
    token.value = newToken;
    user.value = newUser;
    setStoredToken(newToken);
  }

  function clearSession() {
    token.value = '';
    user.value = null;
    clearStoredToken();
  }

  async function login(username: string, password: string) {
    const result = await authApi.login({ username, password });
    setSession(result.token, result.user);
    return result.user;
  }

  async function register(payload: RegisterPayload) {
    const result = await authApi.register(payload);
    setSession(result.token, result.user);
    return result.user;
  }

  async function fetchMe() {
    if (!token.value) return null;
    const me = await authApi.me();
    user.value = me;
    return me;
  }

  async function updateProfile(payload: UpdateProfilePayload) {
    const updated = await authApi.updateProfile(payload);
    user.value = updated;
    return updated;
  }

  return {
    token,
    user,
    isLogin,
    isAdmin,
    login,
    register,
    fetchMe,
    updateProfile,
    clearSession,
    setSession,
  };
});
