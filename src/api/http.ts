import axios from 'axios';
import type { ApiResponse } from '@/types/api';

export const AUTH_TOKEN_KEY = 'sakura_token';
const LEGACY_TOKEN_KEY = 'ecolink_token';

const DEFAULT_API_BASE_URL = 'http://localhost:8083/api/v1';
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || DEFAULT_API_BASE_URL;

function extractOrigin(baseUrl: string): string {
  try {
    return new URL(baseUrl).origin;
  } catch {
    return 'http://localhost:8083';
  }
}

export const API_ORIGIN = extractOrigin(API_BASE_URL);

/**
 * 解析静态图片或上传资源的完整可访问 URL：
 * - `/uploads/...` 自动拼接后端 origin（默认 http://localhost:8083）
 * - `/images/...` 或 `http(s)://...` 直接返回
 */
export function resolveAssetUrl(url?: string | null): string {
  if (!url) return '';
  const trimmed = url.trim();
  if (!trimmed) return '';
  if (
    trimmed.startsWith('http://') ||
    trimmed.startsWith('https://') ||
    trimmed.startsWith('data:') ||
    trimmed.startsWith('blob:') ||
    trimmed.startsWith('/images/')
  ) {
    return trimmed;
  }
  if (trimmed.startsWith('/uploads/')) {
    return `${API_ORIGIN}${trimmed}`;
  }
  return trimmed;
}

export function getStoredToken(): string {
  return localStorage.getItem(AUTH_TOKEN_KEY) || localStorage.getItem(LEGACY_TOKEN_KEY) || '';
}

export function setStoredToken(token: string) {
  localStorage.setItem(AUTH_TOKEN_KEY, token);
  localStorage.removeItem(LEGACY_TOKEN_KEY);
}

export function clearStoredToken() {
  localStorage.removeItem(AUTH_TOKEN_KEY);
  localStorage.removeItem(LEGACY_TOKEN_KEY);
}

const client = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
});

client.interceptors.request.use((config) => {
  const token = getStoredToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

client.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      handleAuthExpired();
    }
    return Promise.reject(error);
  },
);

function handleAuthExpired() {
  clearStoredToken();
  if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
    window.location.href = '/login';
  }
}

type HttpMethod = 'get' | 'post' | 'put' | 'patch' | 'delete';

async function request<T>(
  method: HttpMethod,
  url: string,
  data?: unknown,
  params?: unknown,
  headers?: Record<string, string>,
): Promise<T> {
  let response;
  try {
    response = await client.request<ApiResponse<T>>({
      method,
      url,
      data,
      params,
      headers,
    });
  } catch (error: unknown) {
    const axiosErr = error as {
      response?: { data?: { message?: string }; status?: number };
      message?: string;
    };
    const message = axiosErr?.response?.data?.message || axiosErr?.message || '网络请求失败，请稍后重试';
    throw new Error(message);
  }

  const body = response.data;
  if (body.code !== 0) {
    if (body.code === 4010) {
      handleAuthExpired();
    }
    throw new Error(body.message || '请求处理失败');
  }
  return body.data;
}

const http = {
  get<T>(url: string, params?: unknown) {
    return request<T>('get', url, undefined, params);
  },
  post<T>(url: string, data?: unknown) {
    return request<T>('post', url, data);
  },
  put<T>(url: string, data?: unknown) {
    return request<T>('put', url, data);
  },
  patch<T>(url: string, data?: unknown) {
    return request<T>('patch', url, data);
  },
  delete<T>(url: string) {
    return request<T>('delete', url);
  },
  upload<T>(url: string, formData: FormData) {
    return request<T>('post', url, formData, undefined, {
      'Content-Type': 'multipart/form-data',
    });
  },
};

export default http;
