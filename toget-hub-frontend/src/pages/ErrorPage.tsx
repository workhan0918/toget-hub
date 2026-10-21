import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';

type ErrorCode = 403 | 404 | 500;

// title/description은 번역 키
const errorContent: Record<ErrorCode, { eyebrow: string; title: string; description: string }> = {
  403: {
    eyebrow: 'ACCESS DENIED',
    title: 'error.e403Title',
    description: 'error.e403Desc',
  },
  404: {
    eyebrow: 'PAGE NOT FOUND',
    title: 'error.e404Title',
    description: 'error.e404Desc',
  },
  500: {
    eyebrow: 'SOMETHING WENT WRONG',
    title: 'error.e500Title',
    description: 'error.e500Desc',
  },
};

export default function ErrorPage({ code }: { code: ErrorCode }) {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const content = errorContent[code];

  return (
    <main className="flex min-h-screen items-center justify-center bg-canvas px-5 py-10 text-foreground">
      <section className="seed-page-enter w-full max-w-[440px] rounded-2xl border border-foreground/10 bg-surface/70 p-7 text-center shadow-xl shadow-black/10 sm:p-9">
        <img src="/brand/togethub-logo.svg" alt="toget'hub" className="mx-auto h-auto w-40" />
        <div className="mx-auto mt-10 flex h-16 w-16 items-center justify-center rounded-2xl bg-sky-400/10 text-xl font-semibold text-sky-300">
          {code}
        </div>
        <p className="mt-6 text-xs font-semibold tracking-wide text-sky-300">{content.eyebrow}</p>
        <h1 className="mt-3 text-2xl font-semibold tracking-[-0.025em]">{t(content.title)}</h1>
        <p className="mt-3 text-sm leading-6 text-foreground/55">{t(content.description)}</p>
        <div className="mt-8 grid gap-2 sm:grid-cols-2">
          <Link to="/dashboard" className="flex h-11 items-center justify-center rounded-xl bg-[#38bdf8] px-4 text-sm font-semibold text-inverse shadow-lg shadow-sky-950/30 transition hover:bg-[#5ac8fa] focus:outline-none focus:ring-2 focus:ring-sky-300 focus:ring-offset-2 focus:ring-offset-surface">
            {t('common.goHome')}
          </Link>
          <button type="button" onClick={() => navigate(-1)} className="h-11 rounded-xl bg-foreground/5 px-4 text-sm font-semibold text-foreground/80 transition hover:bg-foreground/10 focus:outline-none focus:ring-2 focus:ring-sky-300 focus:ring-offset-2 focus:ring-offset-surface">
            {t('error.back')}
          </button>
        </div>
      </section>
    </main>
  );
}
