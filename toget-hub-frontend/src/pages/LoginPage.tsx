import { FormEvent, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { login, clearSession } from '@/features/auth/authSlice';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  // 💡 리덕스 전역 에러 대신 컴포넌트 내부에서만 살아있는 로컬 에러 상태 선언
  const [localError, setLocalError] = useState<string | null>(null);

  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { status } = useAppSelector((state) => state.auth);

  const handleInputChange = (field: 'email' | 'password', value: string) => {
    if (field === 'email') setEmail(value);
    if (field === 'password') setPassword(value);
    
    // 사용자가 다시 타이핑하기 시작하면 즉시 화면의 에러 지우기
    if (localError) setLocalError(null);
    dispatch(clearSession());
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (status === 'loading') return;

    const result = await dispatch(login({ email, password }));

    if (login.fulfilled.match(result)) {
      navigate('/dashboard');
    } else if (login.rejected.match(result)) {
      // 💡 핵심: 로그인 실패 시 전달된 메시지를 로컬 상태에 박제
      const errorMessage = result.payload as string;
      setLocalError(errorMessage || '로그인에 실패했습니다.');
    }
  };

  const handleGoogleLogin = () => {
    // TODO: 백엔드 OAuth 리다이렉트 엔드포인트 확정 후 연결
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-[#181B34] px-4">
      <div className="w-full max-w-sm text-center">
        <h1 className="text-2xl font-bold text-white">로그인</h1>
        <p className="mt-2 text-sm text-gray-400">together</p>

        <form onSubmit={handleSubmit} className="mt-6 space-y-4">
          <input
            type="email"
            placeholder="test1@test.com"
            value={email}
            onChange={(e) => handleInputChange('email', e.target.value)}
            className="w-full rounded-lg bg-white px-4 py-3 text-sm text-gray-800 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-white/40"
            required
          />

          <input
            type="password"
            placeholder="비밀번호 입력"
            value={password}
            onChange={(e) => handleInputChange('password', e.target.value)}
            className="w-full rounded-lg bg-white px-4 py-3 text-sm text-gray-800 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-white/40"
            required
          />

          {/* 💡 전역 error 대신 로컬 상태값인 localError를 화면에 출력 */}
          {localError && <p className="text-sm text-red-400">{localError}</p>}

          <button
            type="submit"
            disabled={status === 'loading'}
            className="w-full rounded-lg bg-white py-3 text-sm font-medium text-gray-800 transition hover:bg-gray-100 disabled:opacity-50"
          >
            {status === 'loading' ? '로그인 중...' : '로그인'}
          </button>
        </form>

        {/* 하단 소셜 로그인 UI 및 하단 텍스트 생략 */}
        <div className="my-6 flex items-center gap-3">
          <div className="h-px flex-1 bg-gray-600" />
          <span className="whitespace-nowrap text-xs text-gray-400">또는 아래 Google 계정으로 가입</span>
          <div className="h-px flex-1 bg-gray-600" />
        </div>

        <button
          type="button"
          onClick={handleGoogleLogin}
          className="flex w-full items-center justify-center gap-2 rounded-lg bg-[#EEEEEE] py-3 text-sm font-medium text-gray-800"
        >
          Google
        </button>

        <p className="mt-6 text-sm text-gray-400">
          계정이 없나요?{' '}
          <Link to="/signup" className="font-semibold text-white underline">
            회원가입
          </Link>
        </p>
      </div>
    </div>
  );
}