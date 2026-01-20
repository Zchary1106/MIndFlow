/**
 * Format utilities - re-export with aliases for tests
 */
export { formatFileSize, truncate as truncateText, formatDuration } from './index';

import dayjs from 'dayjs';

/**
 * Format date to locale string
 */
export const formatDate = (date: Date | string | null | undefined, format = 'YYYY-MM-DD HH:mm:ss'): string => {
  if (!date) return '-';
  try {
    return dayjs(date).format(format);
  } catch {
    return '-';
  }
};

/**
 * Format relative time (e.g., "2 hours ago")
 */
export const formatRelativeTime = (date: Date | string): string => {
  if (!date) return '-';
  const now = dayjs();
  const target = dayjs(date);
  const diffMinutes = now.diff(target, 'minute');
  
  if (diffMinutes < 1) return '刚刚';
  if (diffMinutes < 60) return `${diffMinutes} 分钟前`;
  
  const diffHours = now.diff(target, 'hour');
  if (diffHours < 24) return `${diffHours} 小时前`;
  
  const diffDays = now.diff(target, 'day');
  if (diffDays < 30) return `${diffDays} 天前`;
  
  const diffMonths = now.diff(target, 'month');
  if (diffMonths < 12) return `${diffMonths} 个月前`;
  
  return `${now.diff(target, 'year')} 年前`;
};

/**
 * Format number with thousand separators
 */
export const formatNumber = (num: number): string => {
  return num.toLocaleString('zh-CN');
};

/**
 * Format percentage
 */
export const formatPercent = (value: number, decimals = 1): string => {
  return `${(value * 100).toFixed(decimals)}%`;
};
