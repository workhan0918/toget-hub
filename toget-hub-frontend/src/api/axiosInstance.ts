import axios from 'axios';
import type { AxiosError, InternalAxiosRequestConfig } from 'axios';

// 백엔드 AuthService.java의 실제 리턴 필드명인 newAccessToken과 매핑하도록 타입 정의 정정
interface RefreshResponse {
  newAccessToken: string;
}

// 백엔드 로컬 호스트 주소(http://localhost:8080)와 베이스 경로 결합
const BACKEND_URL = 'http://localhost:8080/api/v1';

const axiosInstance = axios.create({
  baseURL: BACKEND_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true, // CORS 정책 대응을 위해 쿠키 및 자격 증명 허용 설정 추가
});

axiosInstance.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`;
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
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean };

    // 수정: 로그인, 회원가입 요청 중에 발생한 에러는 인터셉터가 가로채지 않고 즉시 리턴
    const requestUrl = originalRequest.url || '';
    if (requestUrl.includes('/auth/login') || requestUrl.includes('/auth/signup')) {
      return Promise.reject(error);
    }

    if (error.response?.status !== 401 || originalRequest._retry) {
      if (error.response?.status === 401) {
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
        window.location.href = '/login';
      }
      return Promise.reject(error);
    }

    const refreshToken = localStorage.getItem('refreshToken');
    if (!refreshToken) {
      window.location.href = '/login';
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
      // 경로를 '/auth/refresh'로 정정하고, 응답 구조에서 newAccessToken을 명확하게 추출
      const { data } = await rawAxios.post<RefreshResponse>('/auth/refresh', { refreshToken });
      const nextToken = data.newAccessToken; // 백엔드 필드 명세 반영
      
      localStorage.setItem('accessToken', nextToken);
      resolveQueue(nextToken);
      
      if (originalRequest.headers) {
        originalRequest.headers.Authorization = `Bearer ${nextToken}`;
      }
      return axiosInstance(originalRequest);
    } catch (refreshError) {
      resolveQueue(null);
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');
      window.location.href = '/login';
      return Promise.reject(refreshError);
    } finally {
      isRefreshing = false;
    }
  }
);

export default axiosInstance;