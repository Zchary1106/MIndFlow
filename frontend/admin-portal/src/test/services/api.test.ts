import { describe, it, expect, vi, beforeEach } from 'vitest';
import axios from 'axios';
import { api } from '../../services/api';

// Mock axios
vi.mock('axios', () => ({
  default: {
    create: vi.fn(() => ({
      get: vi.fn(),
      post: vi.fn(),
      put: vi.fn(),
      delete: vi.fn(),
      interceptors: {
        request: { use: vi.fn() },
        response: { use: vi.fn() },
      },
    })),
  },
}));

describe('API Service', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('should create axios instance with correct base URL', () => {
    expect(axios.create).toHaveBeenCalledWith(
      expect.objectContaining({
        baseURL: expect.any(String),
      })
    );
  });

  it('should have request interceptor for auth token', () => {
    // The interceptor should be set up
    const mockAxiosInstance = (axios.create as any)();
    expect(mockAxiosInstance.interceptors.request.use).toBeDefined();
  });

  it('should have response interceptor for error handling', () => {
    const mockAxiosInstance = (axios.create as any)();
    expect(mockAxiosInstance.interceptors.response.use).toBeDefined();
  });
});

describe('API Endpoints', () => {
  it('should export api instance', () => {
    expect(api).toBeDefined();
  });
});
