import { useState, useEffect } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { Form, Input, Button, Typography, message, Divider } from 'antd'
import { UserOutlined, LockOutlined, RocketOutlined } from '@ant-design/icons'
import { useTranslation } from 'react-i18next'
import { useAuthStore } from '@/store/authStore'
import { authApi } from '@/services'
import { motion } from 'framer-motion'

// 现代化社交登录图标
const GoogleIcon = () => (
  <svg width="20" height="20" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
    <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"/>
    <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"/>
    <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"/>
    <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"/>
  </svg>
)

const MicrosoftIcon = () => (
  <svg width="20" height="20" viewBox="0 0 23 23" xmlns="http://www.w3.org/2000/svg">
    <path fill="#f35325" d="M1 1h10v10H1z"/>
    <path fill="#81bc06" d="M12 1h10v10H12z"/>
    <path fill="#05a6f0" d="M1 12h10v10H1z"/>
    <path fill="#ffba08" d="M12 12h10v10H12z"/>
  </svg>
)

const GitHubIcon = () => (
  <svg width="20" height="20" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
    <path fill="currentColor" d="M12 0C5.37 0 0 5.37 0 12c0 5.31 3.435 9.795 8.205 11.385.6.105.825-.255.825-.57 0-.285-.015-1.23-.015-2.235-3.015.555-3.795-.735-4.035-1.41-.135-.345-.72-1.41-1.23-1.695-.42-.225-1.02-.78-.015-.795.945-.015 1.62.87 1.845 1.23 1.08 1.815 2.805 1.305 3.495.99.105-.78.42-1.305.765-1.605-2.67-.3-5.46-1.335-5.46-5.925 0-1.305.465-2.385 1.23-3.225-.12-.3-.54-1.53.12-3.18 0 0 1.005-.315 3.3 1.23.96-.27 1.98-.405 3-.405s2.04.135 3 .405c2.295-1.56 3.3-1.23 3.3-1.23.66 1.65.24 2.88.12 3.18.765.84 1.23 1.905 1.23 3.225 0 4.605-2.805 5.625-5.475 5.925.435.375.81 1.095.81 2.22 0 1.605-.015 2.895-.015 3.3 0 .315.225.69.825.57A12.02 12.02 0 0024 12c0-6.63-5.37-12-12-12z"/>
  </svg>
)

// @ts-ignore
const isDev = import.meta.env?.DEV ?? true;

// 后端 API 基础 URL
// @ts-ignore
const API_BASE_URL = import.meta.env?.VITE_API_BASE_URL || 'http://localhost:8080';

const { Title, Text } = Typography

interface LoginForm {
  username: string
  password: string
}

