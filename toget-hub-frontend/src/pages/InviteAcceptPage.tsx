import { useEffect, useRef, useState } from 'react';
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance from '@/api/axiosInstance';
import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { logout } from '@/features/auth/authSlice';
import type { User } from '@/types';
import { Trans, useTranslation } from 'react-i18next';

interface InviteResult {
  workspaceId: number;
  workspaceName: string;
  status: string;
}

export default function InviteAcceptPage() {
  const { t } = useTranslation();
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
          setError(requestError.response?.data?.message ?? t('invite.acceptFailed'));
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
          setError(t('invite.acceptFailed'));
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
    <main className="flex min-h-screen items-center justify-center bg-canvas px-6 text-foreground">
      <section className="seed-page-enter w-full max-w-md rounded-2xl border border-foreground/10 bg-surface/80 p-8 text-center shadow-2xl shadow-black/20">
        <img src="/brand/togethub-logo.svg" alt="toget'hub" className="mx-auto h-auto w-44" />
        {!result && !error && <>
          <div className="mx-auto mt-8 h-10 w-10 animate-pulse rounded-full bg-sky-400/20" />
          <h1 className="mt-5 text-xl font-semibold">{t('invite.checking')}</h1>
          <p className="mt-2 text-sm text-foreground/45">{t('invite.wait')}</p>
        </>}
        {result && <>
          <span className="mx-auto mt-8 flex h-14 w-14 items-center justify-center rounded-full bg-emerald-400/10 text-2xl text-emerald-300">✓</span>
          <h1 className="mt-5 text-2xl font-semibold">{t('invite.joined')}</h1>
          <p className="mt-2 text-sm text-foreground/50">{t('invite.joinedDesc', { name: result.workspaceName })}</p>
          <Link to={`/workspaces/${result.workspaceId}`} className="mt-7 flex h-11 items-center justify-center rounded-xl bg-sky-400 text-sm font-semibold text-inverse hover:bg-sky-300">{t('invite.openWorkspace')}</Link>
        </>}
        {error && <>
          <span className="mx-auto mt-8 flex h-14 w-14 items-center justify-center rounded-full bg-red-400/10 text-2xl text-red-200">!</span>
          <h1 className="mt-5 text-2xl font-semibold">{t('invite.failedTitle')}</h1>
          <p className="mt-2 text-sm text-red-200/70">{error}</p>
          {wrongAccount && <>
            <p className="mt-4 text-sm leading-6 text-foreground/55">
              {currentEmail ? <Trans i18nKey="invite.currentAccount" values={{ email: currentEmail }} components={{ b: <span className="font-medium text-foreground/85" /> }} /> : null}
              {t('invite.loginWithInvited')}
            </p>
            <button type="button" onClick={() => void switchAccount()} disabled={isSwitching} className="mt-7 flex h-11 w-full items-center justify-center rounded-xl bg-sky-400 text-sm font-semibold text-inverse transition hover:bg-sky-300 disabled:opacity-50">
              {isSwitching ? t('invite.switching') : t('invite.switchAccount')}
            </button>
          </>}
          <Link to="/dashboard" className="mt-3 flex h-11 items-center justify-center rounded-xl border border-foreground/15 text-sm font-semibold text-foreground/75 hover:bg-foreground/5">{t('common.goHome')}</Link>
        </>}
      </section>
    </main>
  );
}
