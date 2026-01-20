import React from 'react';
import { Dropdown, Button, Tooltip, Space, Switch, Divider, theme } from 'antd';
import { 
  SunOutlined, 
  MoonOutlined, 
  DesktopOutlined,
  CheckOutlined,
  BgColorsOutlined,
} from '@ant-design/icons';
import { useThemeStore, THEME_COLORS, ThemeMode } from '@/store/themeStore';

const { useToken } = theme;

/**
 * 主题模式图标
 */
const ThemeModeIcon: React.FC<{ mode: ThemeMode; size?: number }> = ({ mode, size = 16 }) => {
  const iconStyle = { fontSize: size };
  
  switch (mode) {
    case 'light':
      return <SunOutlined style={iconStyle} />;
    case 'dark':
      return <MoonOutlined style={iconStyle} />;
    case 'system':
      return <DesktopOutlined style={iconStyle} />;
  }
};

/**
 * 主题切换按钮（简单版 - 只切换明暗）
 */
export const ThemeToggleButton: React.FC = () => {
  const { mode, resolvedMode, toggleMode } = useThemeStore();

  const getTooltip = () => {
    switch (mode) {
      case 'light': return '切换到暗色模式';
      case 'dark': return '切换到跟随系统';
      case 'system': return '切换到亮色模式';
    }
  };

  return (
    <Tooltip title={getTooltip()}>
      <Button
        type="text"
        icon={resolvedMode === 'dark' ? <MoonOutlined /> : <SunOutlined />}
        onClick={toggleMode}
        style={{ color: 'inherit' }}
      />
    </Tooltip>
  );
};

/**
 * 主题选择器下拉菜单（完整版）
 */
export const ThemeSelector: React.FC = () => {
  const { token } = useToken();
  const { mode, colorPrimary, compact, setMode, setColorPrimary, setCompact } = useThemeStore();

  const themeOptions: { key: ThemeMode; label: string; icon: React.ReactNode }[] = [
    { key: 'light', label: '亮色模式', icon: <SunOutlined /> },
    { key: 'dark', label: '暗色模式', icon: <MoonOutlined /> },
    { key: 'system', label: '跟随系统', icon: <DesktopOutlined /> },
  ];

  const dropdownContent = (
    <div style={{ 
      padding: 16, 
      width: 280,
      background: token.colorBgElevated,
      borderRadius: token.borderRadiusLG,
      boxShadow: token.boxShadowSecondary,
    }}>
      {/* 主题模式 */}
      <div style={{ marginBottom: 16 }}>
        <div style={{ 
          marginBottom: 8, 
          fontSize: 12, 
          color: token.colorTextSecondary,
          fontWeight: 500,
        }}>
          主题模式
        </div>
        <Space>
          {themeOptions.map((option) => (
            <Tooltip key={option.key} title={option.label}>
              <Button
                type={mode === option.key ? 'primary' : 'default'}
                icon={option.icon}
                onClick={() => setMode(option.key)}
                style={{ 
                  width: 80,
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: 4,
                }}
              >
                <span style={{ fontSize: 12 }}>
                  {option.key === 'light' ? '亮' : option.key === 'dark' ? '暗' : '自动'}
                </span>
              </Button>
            </Tooltip>
          ))}
        </Space>
      </div>

      <Divider style={{ margin: '12px 0' }} />

      {/* 主题色 */}
      <div style={{ marginBottom: 16 }}>
        <div style={{ 
          marginBottom: 8, 
          fontSize: 12, 
          color: token.colorTextSecondary,
          fontWeight: 500,
        }}>
          主题色
        </div>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          {THEME_COLORS.map((color) => (
            <Tooltip key={color.name} title={color.description}>
              <div
                onClick={() => setColorPrimary(color.primary)}
                style={{
                  width: 28,
                  height: 28,
                  borderRadius: '50%',
                  backgroundColor: color.primary,
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  border: colorPrimary === color.primary 
                    ? `2px solid ${token.colorBgContainer}` 
                    : '2px solid transparent',
                  boxShadow: colorPrimary === color.primary 
                    ? `0 0 0 2px ${color.primary}` 
                    : 'none',
                  transition: 'all 0.2s',
                }}
              >
                {colorPrimary === color.primary && (
                  <CheckOutlined style={{ color: '#fff', fontSize: 12 }} />
                )}
              </div>
            </Tooltip>
          ))}
        </div>
      </div>

      <Divider style={{ margin: '12px 0' }} />

      {/* 紧凑模式 */}
      <div style={{ 
        display: 'flex', 
        justifyContent: 'space-between', 
        alignItems: 'center' 
      }}>
        <span style={{ fontSize: 13 }}>紧凑模式</span>
        <Switch 
          size="small" 
          checked={compact} 
          onChange={setCompact}
        />
      </div>
    </div>
  );

  return (
    <Dropdown 
      dropdownRender={() => dropdownContent}
      trigger={['click']}
      placement="bottomRight"
    >
      <Button type="text" icon={<BgColorsOutlined />} style={{ color: 'inherit' }}>
        主题
      </Button>
    </Dropdown>
  );
};

/**
 * 主题色指示器
 */
export const ThemeColorIndicator: React.FC = () => {
  const { colorPrimary } = useThemeStore();
  
  return (
    <div
      style={{
        width: 16,
        height: 16,
        borderRadius: '50%',
        backgroundColor: colorPrimary,
      }}
    />
  );
};

export default ThemeToggleButton;
