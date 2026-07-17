import { FormEvent, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { signup, clearSession } from '@/features/auth/authSlice';

export default function SignupPage() {
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [nickname, setNickname] = useState('');
  const [phone, setPhone] = useState('');
  
  // 회원가입용 로컬 에러 격리 상태 선언
  const [localError, setLocalError] = useState<string | null>(null);

  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { status } = useAppSelector((state) => state.auth);

  const handleInputChange = (setter: (value: string) => void, value: string) => {
    setter(value);
    if (localError) setLocalError(null);
    dispatch(clearSession());
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (status === 'loading') return;
    
    const result = await dispatch(signup({ email, password, name, nickname, phone }));
    if (signup.fulfilled.match(result)) {
      navigate('/login');
    } else if (signup.rejected.match(result)) {
      // 💡 회원가입 에러 메시지 박제
      const errorMessage = result.payload as string;
      setLocalError(errorMessage || '회원가입에 실패했습니다.');
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-[#181B34] px-4">
      <div className="w-full max-w-sm text-center">
        <h1 className="text-2xl font-bold text-white">계정을 생성하세요</h1>

        <form onSubmit={handleSubmit} className="mt-8 space-y-3">
          <input
            type="email"
            placeholder="test1@gmail.com"
            value={email}
            onChange={(e) => handleInputChange(setEmail, e.target.value)}
            className="w-full rounded-lg bg-white px-4 py-3 text-sm text-gray-800 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-white/40"
            required
          />

          {/* 중략: 인증번호 영역 동일 유지 */}

          <input
            type="password"
            placeholder="비밀번호 입력"
            value={password}
            onChange={(e) => handleInputChange(setPassword, e.target.value)}
            className="w-full rounded-lg bg-white px-4 py-3 text-sm text-gray-800 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-white/40"
            required
          />

          <input
            type="text"
            placeholder="사용자 이름 입력"
            value={name}
            onChange={(e) => handleInputChange(setName, e.target.value)}
            className="w-full rounded-lg bg-white px-4 py-3 text-sm text-gray-800 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-white/40"
            required
          />

          <input
            type="text"
            placeholder="닉네임 입력"
            value={nickname}
            onChange={(e) => handleInputChange(setNickname, e.target.value)}
            className="w-full rounded-lg bg-white px-4 py-3 text-sm text-gray-800 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-white/40"
            required
          />

          <input
            type="text"
            placeholder="전화번호 입력 (ex: 010-1234-5678)"
            value={phone}
            onChange={(e) => handleInputChange(setPhone, e.target.value)}
            className="w-full rounded-lg bg-white px-4 py-3 text-sm text-gray-800 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-white/40"
          />

          {/* 💡 전역 error 대신 로컬 localError 바인딩 */}
          {localError && <p className="text-sm text-red-400">{localError}</p>}

          <button
            type="submit"
            disabled={status === 'loading'}
            className="w-full rounded-lg bg-[#EEEEEE] py-3 text-sm font-medium text-gray-700 transition hover:bg-white disabled:opacity-50"
          >
            {status === 'loading' ? '처리 중...' : '가입하기'}
          </button>
        </form>
      </div>
    </div>
  );
}