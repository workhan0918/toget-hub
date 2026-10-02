// A-01~A-04 (인증 API 탭, toget'hub API 설계서 기준)

export interface User {
  id: number;
  email: string;
  name: string;
  nickname : String;
  phone : String;
}

// A-02 POST /api/v1/auth/login
export interface LoginRequest {
  email: string;
  password: string;
}

// A-02 응답: user 정보는 포함되지 않음. 로그인 직후 화면에 이름 등을 표시하려면
// 별도의 "내 정보 조회" API가 필요한데, 이 문서(인증 API 탭)에는 없음 — 확인 필요.
export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
}

// A-01 POST /api/v1/auth/signup
// 문서상 인증번호(이메일 인증) 필드 없음. Figma 시안에는 인증번호 입력란이 있었으나
// 현재 API 문서 기준으로는 대응하는 엔드포인트가 없어 요청 바디에서 제외함.
export interface SignupRequest {
  email: string;
  password: string;
  name: string;
  nickname: String;
  phone: String;
}

// A-01 응답: 토큰이 포함되지 않으므로 가입 직후 자동 로그인은 되지 않음
export interface SignupResponse {
  userId: number;
  email: string;
  name: string;
  nickname: String;
  phone: String;
}

// A-04 POST /api/v1/auth/refresh
export interface RefreshTokenResponse {
  accessToken: string;
}

export interface Project {
  id: number;
  name: string;
  description: string;
  createdAt: string;
}

export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'DONE';

export interface Task {
  id: number;
  projectId: number;
  title: string;
  status: TaskStatus;
  assigneeId: number | null;
  dueDate: string | null;
}

