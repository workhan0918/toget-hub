import { useEffect, useRef, useState } from 'react';
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance from '@/api/axiosInstance';
import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { logout } from '@/features/auth/authSlice';
import type { User } from '@/types';

interface InviteResult {
  workspaceId: number;
  workspaceName: string;
  status: string;
}

export default function InviteAcceptPage() {
  const { token } = useParams();
  const accessToken = useAppSelector((state) => state.auth.accessToken);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const attemptedToken = useRef<string | null>(null);
  const [result, setResult] = useState<InviteResult | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [wrongAccount, setWrongAccount] = useState(false);
  const [currentEmail, setCurrentEmail] = useState<string | null>(null);
  const [isSwitching, setIsSwitching] = useState(false);

  useEffect(() => {
    if (!token || !accessToken || attemptedToken.current === token) return;
    attemptedToken.current = token;

    void (async () => {
      try {
        const { data } = await axiosInstance.post<InviteResult>(`/invitations/${token}/accept`);
        setResult(data);
      } catch (requestError) {
        if (axios.isAxiosError<{ message?: string }>(requestError)) {
          setError(requestError.response?.data?.message ?? '초대를 수락하지 못했습니다.');
          if (requestError.response?.status === 403) {
            setWrongAccount(true);
            try {
              const { data } = await axiosInstance.get<User>('/users/me');
              setCurrentEmail(data.email);
            } catch {
              // 계정 정보 조회에 실패해도 계정 전환은 계속할 수 있다.
            }
          }
        } else {
          setError('초대를 수락하지 못했습니다.');
        }
      }
    })();
  }, [token, accessToken]);

  if (!token) return <Navigate to="/dashboard" replace />;
  if (!accessToken) return <Navigate to={`/login?returnTo=${encodeURIComponent(`/invitations/${token}`)}`} replace />;

  const switchAccount = async () => {
    if (isSwitching) return;
    setIsSwitching(true);
    await dispatch(logout());
    navigate(`/login?returnTo=${encodeURIComponent(`/invitations/${token}`)}`, { replace: true });
  };

  return (
    <main className="flex min-h-screen items-center justify-center bg-[#181b34] px-6 text-white">
      <section className="seed-page-enter w-full max-w-md rounded-2xl border border-white/10 bg-[#15172d]/80 p-8 text-center shadow-2xl shadow-black/20">
        <img src="/brand/togethub-logo.svg" alt="toget'hub" className="mx-auto h-auto w-44" />
        {!result && !error && <>
          <div className="mx-auto mt-8 h-10 w-10 animate-pulse rounded-full bg-sky-400/20" />
          <h1 className="mt-5 text-xl font-semibold">초대를 확인하고 있어요</h1>
          <p className="mt-2 text-sm text-white/45">잠시만 기다려 주세요.</p>
        </>}
        {result && <>
          <span className="mx-auto mt-8 flex h-14 w-14 items-center justify-center rounded-full bg-emerald-400/10 text-2xl text-emerald-300">✓</span>
          <h1 className="mt-5 text-2xl font-semibold">워크스페이스에 참여했습니다</h1>
          <p className="mt-2 text-sm text-white/50">{result.workspaceName}에서 팀원들과 작업을 시작해보세요.</p>
          <Link to={`/workspaces/${result.workspaceId}`} className="mt-7 flex h-11 items-center justify-center rounded-xl bg-sky-400 text-sm font-semibold text-[#10132b] hover:bg-sky-300">워크스페이스 열기</Link>
        </>}
        {error && <>
          <span className="mx-auto mt-8 flex h-14 w-14 items-center justify-center rounded-full bg-red-400/10 text-2xl text-red-200">!</span>
          <h1 className="mt-5 text-2xl font-semibold">초대를 처리하지 못했습니다</h1>
          <p className="mt-2 text-sm text-red-200/70">{error}</p>
          {wrongAccount && <>
            <p className="mt-4 text-sm leading-6 text-white/55">
              {currentEmail ? <>현재 로그인한 계정은 <span className="font-medium text-white/85">{currentEmail}</span>입니다. </> : null}
              메일을 받은 계정으로 로그인해 다시 수락해 주세요.
            </p>
            <button type="button" onClick={() => void switchAccount()} disabled={isSwitching} className="mt-7 flex h-11 w-full items-center justify-center rounded-xl bg-sky-400 text-sm font-semibold text-[#10132b] transition hover:bg-sky-300 disabled:opacity-50">
              {isSwitching ? '계정 전환 중...' : '다른 계정으로 로그인'}
            </button>
          </>}
          <Link to="/dashboard" className="mt-3 flex h-11 items-center justify-center rounded-xl border border-white/15 text-sm font-semibold text-white/75 hover:bg-white/5">홈으로 이동</Link>
        </>}
      </section>
    </main>
  );
}
