import { Link, useNavigate } from 'react-router-dom';

type ErrorCode = 403 | 404 | 500;

const errorContent: Record<ErrorCode, { eyebrow: string; title: string; description: string }> = {
  403: {
    eyebrow: 'ACCESS DENIED',
    title: '이 페이지에 접근할 권한이 없어요.',
    description: '워크스페이스 멤버 또는 OWNER 권한을 확인한 뒤 다시 시도해 주세요.',
  },
  404: {
    eyebrow: 'PAGE NOT FOUND',
    title: '찾으시는 페이지가 없어요.',
    description: '주소가 올바른지 확인하거나 홈에서 원하는 작업을 다시 찾아보세요.',
  },
  500: {
    eyebrow: 'SOMETHING WENT WRONG',
    title: '화면을 불러오는 중 문제가 생겼어요.',
    description: '잠시 후 다시 시도해 주세요. 문제가 계속되면 팀 관리자에게 알려주세요.',
  },
};

export default function ErrorPage({ code }: { code: ErrorCode }) {
  const navigate = useNavigate();
  const content = errorContent[code];

  return (
    <main className="flex min-h-screen items-center justify-center bg-[#181b34] px-5 py-10 text-white">
      <section className="seed-page-enter w-full max-w-[440px] rounded-2xl border border-white/10 bg-[#15172d]/70 p-7 text-center shadow-xl shadow-black/10 sm:p-9">
        <img src="/brand/togethub-logo.svg" alt="toget'hub" className="mx-auto h-auto w-40" />
        <div className="mx-auto mt-10 flex h-16 w-16 items-center justify-center rounded-2xl bg-sky-400/10 text-xl font-semibold text-sky-300">
          {code}
        </div>
        <p className="mt-6 text-xs font-semibold tracking-wide text-sky-300">{content.eyebrow}</p>
        <h1 className="mt-3 text-2xl font-semibold tracking-[-0.025em]">{content.title}</h1>
        <p className="mt-3 text-sm leading-6 text-white/55">{content.description}</p>
        <div className="mt-8 grid gap-2 sm:grid-cols-2">
          <Link to="/dashboard" className="flex h-11 items-center justify-center rounded-xl bg-[#38bdf8] px-4 text-sm font-semibold text-[#10132b] shadow-lg shadow-sky-950/30 transition hover:bg-[#5ac8fa] focus:outline-none focus:ring-2 focus:ring-sky-300 focus:ring-offset-2 focus:ring-offset-[#15172d]">
            홈으로 이동
          </Link>
          <button type="button" onClick={() => navigate(-1)} className="h-11 rounded-xl bg-white/5 px-4 text-sm font-semibold text-white/80 transition hover:bg-white/10 focus:outline-none focus:ring-2 focus:ring-sky-300 focus:ring-offset-2 focus:ring-offset-[#15172d]">
            이전 페이지
          </button>
        </div>
      </section>
    </main>
  );
}
