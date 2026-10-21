import { FormEvent, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '@/app/hooks';
import { signup, clearSession } from '@/features/auth/authSlice';
import { useTranslation } from 'react-i18next';
import ThemeToggle from '@/components/common/ThemeToggle';
import LanguageToggle from '@/components/common/LanguageToggle';

const inputClassName = 'h-11 w-full rounded-xl border border-foreground/12 bg-input px-3.5 text-sm text-foreground outline-none transition placeholder:text-foreground/35 focus:border-sky-300 focus:ring-2 focus:ring-sky-300/25 disabled:cursor-not-allowed disabled:opacity-50';

export default function SignupPage() {
  const { t } = useTranslation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [passwordConfirm, setPasswordConfirm] = useState('');
  const [name, setName] = useState('');
  const [nickname, setNickname] = useState('');
  const [phone, setPhone] = useState('');
  const [localError, setLocalError] = useState<string | null>(null);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const requestedReturnTo = searchParams.get('returnTo');
  const returnTo = requestedReturnTo?.startsWith('/invitations/') ? requestedReturnTo : null;
  const { status } = useAppSelector((state) => state.auth);

  const handleInputChange = (setter: (value: string) => void, value: string) => {
    setter(value);
    if (localError) setLocalError(null);
    dispatch(clearSession());
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (status === 'loading') return;
    if (password !== passwordConfirm) {
      setLocalError(t('signup.passwordMismatch'));
      return;
    }
    const result = await dispatch(signup({ email, password, name, nickname, phone }));
    if (signup.fulfilled.match(result)) navigate(returnTo ? `/login?returnTo=${encodeURIComponent(returnTo)}` : '/login', { replace: true });
    else if (signup.rejected.match(result)) setLocalError((result.payload as string) || t('signup.failed'));
  };

  return (
    <main className="min-h-screen bg-canvas text-foreground lg:grid lg:grid-cols-[minmax(0,1.1fr)_minmax(460px,.9fr)]">
      <section className="relative hidden overflow-hidden border-r border-foreground/10 px-12 py-12 lg:flex lg:flex-col lg:justify-between">
        <div className="seed-page-enter">
          <img src="/brand/togethub-logo.svg" alt="toget'hub" className="h-auto w-60" />
          <div className="mt-20 max-w-md">
            <p className="text-sm font-semibold tracking-wide text-sky-300">START TOGETHER</p>
            <h1 className="mt-4 text-4xl font-semibold leading-tight tracking-[-0.035em]">{t('signup.heroTitle')}</h1>
            <p className="mt-5 text-base leading-7 text-foreground/55">{t('signup.heroDescription')}</p>
          </div>
        </div>
        <p className="text-sm text-foreground/35">{t('signup.heroFooter')}</p>
        <div className="pointer-events-none absolute -right-28 -bottom-28 h-80 w-80 rounded-full bg-pink-400/10 blur-3xl" />
      </section>

      <section className="flex min-h-screen items-center justify-center px-5 py-8 lg:px-12">
        <div className="seed-page-enter w-full rounded-2xl border border-foreground/10 bg-surface/70 p-5 shadow-xl shadow-black/10 sm:p-7" style={{ maxWidth: '420px' }}>
          <img src="/brand/togethub-logo.svg" alt="toget'hub" className="mb-9 h-auto w-40 lg:hidden" />
          <header>
            <div className="flex items-center justify-between gap-3"><p className="text-sm font-semibold text-sky-300">CREATE ACCOUNT</p><ThemeToggle /><LanguageToggle /></div>
            <h2 className="mt-3 text-3xl font-semibold tracking-[-0.03em]">{t('signup.title')}</h2>
            <p className="mt-2 text-sm leading-6 text-foreground/55">{t('signup.subtitle')}</p>
          </header>

          <form onSubmit={handleSubmit} className="mt-7 space-y-4" noValidate>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="sm:col-span-2">
                <label htmlFor="signup-email" className="mb-2 block text-sm font-medium text-foreground/85">{t('common.email')} <span className="text-sky-300">*</span></label>
                <input id="signup-email" type="email" autoComplete="email" placeholder="name@example.com" value={email} onChange={(event) => handleInputChange(setEmail, event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} required />
              </div>
              <div>
                <label htmlFor="signup-name" className="mb-2 block text-sm font-medium text-foreground/85">{t('common.name')} <span className="text-sky-300">*</span></label>
                <input id="signup-name" type="text" autoComplete="name" placeholder={t('signup.namePlaceholder')} value={name} onChange={(event) => handleInputChange(setName, event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} required />
              </div>
              <div>
                <label htmlFor="signup-nickname" className="mb-2 block text-sm font-medium text-foreground/85">{t('common.nickname')} <span className="text-sky-300">*</span></label>
                <input id="signup-nickname" type="text" placeholder={t('signup.nicknamePlaceholder')} value={nickname} onChange={(event) => handleInputChange(setNickname, event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} required />
              </div>
              <div className="sm:col-span-2">
                <label htmlFor="signup-phone" className="mb-2 block text-sm font-medium text-foreground/85">{t('signup.phone')} <span className="text-sky-300">*</span></label>
                <input id="signup-phone" type="tel" autoComplete="tel" placeholder="010-1234-5678" value={phone} onChange={(event) => handleInputChange(setPhone, event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} pattern="[0-9]{2,3}-[0-9]{3,4}-[0-9]{4}" required />
              </div>
              <div>
                <label htmlFor="signup-password" className="mb-2 block text-sm font-medium text-foreground/85">{t('common.password')} <span className="text-sky-300">*</span></label>
                <input id="signup-password" type="password" autoComplete="new-password" placeholder={t('signup.passwordPlaceholder')} value={password} onChange={(event) => handleInputChange(setPassword, event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} minLength={8} required />
              </div>
              <div>
                <label htmlFor="signup-password-confirm" className="mb-2 block text-sm font-medium text-foreground/85">{t('signup.passwordConfirm')} <span className="text-sky-300">*</span></label>
                <input id="signup-password-confirm" type="password" autoComplete="new-password" placeholder={t('signup.passwordConfirmPlaceholder')} value={passwordConfirm} onChange={(event) => handleInputChange(setPasswordConfirm, event.target.value)} className={inputClassName} aria-invalid={Boolean(localError)} disabled={status === 'loading'} required />
              </div>
            </div>
            {localError && <p role="alert" className="rounded-xl border border-red-300/25 bg-red-400/10 px-3.5 py-3 text-sm text-red-200">{localError}</p>}
            <button type="submit" disabled={status === 'loading'} className="flex h-11 w-full items-center justify-center rounded-xl bg-[#38bdf8] px-4 text-sm font-semibold text-inverse shadow-lg shadow-sky-950/30 transition duration-200 hover:bg-[#5ac8fa] active:scale-[0.99] focus:outline-none focus:ring-2 focus:ring-sky-300 focus:ring-offset-2 focus:ring-offset-surface disabled:cursor-not-allowed disabled:opacity-50">
              {status === 'loading' ? t('signup.submitting') : t('signup.submit')}
            </button>
          </form>

          <div className="mt-6 flex items-center justify-center gap-2 rounded-xl bg-foreground/5 px-3 py-3 text-sm text-foreground/55">
            <span>{t('signup.hasAccount')}</span>
            <Link to={returnTo ? `/login?returnTo=${encodeURIComponent(returnTo)}` : '/login'} className="rounded-lg py-1 font-semibold text-sky-300 transition hover:bg-sky-300/10 hover:text-sky-200 focus:outline-none">{t('common.login')}</Link>
          </div>
        </div>
      </section>
    </main>
  );
}