const Login = () => {
  const { t } = useTranslation()
  const [loading, setLoading] = useState(false)
  const [demoLoading, setDemoLoading] = useState(false)
  const [socialLoading, setSocialLoading] = useState<string | null>(null)
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const { login } = useAuthStore()

  // 处理 OAuth2 回调 - 从 URL 获取 token
  useEffect(() => {
    const token = searchParams.get('token')
    const error = searchParams.get('error')
    
    if (error) {
      message.error(t('login.oauthError', { error }) || `登录失败: ${error}`)
      return
    }
    
    if (token) {
      // OAuth2 登录成功，解析 token 并登录
      handleOAuthCallback(token)
    }
  }, [searchParams])

  // 处理 OAuth2 回调
  const handleOAuthCallback = async (token: string) => {
    try {
      // 从 token 中解析用户信息（简化处理，实际可调用后端接口获取用户详情）
      const payload = JSON.parse(atob(token.split('.')[1]))
      const mockUser = {
        id: payload.sub || 1,
        username: payload.username || payload.email?.split('@')[0] || 'oauth_user',
        email: payload.email || '',
        phone: '',
        role: 'USER' as const,
        status: 1,
        avatar: payload.avatar || '',
        lastLoginTime: new Date().toISOString(),
        createdAt: new Date().toISOString(),
      }
      login(token, mockUser)
      message.success(t('login.loginSuccess'))
      navigate('/dashboard')
    } catch (error) {
      console.error('OAuth callback error:', error)
      message.error(t('login.oauthError', { error: 'Token 解析失败' }) || '登录失败')
    }
  }

  // 社交登录处理
  const handleSocialLogin = (provider: 'google' | 'microsoft' | 'github') => {
    setSocialLoading(provider)
    // 重定向到后端 OAuth2 授权端点
    const authUrl = `${API_BASE_URL}/oauth2/authorization/${provider}`
    window.location.href = authUrl
  }

  // 开发模式 Mock 用户数据
  const mockLogin = (username: string) => {
    const mockUser = {
      id: 1,
      username: username,
      email: `${username}@example.com`,
      phone: '13800138000',
      role: 'ADMIN' as const,
      status: 1,
      avatar: '',
      lastLoginTime: new Date().toISOString(),
      createdAt: new Date().toISOString(),
    }
    // 生成一个假的 JWT token (开发用)
    const mockToken = `dev-token-${Date.now()}-${Math.random().toString(36).slice(2)}`
    login(mockToken, mockUser)
    message.success(t('login.loginSuccess') + '（Demo）')
    navigate('/dashboard')
  }

  // 直接进入演示模式（不请求后端）
  const handleDemoMode = () => {
    setDemoLoading(true)
    setTimeout(() => {
      mockLogin('demo_admin')
      setDemoLoading(false)
    }, 500)
  }

  const handleSubmit = async (values: LoginForm) => {
    setLoading(true)
    try {
      const response = await authApi.login(values)
      login(response.token, response.user)
      message.success(t('login.loginSuccess'))
      navigate('/dashboard')
    } catch (error: any) {
      console.error('登录失败:', error?.message || error)
      const errorMsg = error?.response?.data?.message || error?.message || '登录失败，请检查用户名和密码'
      message.error(errorMsg)
    } finally {
      setLoading(false)
    }
  }

  // 现代化样式
  const styles = {
    container: {
      minHeight: '100vh',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      background: 'linear-gradient(135deg, #667eea 0%, #764ba2 50%, #f093fb 100%)',
      position: 'relative' as const,
      overflow: 'hidden',
    },
    // 动态背景装饰
    bgDecor1: {
      position: 'absolute' as const,
      width: 600,
      height: 600,
      borderRadius: '50%',
      background: 'radial-gradient(circle, rgba(255,255,255,0.1) 0%, transparent 70%)',
      top: -200,
      right: -200,
      animation: 'float 8s ease-in-out infinite',
    },
    bgDecor2: {
      position: 'absolute' as const,
      width: 400,
      height: 400,
      borderRadius: '50%',
      background: 'radial-gradient(circle, rgba(255,255,255,0.08) 0%, transparent 70%)',
      bottom: -100,
      left: -100,
      animation: 'float 6s ease-in-out infinite reverse',
    },
    // 毛玻璃卡片
    card: {
      width: 440,
      padding: '48px 40px',
      background: 'rgba(255, 255, 255, 0.95)',
      backdropFilter: 'blur(20px)',
      borderRadius: 24,
      boxShadow: '0 25px 50px -12px rgba(0, 0, 0, 0.25), 0 0 0 1px rgba(255,255,255,0.1)',
      position: 'relative' as const,
      zIndex: 1,
    },
    // Logo 容器
    logoWrapper: {
      width: 72,
      height: 72,
      background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
      borderRadius: 20,
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      margin: '0 auto 20px',
      boxShadow: '0 10px 40px -10px rgba(102, 126, 234, 0.5)',
    },
    // 输入框样式
    input: {
      height: 50,
      borderRadius: 12,
      fontSize: 15,
      border: '2px solid #e8e8e8',
      transition: 'all 0.3s ease',
    },
    // 主按钮
    primaryButton: {
      height: 50,
      borderRadius: 12,
      fontSize: 16,
      fontWeight: 600,
      background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
      border: 'none',
      boxShadow: '0 10px 40px -10px rgba(102, 126, 234, 0.5)',
      transition: 'all 0.3s ease',
    },
    // 社交登录按钮
    socialButton: {
      height: 48,
      borderRadius: 12,
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 12,
      fontSize: 14,
      fontWeight: 500,
      transition: 'all 0.3s cubic-bezier(0.4, 0, 0.2, 1)',
      border: '1.5px solid #e5e7eb',
      background: '#fff',
      color: '#374151',
    },
  }

  return (
    <div style={styles.container}>
      {/* 动态背景装饰 */}
      <motion.div 
        style={styles.bgDecor1}
        animate={{ 
          y: [0, -30, 0],
          scale: [1, 1.05, 1],
        }}
        transition={{ 
          duration: 8,
          repeat: Infinity,
          ease: "easeInOut"
        }}
      />
      <motion.div 
        style={styles.bgDecor2}
        animate={{ 
          y: [0, 20, 0],
          scale: [1, 0.95, 1],
        }}
        transition={{ 
          duration: 6,
          repeat: Infinity,
          ease: "easeInOut"
        }}
      />
      
      {/* 登录卡片 */}
      <motion.div
        style={styles.card}
        initial={{ opacity: 0, y: 30, scale: 0.95 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ duration: 0.6, ease: [0.4, 0, 0.2, 1] }}
      >
        {/* Logo 和标题 */}
        <motion.div 
          style={{ textAlign: 'center', marginBottom: 36 }}
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2, duration: 0.5 }}
        >
          <motion.div 
            style={styles.logoWrapper}
            whileHover={{ scale: 1.05, rotate: 5 }}
            whileTap={{ scale: 0.95 }}
          >
            <span style={{ color: '#fff', fontWeight: 'bold', fontSize: 28, fontFamily: 'SF Pro Display, -apple-system, sans-serif' }}>
              M
            </span>
          </motion.div>
          <Title level={2} style={{ margin: '0 0 8px', color: '#1f2937', fontWeight: 700, letterSpacing: '-0.5px' }}>
            MindFlow
          </Title>
          <Text style={{ fontSize: 15, color: '#6b7280' }}>{t('login.subtitle')}</Text>
        </motion.div>

        <Form
          name="login"
          initialValues={{ username: 'admin', password: 'admin123' }}
          onFinish={handleSubmit}
          size="large"
          layout="vertical"
        >
          <motion.div
            initial={{ opacity: 0, x: -20 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ delay: 0.3, duration: 0.4 }}
          >
            <Form.Item
              name="username"
              rules={[{ required: true, message: t('login.usernameRequired') }]}
            >
              <Input
                prefix={<UserOutlined style={{ color: '#9ca3af' }} />}
                placeholder={t('login.usernamePlaceholder')}
                autoComplete="username"
                style={styles.input}
              />
            </Form.Item>
          </motion.div>

          <motion.div
            initial={{ opacity: 0, x: -20 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ delay: 0.4, duration: 0.4 }}
          >
            <Form.Item
              name="password"
              rules={[{ required: true, message: t('login.passwordRequired') }]}
            >
              <Input.Password
                prefix={<LockOutlined style={{ color: '#9ca3af' }} />}
                placeholder={t('login.passwordPlaceholder')}
                autoComplete="current-password"
                style={styles.input}
              />
            </Form.Item>
          </motion.div>

          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.5, duration: 0.4 }}
          >
            <Form.Item style={{ marginBottom: 24 }}>
              <Button 
                type="primary" 
                htmlType="submit" 
                loading={loading} 
                block
                style={styles.primaryButton}
              >
                {t('login.loginButton')}
              </Button>
            </Form.Item>
          </motion.div>

          {/* 社交登录分割线 */}
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.6, duration: 0.4 }}
          >
            <Divider plain style={{ margin: '16px 0 24px' }}>
              <Text style={{ fontSize: 13, color: '#9ca3af' }}>{t('login.orLoginWith') || '或使用以下方式登录'}</Text>
            </Divider>
          </motion.div>

          {/* 社交登录按钮 - 现代风格 */}
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.7, duration: 0.4 }}
          >
            <Form.Item style={{ marginBottom: 16 }}>
              <div style={{ display: 'flex', gap: 12 }}>
                {/* Google */}
                <motion.div style={{ flex: 1 }} whileHover={{ scale: 1.02, y: -2 }} whileTap={{ scale: 0.98 }}>
                  <Button
                    onClick={() => handleSocialLogin('google')}
                    loading={socialLoading === 'google'}
                    style={{ ...styles.socialButton, width: '100%' }}
                    block
                  >
                    <GoogleIcon />
                  </Button>
                </motion.div>
                
                {/* Microsoft */}
                <motion.div style={{ flex: 1 }} whileHover={{ scale: 1.02, y: -2 }} whileTap={{ scale: 0.98 }}>
                  <Button
                    onClick={() => handleSocialLogin('microsoft')}
                    loading={socialLoading === 'microsoft'}
                    style={{ ...styles.socialButton, width: '100%' }}
                    block
                  >
                    <MicrosoftIcon />
                  </Button>
                </motion.div>
                
                {/* GitHub */}
                <motion.div style={{ flex: 1 }} whileHover={{ scale: 1.02, y: -2 }} whileTap={{ scale: 0.98 }}>
                  <Button
                    onClick={() => handleSocialLogin('github')}
                    loading={socialLoading === 'github'}
                    style={{ ...styles.socialButton, width: '100%', background: '#24292f', borderColor: '#24292f', color: '#fff' }}
                    block
                  >
                    <GitHubIcon />
                  </Button>
                </motion.div>
              </div>
            </Form.Item>
          </motion.div>

          {/* 开发模式下显示演示模式按钮 */}
          {isDev && (
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ delay: 0.8, duration: 0.4 }}
            >
              <Divider plain style={{ margin: '8px 0 16px' }}>
                <Text style={{ fontSize: 12, color: '#9ca3af' }}>开发选项</Text>
              </Divider>
              <Form.Item style={{ marginBottom: 0 }}>
                <motion.div whileHover={{ scale: 1.01 }} whileTap={{ scale: 0.99 }}>
                  <Button 
                    type="default" 
                    onClick={handleDemoMode} 
                    loading={demoLoading} 
                    block
                    icon={<RocketOutlined />}
                    style={{ 
                      height: 44, 
                      borderRadius: 12, 
                      borderColor: '#10b981', 
                      color: '#10b981',
                      fontWeight: 500,
                    }}
                  >
                    直接进入演示模式
                  </Button>
                </motion.div>
              </Form.Item>
            </motion.div>
          )}
        </Form>

        <motion.div 
          style={{ textAlign: 'center', marginTop: 24 }}
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          transition={{ delay: 0.9, duration: 0.4 }}
        >
          <Text style={{ fontSize: 13, color: '#9ca3af' }}>
            默认账号: admin / admin123
          </Text>
        </motion.div>
      </motion.div>
    </div>
  )
}

export default Login