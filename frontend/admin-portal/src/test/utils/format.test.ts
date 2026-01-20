import { describe, it, expect, vi } from 'vitest';
import { formatDate, formatFileSize, truncateText } from '../../utils/format';

describe('Format Utilities', () => {
  describe('formatDate', () => {
    it('should format date correctly', () => {
      const date = new Date('2025-01-04T12:00:00Z');
      const formatted = formatDate(date);
      expect(formatted).toBeDefined();
      expect(typeof formatted).toBe('string');
    });

    it('should handle string date input', () => {
      const dateStr = '2025-01-04T12:00:00Z';
      const formatted = formatDate(dateStr);
      expect(formatted).toBeDefined();
    });

    it('should handle null/undefined', () => {
      const formatted = formatDate(null as any);
      expect(formatted).toBeDefined();
    });
  });

  describe('formatFileSize', () => {
    it('should format bytes correctly', () => {
      expect(formatFileSize(0)).toBe('0 B');
      expect(formatFileSize(1024)).toBe('1 KB');
      expect(formatFileSize(1024 * 1024)).toBe('1 MB');
      expect(formatFileSize(1024 * 1024 * 1024)).toBe('1 GB');
    });

    it('should handle decimal places', () => {
      const size = 1536; // 1.5 KB
      const formatted = formatFileSize(size);
      expect(formatted).toContain('KB');
    });
  });

  describe('truncateText', () => {
    it('should truncate long text', () => {
      const longText = 'This is a very long text that needs to be truncated';
      const truncated = truncateText(longText, 20);
      expect(truncated.length).toBeLessThanOrEqual(23); // 20 + '...'
      expect(truncated.endsWith('...')).toBe(true);
    });

    it('should not truncate short text', () => {
      const shortText = 'Short';
      const result = truncateText(shortText, 20);
      expect(result).toBe(shortText);
    });

    it('should handle empty string', () => {
      const result = truncateText('', 20);
      expect(result).toBe('');
    });
  });
});
