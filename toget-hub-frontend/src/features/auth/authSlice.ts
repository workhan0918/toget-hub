import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import type { PayloadAction } from '@reduxjs/toolkit';
import axios from 'axios'; // Axios 에러 타입 지정을 위해 추가
import axiosInstance from '@/api/axiosInstance';
import i18n from '@/i18n';
import type { LoginRequest, LoginResponse, SignupRequest, SignupResponse, User } from '@/types';

interface AuthState {
  user: User | null; 
  accessToken: string | null;
  status: 'idle' | 'loading' | 'failed';
  error: string | null;
}

const initialState: AuthState = {
  user: null,
  accessToken: localStorage.getItem('accessToken'),
  status: 'idle',
  error: null,
};

// 백엔드가 리턴하는 에러 응답 JSON 포맷 정의 (GlobalExceptionHandler 구조와 일치)
interface BackendErrorResponse {
  message: string;
  status: number;
  errors?: Record<string, string>;
}

// A-02 POST /api/v1/auth/login
export const login = createAsyncThunk<LoginResponse, LoginRequest>(
  'auth/login',
  async (payload, { rejectWithValue }) => {
    try {
      // 백엔드 절대 경로 규칙인 '/api/v1/auth/...' 주소를 엄격하게 반영
      const { data } = await axiosInstance.post<LoginResponse>('/auth/login', payload);
      return data;
    } catch (err) {
      // 백엔드 GlobalExceptionHandler가 보낸 "이메일 또는 비밀번호가 올바르지 않습니다." 메시지 바인딩
      if (axios.isAxiosError<BackendErrorResponse>(err) && err.response?.data) {
        return rejectWithValue(err.response.data.message);
      }
      return rejectWithValue(i18n.t('login.networkFailed'));
    }
  }
);

// A-01 POST /api/v1/auth/signup
export const signup = createAsyncThunk<SignupResponse, SignupRequest>(
  'auth/signup',
  async (payload, { rejectWithValue }) => {
    try {
      // 
      const { data } = await axiosInstance.post<SignupResponse>('/auth/signup', payload);
      return data;
    } catch (err) {
      // 
      if (axios.isAxiosError<BackendErrorResponse>(err) && err.response?.data) {
        return rejectWithValue(err.response.data.message);
      }
      return rejectWithValue(i18n.t('signup.networkFailed'));
    }
  }
);

// A-03 POST /api/v1/auth/logout
export const logout = createAsyncThunk<void, void>('auth/logout', async (_, { rejectWithValue }) => {
  try {
    //
    await axiosInstance.post('/auth/logout');
  } catch (err) {
    return rejectWithValue('로그아웃 요청이 실패했지만 로컬 세션은 정리됩니다.');
  }
});

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    clearSession(state) {
      state.user = null;
      state.accessToken = null;
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(login.pending, (state) => {
        state.status = 'loading';
        state.error = null;
      })
      .addCase(login.fulfilled, (state, action: PayloadAction<LoginResponse>) => {
        state.status = 'idle';
        state.accessToken = action.payload.accessToken;
        localStorage.setItem('accessToken', action.payload.accessToken);
        localStorage.setItem('refreshToken', action.payload.refreshToken);
      })
      .addCase(login.rejected, (state, action) => {
        state.status = 'failed';
        state.error = (action.payload as string) ?? '알 수 없는 오류';
      })
      .addCase(signup.pending, (state) => {
        state.status = 'loading';
        state.error = null;
      })
      .addCase(signup.fulfilled, (state) => {
        state.status = 'idle';
      })
      .addCase(signup.rejected, (state, action) => {
        state.status = 'failed';
        state.error = (action.payload as string) ?? '알 수 없는 오류';
      })
      .addCase(logout.fulfilled, (state) => {
        state.user = null;
        state.accessToken = null;
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
      })
      .addCase(logout.rejected, (state) => {
        state.user = null;
        state.accessToken = null;
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
      });
  },
});

export const { clearSession } = authSlice.actions;
export default authSlice.reducer;
