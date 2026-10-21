import type { ReactNode } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAppDispatch } from '@/app/hooks';
import { logout } from '@/features/auth/authSlice';
import type { ProjectDetail } from '@/types/project';
import { useTranslation } from 'react-i18next';
import ThemeToggle from '@/components/common/ThemeToggle';
import LanguageToggle from '@/components/common/LanguageToggle';

type ProjectSection = 'overview' | 'table' | 'board' | 'dashboard';

interface ProjectShellProps {
  project: ProjectDetail;
  active: ProjectSection;
  children: ReactNode;
}

const sectionItems: Array<{ id: ProjectSection; labelKey: string; path: (id: number) => string }> = [
  { id: 'overview', labelKey: 'project.navOverview', path: (id) => `/projects/${id}` },
  { id: 'table', labelKey: 'project.navTable', path: (id) => `/projects/${id}/tableview` },
  { id: 'board', labelKey: 'project.navBoard', path: (id) => `/projects/${id}/board` },
  { id: 'dashboard', labelKey: 'project.navDashboard', path: (id) => `/projects/${id}/dashboard` },
];

export default function ProjectShell({ project, active, children }: ProjectShellProps) {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await dispatch(logout());
    navigate('/login');
  };

  return (
    <div className="min-h-screen bg-canvas text-foreground">
      <header className="flex h-20 items-center justify-between border-b border-foreground/10 px-6 lg:px-8">
        <Link to="/dashboard" aria-label={t('common.homeAlt')}>
          <img src="/brand/togethub-logo.svg" alt="toget'hub" className="h-auto w-44" />
        </Link>
        <div className="flex items-center gap-2">
          <ThemeToggle /><LanguageToggle />
          <Link to={`/workspaces/${project.workspaceId}`} className="rounded-xl px-3 py-2 text-sm font-medium text-foreground/60 transition hover:bg-foreground/5 hover:text-foreground">{t('common.workspace')}</Link>
          <Link to="/profile" className="rounded-xl px-3 py-2 text-sm font-medium text-foreground/60 transition hover:bg-foreground/5 hover:text-foreground">{t('common.myProfile')}</Link>
          <button type="button" onClick={handleLogout} className="rounded-xl border border-foreground/15 bg-foreground/5 px-3.5 py-2 text-sm font-medium text-foreground/80 transition hover:bg-pink-400/10 hover:text-foreground">{t('common.logout')}</button>
        </div>
      </header>

      <div className="mx-auto flex max-w-[1540px] gap-8 px-6 py-8 lg:py-10">
        <aside className="hidden h-fit w-64 shrink-0 rounded-2xl border border-foreground/10 bg-surface/70 p-3 shadow-xl shadow-black/10 lg:sticky lg:top-6 lg:block">
          <p className="px-3 pb-2 pt-2 text-xs font-semibold tracking-wide text-sky-300">PROJECT</p>
          <p className="truncate px-3 pb-5 text-sm font-semibold">{project.name}</p>
          <nav className="space-y-1 text-sm">
            {sectionItems.map((item) => (
              <Link key={item.id} to={item.path(project.id)} aria-current={active === item.id ? 'page' : undefined} className={`block rounded-xl px-3 py-2.5 font-medium transition focus:outline-none focus:ring-2 focus:ring-sky-300/60 ${active === item.id ? 'bg-foreground/10 text-foreground' : 'text-foreground/60 hover:bg-foreground/5 hover:text-foreground'}`}>
                {t(item.labelKey)}
              </Link>
            ))}
          </nav>
        </aside>

        <main className="min-w-0 flex-1 seed-page-enter">
          <div className="mb-6 overflow-x-auto border-b border-foreground/10 lg:hidden">
            <nav className="flex min-w-max gap-1">
              {sectionItems.map((item) => (
                <Link key={item.id} to={item.path(project.id)} className={`border-b-2 px-3 py-3 text-sm font-medium transition ${active === item.id ? 'border-sky-300 text-sky-300' : 'border-transparent text-foreground/50 hover:text-foreground'}`}>
                  {t(item.labelKey)}
                </Link>
              ))}
            </nav>
          </div>
          {children}
        </main>
      </div>
    </div>
  );
}
