import React, { Component, ErrorInfo, ReactNode } from 'react';
import { Result, Button, Typography, Space, Card } from 'antd';
import { ReloadOutlined, HomeOutlined, BugOutlined } from '@ant-design/icons';

const { Text, Paragraph } = Typography;

interface Props {
  children: ReactNode;
  fallback?: ReactNode;
  onError?: (error: Error, errorInfo: ErrorInfo) => void;
}

interface State {
  hasError: boolean;
  error: Error | null;
  errorInfo: ErrorInfo | null;
}

/**
 * Error Boundary - 错误边界组件
 * 
 * 捕获子组件的 JavaScript 错误，防止整个应用崩溃
 * 
 * 使用方式:
 * <ErrorBoundary>
 *   <YourComponent />
 * </ErrorBoundary>
 */
class ErrorBoundary extends Component<Props, State> {
  constructor(props: Props) {
    super(props);
    this.state = {
      hasError: false,
      error: null,
      errorInfo: null,
    };
  }

  static getDerivedStateFromError(error: Error): Partial<State> {
    return { hasError: true, error };
  }

  componentDidCatch(error: Error, errorInfo: ErrorInfo): void {
    this.setState({ errorInfo });

    // 调用错误回调
    this.props.onError?.(error, errorInfo);

    // 记录错误到控制台
    console.error('ErrorBoundary caught an error:', error);
    console.error('Component stack:', errorInfo.componentStack);

    // TODO: 上报错误到监控平台 (Sentry, etc.)
    // reportError(error, errorInfo);
  }

  handleReload = (): void => {
    window.location.reload();
  };

  handleGoHome = (): void => {
    window.location.href = '/';
  };

  handleRetry = (): void => {
    this.setState({ hasError: false, error: null, errorInfo: null });
  };

  render(): ReactNode {
    const { hasError, error, errorInfo } = this.state;
    const { children, fallback } = this.props;

    if (hasError) {
      // 如果提供了自定义 fallback，使用它
      if (fallback) {
        return fallback;
      }

      // 默认错误页面
      return (
        <div
          style={{
            minHeight: '100vh',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            background: '#f5f5f5',
            padding: 24,
          }}
        >
          <Card
            style={{
              maxWidth: 600,
              width: '100%',
              boxShadow: '0 4px 12px rgba(0, 0, 0, 0.1)',
            }}
          >
            <Result
              status="error"
              title="页面出错了"
              subTitle="抱歉，页面遇到了一些问题。请尝试刷新页面或返回首页。"
              extra={
                <Space>
                  <Button type="primary" icon={<ReloadOutlined />} onClick={this.handleReload}>
                    刷新页面
                  </Button>
                  <Button icon={<HomeOutlined />} onClick={this.handleGoHome}>
                    返回首页
                  </Button>
                  <Button onClick={this.handleRetry}>
                    重试
                  </Button>
                </Space>
              }
            >
              {process.env.NODE_ENV === 'development' && error && (
                <div style={{ textAlign: 'left', marginTop: 24 }}>
                  <Paragraph>
                    <Text strong>
                      <BugOutlined /> 错误信息 (仅开发环境显示):
                    </Text>
                  </Paragraph>
                  <Card
                    size="small"
                    style={{
                      background: '#fff2f0',
                      border: '1px solid #ffccc7',
                    }}
                  >
                    <Paragraph style={{ color: '#cf1322', marginBottom: 8 }}>
                      <Text code>{error.name}</Text>: {error.message}
                    </Paragraph>
                    {errorInfo && (
                      <details style={{ marginTop: 8 }}>
                        <summary style={{ cursor: 'pointer', color: '#666' }}>
                          查看组件堆栈
                        </summary>
                        <pre
                          style={{
                            fontSize: 12,
                            overflow: 'auto',
                            maxHeight: 200,
                            background: '#fafafa',
                            padding: 8,
                            marginTop: 8,
                            borderRadius: 4,
                          }}
                        >
                          {errorInfo.componentStack}
                        </pre>
                      </details>
                    )}
                  </Card>
                </div>
              )}
            </Result>
          </Card>
        </div>
      );
    }

    return children;
  }
}

export default ErrorBoundary;
