import { computed, ref } from 'vue';

export type ThemeMode = 'light' | 'dark' | 'system';

const STORAGE_KEY = 'sakura-theme';

function readStoredTheme(): ThemeMode {
  if (typeof window === 'undefined') return 'system';
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw === 'light' || raw === 'dark' || raw === 'system') {
      return raw;
    }
  } catch {
    // 忽略无痕模式或隐私策略下的存储异常
  }
  return 'system';
}

function getSystemDark(): boolean {
  if (typeof window === 'undefined' || !window.matchMedia) return false;
  return window.matchMedia('(prefers-color-scheme: dark)').matches;
}

const theme = ref<ThemeMode>(readStoredTheme());
const systemDark = ref<boolean>(getSystemDark());
let mediaListenerBound = false;

function applyThemeToDom(mode: ThemeMode, isSystemDark: boolean) {
  if (typeof document === 'undefined') return;
  const dark = mode === 'dark' || (mode === 'system' && isSystemDark);
  document.documentElement.classList.toggle('dark', dark);
  const meta = document.querySelector<HTMLMetaElement>('meta[name="color-scheme"]');
  if (meta) {
    meta.setAttribute('content', mode === 'system' ? 'light dark' : mode);
  }
}

function ensureSystemListener() {
  if (mediaListenerBound || typeof window === 'undefined' || !window.matchMedia) return;
  const media = window.matchMedia('(prefers-color-scheme: dark)');
  const onChange = (event: MediaQueryListEvent) => {
    systemDark.value = event.matches;
    if (theme.value === 'system') {
      applyThemeToDom('system', event.matches);
    }
  };
  media.addEventListener('change', onChange);
  mediaListenerBound = true;
}

/**
 * 樱绘阁全局明暗主题管理（支持 light / dark / system，持久化至 sakura-theme）
 */
export function useTheme() {
  ensureSystemListener();

  const resolvedTheme = computed<'light' | 'dark'>(() => {
    if (theme.value === 'system') {
      return systemDark.value ? 'dark' : 'light';
    }
    return theme.value;
  });

  const isDark = computed(() => resolvedTheme.value === 'dark');

  function setTheme(next: ThemeMode) {
    theme.value = next;
    try {
      localStorage.setItem(STORAGE_KEY, next);
    } catch {
      // 忽略无痕模式存储失败
    }
    applyThemeToDom(next, systemDark.value);
  }

  function toggleTheme() {
    setTheme(isDark.value ? 'light' : 'dark');
  }

  applyThemeToDom(theme.value, systemDark.value);

  return {
    theme,
    resolvedTheme,
    isDark,
    setTheme,
    toggleTheme,
  };
}
