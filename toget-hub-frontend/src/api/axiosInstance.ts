import axios from 'axios';
import type { AxiosError, AxiosResponse, InternalAxiosRequestConfig } from 'axios';

interface RefreshResponse {
  accessToken: string;
  refreshToken: string;
}

// 개발 중에는 Vite 프록시를 거쳐 같은 출처로 요청한다.
// 배포 환경은 VITE_API_BASE_URL로 백엔드 주소를 지정할 수 있다.
const BACKEND_URL = import.meta.env.VITE_API_BASE_URL
  ?? (import.meta.env.DEV ? '/api/v1' : 'http://localhost:8080/api/v1');

const GET_CACHE_MS = 8_000;
const getCache = new Map<string, { response: AxiosResponse<unknown>; expiresAt: number }>();
const pendingGets = new Map<string, Promise<AxiosResponse<unknown>>>();
let cacheToken = localStorage.getItem('accessToken');
let cacheGeneration = 0;

function clearGetCache() {
  getCache.clear();
  pendingGets.clear();
  cacheGeneration += 1;
}

const axiosInstance = axios.create({
  baseURL: BACKEND_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true, // CORS 정책 대응을 위해 쿠키 및 자격 증명 허용 설정 추가
});

axiosInstance.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token !== cacheToken) {
    cacheToken = token;
    clearGetCache();
  }
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  if (config.method && !['get', 'head', 'options'].includes(config.method.toLowerCase())) {
    clearGetCache();
  }
  return config;
});

// 토큰 갱신용 전용 인스턴스 주소 정정
const rawAxios = axios.create({ baseURL: BACKEND_URL });

let isRefreshing = false;
let pendingQueue: Array<(token: string | null) => void> = [];

function resolveQueue(token: string | null) {
  pendingQueue.forEach((cb) => cb(token));
  pendingQueue = [];
}

axiosInstance.interceptors.response.use(
  (response) => {
    if (response.config.method && !['get', 'head', 'options'].includes(response.config.method.toLowerCase())) {
      clearGetCache();
    }
    return response;
  },
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean };

    // 수정: 로그인, 회원가입 요청 중에 발생한 에러는 인터셉터가 가로채지 않고 즉시 리턴
    const requestUrl = originalRequest.url || '';
    const loginUrl = /^\/invitations\/[^/]+$/.test(window.location.pathname)
      ? `/login?returnTo=${encodeURIComponent(window.location.pathname)}`
      : '/login';
    if (requestUrl.includes('/auth/login') || requestUrl.includes('/auth/signup')) {
      return Promise.reject(error);
    }

    if (error.response?.status === 403 && !/^\/invitations\/[^/]+\/accept$/.test(requestUrl)) {
      if (window.location.pathname !== '/forbidden') {
        window.location.assign('/forbidden');
      }
      return Promise.reject(error);
    }

    if (error.response?.status !== 401 || originalRequest._retry) {
      if (error.response?.status === 401) {
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
        window.location.href = loginUrl;
      }
      return Promise.reject(error);
    }

    const refreshToken = localStorage.getItem('refreshToken');
    if (!refreshToken) {
      window.location.href = loginUrl;
      return Promise.reject(error);
    }

    originalRequest._retry = true;

    if (isRefreshing) {
      return new Promise((resolve, reject) => {
        pendingQueue.push((newToken) => {
          if (!newToken) return reject(error);
          if (originalRequest.headers) {
            originalRequest.headers.Authorization = `Bearer ${newToken}`;
          }
          resolve(axiosInstance(originalRequest));
        });
      });
    }

    isRefreshing = true;
    try {
      // 백엔드 RefreshResponse의 accessToken 필드로 갱신 토큰을 받는다.
      const { data } = await rawAxios.post<RefreshResponse>(
        '/auth/refresh', 
        { refreshToken },
      );

      const nextToken = data.accessToken;
      
      localStorage.setItem('accessToken', nextToken);
      localStorage.setItem('refreshToken', data.refreshToken);

      resolveQueue(nextToken);
      
      if (originalRequest.headers) {
        originalRequest.headers.Authorization = `Bearer ${nextToken}`;
      }
      return axiosInstance(originalRequest);
      
    } catch (refreshError) {
      resolveQueue(null);
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');
      window.location.href = loginUrl;
      return Promise.reject(refreshError);
    } finally {
      isRefreshing = false;
    }
  }
);

// 짧은 화면 이동에서는 응답을 재사용하고, StrictMode의 동시 GET도 한 번만 보낸다.
export function cachedGet<T>(url: string): Promise<AxiosResponse<T>> {
  const token = localStorage.getItem('accessToken');
  if (token !== cacheToken) {
    cacheToken = token;
    clearGetCache();
  }

  const cached = getCache.get(url);
  if (cached && cached.expiresAt > Date.now()) {
    return Promise.resolve(cached.response as AxiosResponse<T>);
  }

  const pending = pendingGets.get(url);
  if (pending) {
    return pending as Promise<AxiosResponse<T>>;
  }

  const generation = cacheGeneration;
  const request = axiosInstance.get<T>(url)
    .then((response) => {
      if (generation === cacheGeneration) {
        getCache.set(url, { response, expiresAt: Date.now() + GET_CACHE_MS });
      }
      return response;
    })
    .finally(() => {
      if (pendingGets.get(url) === request) {
        pendingGets.delete(url);
      }
    });

  pendingGets.set(url, request);
  return request;
}

export default axiosInstance;
