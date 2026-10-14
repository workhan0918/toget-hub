import { FormEvent, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { login, clearSession } from '@/features/auth/authSlice';
import { useTranslation } from 'react-i18next';
import LanguageToggle from '@/components/common/LanguageToggle';

const inputClassName = 'h-12 w-full rounded-xl border border-white/12 bg-[#10132b] px-3.5 text-sm text-white outline-none transition placeholder:text-white/35 focus:border-sky-300 focus:ring-2 focus:ring-sky-300/25 disabled:cursor-not-allowed disabled:opacity-50';

export default function LoginPage() {
  const { t } = useTranslation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [localError, setLocalError] = useState<string | null>(null);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const requestedReturnTo = searchParams.get('returnTo');
  const returnTo = requestedReturnTo?.startsWith('/invitations/') ? requestedReturnTo : null;
  const { status } = useAppSelector((state) => state.auth);

  const handleInputChange = (field: 'email' | 'password', value: string) => {
    if (field === 'email') setEmail(value);
    if (field === 'password') setPassword(value);
    if (localError) setLocalError(null);
    dispatch(clearSession());
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (status === 'loading') return;
    const result = await dispatch(login({ email, password }));
    if (login.fulfilled.match(result)) navigate(returnTo ?? '/dashboard', { replace: true });
    else if (login.rejected.match(result)) setLocalError((result.payload as string) || t('login.failed'));
  };

  return (
    <main className="min-h-screen bg-[#181b34] text-white lg:grid lg:grid-cols-[minmax(0,1.1fr)_minmax(420px,.9fr)]">
      <section className="relative hidden overflow-hidden border-r border-white/10 px-12 py-12 lg:flex lg:flex-col lg:justify-between">
        <div className="seed-page-enter">
          <img src="/brand/togethub-logo.svg" alt="toget'hub" className="h-auto w-60" />
          <div className="mt-24 max-w-md">
            <p className="text-sm font-semibold tracking-wide text-sky-300">TEAM WORKSPACE</p>
            <h1 className="mt-4 text-4xl font-semibold leading-tight tracking-[-0.035em]">{t('login.heroTitle')}</h1>
            <p className="mt-5 text-base leading-7 text-white/55">{t('login.heroDescription')}</p>
          </div>
        </div>
        <p className="text-sm text-white/35">toget&apos;hub · Team workspace</p>
        <div className="pointer-events-none absolute -right-28 -top-28 h-80 w-80 rounded-full bg-sky-400/10 blur-3xl" />
      </section>

      <section className="relative flex min-h-screen items-center justify-center px-6 py-10 lg:px-12">
        <LanguageToggle className="absolute right-6 top-6" />
        <div className="seed-page-enter w-full max-w-[420px]">
          <img src="/brand/togethub-logo.svg" alt="toget'hub" className="mb-12 h-auto w-44 lg:hidden" />
          <header>
            <p className="text-sm font-semibold text-sky-300">WELCOME BACK</p>
            <h2 className="mt-3 text-3xl font-semibold tracking-[-0.03em]">{t('common.login')}</h2>
            <p className="mt-2 text-sm leading-6 text-white/55">{t('login.subtitle')}</p>
          </header>

          <form onSubmit={handleSubmit} className="mt-9 space-y-5" noValidate>
            <div>
              <label htmlFor="login-email" className="mb-2 block text-sm font-medium text-white/85">{t('common.email')}</label>
              <input id="login-email" type="email" autoComplete="email" placeholder="name@example.com" value={email} onChange={(event) => handleInputChange('email', event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} required />
            </div>
            <div>
              <label htmlFor="login-password" className="mb-2 block text-sm font-medium text-white/85">{t('common.password')}</label>
              <input id="login-password" type="password" autoComplete="current-password" placeholder={t('login.passwordPlaceholder')} value={password} onChange={(event) => handleInputChange('password', event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} required />
            </div>
            {localError && <p role="alert" className="rounded-xl border border-red-300/25 bg-red-400/10 px-3.5 py-3 text-sm text-red-200">{localError}</p>}
            <button type="submit" disabled={status === 'loading'} className="flex h-12 w-full items-center justify-center rounded-xl bg-[#38bdf8] px-4 text-sm font-semibold text-[#10132b] shadow-lg shadow-sky-950/30 transition duration-200 hover:bg-[#5ac8fa] active:scale-[0.99] focus:outline-none focus:ring-2 focus:ring-sky-300 focus:ring-offset-2 focus:ring-offset-[#181b34] disabled:cursor-not-allowed disabled:opacity-50">
              {status === 'loading' ? t('login.submitting') : t('common.login')}
            </button>
          </form>

          <div className="mt-8 border-t border-white/10 pt-6 text-center text-sm text-white/55">
            {t('login.noAccount')}{' '}
            <Link to={returnTo ? `/signup?returnTo=${encodeURIComponent(returnTo)}` : '/signup'} className="font-semibold text-sky-300 underline-offset-4 transition hover:text-sky-200 hover:underline focus:outline-none focus:ring-2 focus:ring-sky-300/70">{t('common.signup')}</Link>
          </div>
        </div>
      </section>
    </main>
  );
}
