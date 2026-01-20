import { create } from 'zustand';
import { persist } from 'zustand/middleware';

// 主题类型
export type ThemeMode = 'light' | 'dark' | 'system';

// 主题色预设
export interface ThemeColor {
  name: string;
  primary: string;
  description?: string;
}

export const THEME_COLORS: ThemeColor[] = [
  { name: 'default', primary: '#1677ff', description: '默认蓝' },
  { name: 'purple', primary: '#722ed1', description: '典雅紫' },
  { name: 'cyan', primary: '#13c2c2', description: '明青色' },
  { name: 'green', primary: '#52c41a', description: '极光绿' },
  { name: 'magenta', primary: '#eb2f96', description: '法式洋红' },
  { name: 'red', primary: '#f5222d', description: '薄暮红' },
  { name: 'orange', primary: '#fa8c16', description: '日暮橙' },
  { name: 'gold', primary: '#faad14', description: '金盏黄' },
];

interface ThemeState {
  // 主题模式：亮色/暗色/跟随系统
  mode: ThemeMode;
  // 主题色
  colorPrimary: string;
  // 紧凑模式
  compact: boolean;
  // 实际显示的主题（解析 system 后的结果）
  resolvedMode: 'light' | 'dark';

  // Actions
  setMode: (mode: ThemeMode) => void;
  setColorPrimary: (color: string) => void;
  setCompact: (compact: boolean) => void;
  toggleMode: () => void;
}

/**
 * 获取系统主题偏好
 */
const getSystemTheme = (): 'light' | 'dark' => {
  if (typeof window !== 'undefined' && window.matchMedia) {
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }
  return 'light';
};

/**
 * 解析主题模式
 */
const resolveMode = (mode: ThemeMode): 'light' | 'dark' => {
  if (mode === 'system') {
    return getSystemTheme();
  }
  return mode;
};

export const useThemeStore = create<ThemeState>()(
  persist(
    (set, get) => ({
      mode: 'system',
      colorPrimary: '#1677ff',
      compact: false,
      resolvedMode: resolveMode('system'),

      setMode: (mode) => {
        const resolvedMode = resolveMode(mode);
        set({ mode, resolvedMode });
        applyThemeToDocument(resolvedMode);
      },

      setColorPrimary: (colorPrimary) => {
        set({ colorPrimary });
      },

      setCompact: (compact) => {
        set({ compact });
      },

      toggleMode: () => {
        const { mode } = get();
        const newMode: ThemeMode = mode === 'light' ? 'dark' : mode === 'dark' ? 'system' : 'light';
        const resolvedMode = resolveMode(newMode);
        set({ mode: newMode, resolvedMode });
        applyThemeToDocument(resolvedMode);
      },
    }),
    {
      name: 'theme-storage',
      partialize: (state) => ({
        mode: state.mode,
        colorPrimary: state.colorPrimary,
        compact: state.compact,
      }),
      onRehydrateStorage: () => (state) => {
        // 恢复时重新解析主题
        if (state) {
          const resolvedMode = resolveMode(state.mode);
          state.resolvedMode = resolvedMode;
          applyThemeToDocument(resolvedMode);
        }
      },
    }
  )
);

/**
 * 应用主题到 document
 */
const applyThemeToDocument = (mode: 'light' | 'dark') => {
  const root = document.documentElement;
  
  if (mode === 'dark') {
    root.classList.add('dark');
    root.setAttribute('data-theme', 'dark');
  } else {
    root.classList.remove('dark');
    root.setAttribute('data-theme', 'light');
  }
};

/**
 * 监听系统主题变化
 */
export const setupSystemThemeListener = () => {
  if (typeof window === 'undefined' || !window.matchMedia) return;

  const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');
  
  const handleChange = () => {
    const { mode, setMode } = useThemeStore.getState();
    if (mode === 'system') {
      // 重新触发以更新 resolvedMode
      setMode('system');
    }
  };

  mediaQuery.addEventListener('change', handleChange);
  
  return () => mediaQuery.removeEventListener('change', handleChange);
};

// 初始化：应用已保存的主题
if (typeof window !== 'undefined') {
  const { resolvedMode } = useThemeStore.getState();
  applyThemeToDocument(resolvedMode);
}
