import React, { useEffect } from 'react';
import { ConfigProvider, theme, App as AntdApp } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import { useThemeStore, setupSystemThemeListener } from '@/store/themeStore';

const { defaultAlgorithm, darkAlgorithm, compactAlgorithm } = theme;

interface ThemeProviderProps {
  children: React.ReactNode;
}

/**
 * Ant Design 主题配置提供器
 * 
 * 根据 themeStore 中的配置动态切换主题
 */
const ThemeProvider: React.FC<ThemeProviderProps> = ({ children }) => {
  const { resolvedMode, colorPrimary, compact } = useThemeStore();

  // 监听系统主题变化
  useEffect(() => {
    const cleanup = setupSystemThemeListener();
    return cleanup;
  }, []);

  // 构建主题算法
  const algorithms = [
    resolvedMode === 'dark' ? darkAlgorithm : defaultAlgorithm,
    ...(compact ? [compactAlgorithm] : []),
  ];

  // 自定义主题 token
  const customToken = {
    colorPrimary,
    borderRadius: 6,
    // 暗色模式下的额外调整
    ...(resolvedMode === 'dark' ? {
      colorBgContainer: '#141414',
      colorBgElevated: '#1f1f1f',
      colorBgLayout: '#000000',
      colorBorder: '#303030',
      colorBorderSecondary: '#1f1f1f',
    } : {}),
  };

  // 组件级别的自定义
  const components = {
    Layout: {
      headerBg: resolvedMode === 'dark' ? '#141414' : '#fff',
      siderBg: resolvedMode === 'dark' ? '#141414' : '#fff',
      bodyBg: resolvedMode === 'dark' ? '#000000' : '#f5f5f5',
    },
    Menu: {
      darkItemBg: '#141414',
      darkSubMenuItemBg: '#1f1f1f',
    },
    Card: {
      colorBgContainer: resolvedMode === 'dark' ? '#141414' : '#fff',
    },
    Table: {
      colorBgContainer: resolvedMode === 'dark' ? '#141414' : '#fff',
    },
    Modal: {
      contentBg: resolvedMode === 'dark' ? '#1f1f1f' : '#fff',
      headerBg: resolvedMode === 'dark' ? '#1f1f1f' : '#fff',
    },
  };

  return (
    <ConfigProvider
      locale={zhCN}
      theme={{
        algorithm: algorithms,
        token: customToken,
        components,
      }}
    >
      <AntdApp>
        {children}
      </AntdApp>
    </ConfigProvider>
  );
};

export default ThemeProvider;
