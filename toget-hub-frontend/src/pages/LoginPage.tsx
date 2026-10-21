import { FormEvent, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { login, clearSession } from '@/features/auth/authSlice';
import { useTranslation } from 'react-i18next';
import ThemeToggle from '@/components/common/ThemeToggle';
import LanguageToggle from '@/components/common/LanguageToggle';

const inputClassName = 'login-input h-12 w-full rounded-xl border px-3.5 text-sm outline-none transition disabled:cursor-not-allowed disabled:opacity-50';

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
    <main className="login-theme min-h-screen lg:grid lg:grid-cols-[minmax(0,1.1fr)_minmax(420px,.9fr)]">
      <section className="login-divider relative hidden overflow-hidden border-r px-12 py-12 lg:flex lg:flex-col lg:justify-between">
        <div className="seed-page-enter">
          <img src="/brand/togethub-logo.svg" alt="toget'hub" className="h-auto w-60" />
          <div className="mt-24 max-w-md">
            <p className="login-accent text-sm font-semibold tracking-wide">TEAM WORKSPACE</p>
            <h1 className="mt-4 text-4xl font-semibold leading-tight tracking-[-0.035em]">{t('login.heroTitle')}</h1>
            <p className="login-secondary mt-5 text-base leading-7">{t('login.heroDescription')}</p>
          </div>
        </div>
        <p className="login-muted text-sm">toget&apos;hub · Team workspace</p>
        <div className="pointer-events-none absolute -right-28 -top-28 h-80 w-80 rounded-full bg-sky-400/10 blur-3xl" />
      </section>

      <section className="relative flex min-h-screen items-center justify-center px-6 pb-10 pt-24 lg:px-12">
        <div className="absolute right-6 top-6 flex items-center gap-3">
          <ThemeToggle />
          <LanguageToggle className="login-language-toggle" />
        </div>
        <div className="seed-page-enter w-full max-w-[420px]">
          <img src="/brand/togethub-logo.svg" alt="toget'hub" className="mb-12 h-auto w-44 lg:hidden" />
          <header>
            <p className="login-accent text-sm font-semibold">WELCOME BACK</p>
            <h2 className="mt-3 text-3xl font-semibold tracking-[-0.03em]">{t('common.login')}</h2>
            <p className="login-secondary mt-2 text-sm leading-6">{t('login.subtitle')}</p>
          </header>

          <form onSubmit={handleSubmit} className="mt-9 space-y-5" noValidate>
            <div>
              <label htmlFor="login-email" className="mb-2 block text-sm font-medium">{t('common.email')}</label>
              <input id="login-email" type="email" autoComplete="email" placeholder="name@example.com" value={email} onChange={(event) => handleInputChange('email', event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} required />
            </div>
            <div>
              <label htmlFor="login-password" className="mb-2 block text-sm font-medium">{t('common.password')}</label>
              <input id="login-password" type="password" autoComplete="current-password" placeholder={t('login.passwordPlaceholder')} value={password} onChange={(event) => handleInputChange('password', event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} required />
            </div>
            {localError && <p role="alert" className="login-error rounded-xl border px-3.5 py-3 text-sm">{localError}</p>}
            <button type="submit" disabled={status === 'loading'} className="login-submit flex h-12 w-full items-center justify-center rounded-xl px-4 text-sm font-semibold transition duration-200 active:scale-[0.99] disabled:cursor-not-allowed disabled:opacity-50">
              {status === 'loading' ? t('login.submitting') : t('common.login')}
            </button>
          </form>

          <div className="login-divider login-secondary mt-8 border-t pt-6 text-center text-sm">
            {t('login.noAccount')}{' '}
            <Link to={returnTo ? `/signup?returnTo=${encodeURIComponent(returnTo)}` : '/signup'} className="login-accent font-semibold underline-offset-4 transition hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-4">{t('common.signup')}</Link>
          </div>
        </div>
      </section>
    </main>
  );
}
