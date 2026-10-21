import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import axios from 'axios';
import { useAppDispatch } from '@/app/hooks';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import { logout } from '@/features/auth/authSlice';
import type { User } from '@/types';
import { useTranslation } from 'react-i18next';
import ThemeToggle from '@/components/common/ThemeToggle';
import LanguageToggle from '@/components/common/LanguageToggle';

interface Workspace {
  id: number;
  name: string;
  description: string | null;
  ownerId: number;
  ownerName: string;
  createdAt: string;
  updatedAt: string;
}

const workspaceColors = ['bg-sky-400', 'bg-pink-400', 'bg-violet-400', 'bg-amber-400'];

function extractInviteToken(value: string): string | null {
  const input = value.trim();
  try {
    const path = input.includes('/') ? new URL(input, window.location.origin).pathname : input;
    const token = path.match(/^\/(?:invitations|invite)\/([^/]+)\/?$/)?.[1] ?? path;
    return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(token) ? token : null;
  } catch {
    return null;
  }
}

export default function DashboardPage() {
  const { t } = useTranslation();
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const [user, setUser] = useState<User | null>(null);
  const [workspaces, setWorkspaces] = useState<Workspace[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [workspaceName, setWorkspaceName] = useState('');
  const [description, setDescription] = useState('');
  const [isCreating, setIsCreating] = useState(false);
  const [isJoinOpen, setIsJoinOpen] = useState(false);
  const [inviteInput, setInviteInput] = useState('');
  const [joinError, setJoinError] = useState<string | null>(null);
  const [isJoining, setIsJoining] = useState(false);

  const loadHome = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [userResponse, workspaceResponse] = await Promise.all([
        cachedGet<User>('/users/me'),
        cachedGet<Workspace[]>('/workspaces'),
      ]);
      setUser(userResponse.data);
      setWorkspaces(workspaceResponse.data);
    } catch (requestError) {
      if (axios.isAxiosError<{ message?: string }>(requestError)) {
        setError(requestError.response?.data?.message ?? t('home.loadFailed'));
      } else {
        setError(t('home.loadFailed'));
      }
    } finally {
      setIsLoading(false);
    }
  }, [t]);

  useEffect(() => {
    void loadHome();
  }, [loadHome]);

  const handleLogout = async () => {
    await dispatch(logout());
    navigate('/login');
  };

  const handleCreateWorkspace = async (event: FormEvent) => {
    event.preventDefault();
    if (!workspaceName.trim() || isCreating) return;

    setIsCreating(true);
    setError(null);
    try {
      const { data } = await axiosInstance.post<Workspace>('/workspaces', {
        name: workspaceName.trim(),
        description: description.trim(),
      });
      setWorkspaces((current) => [...current, data]);
      setWorkspaceName('');
      setDescription('');
      setIsCreateOpen(false);
    } catch (requestError) {
      if (axios.isAxiosError<{ message?: string }>(requestError)) {
        setError(requestError.response?.data?.message ?? t('home.createFailed'));
      } else {
        setError(t('home.createFailed'));
      }
    } finally {
      setIsCreating(false);
    }
  };

  const handleJoinWorkspace = async (event: FormEvent) => {
    event.preventDefault();
    if (isJoining) return;
    const token = extractInviteToken(inviteInput);
    if (!token) {
      setJoinError(t('home.invalidInvite'));
      return;
    }

    setIsJoining(true);
    setJoinError(null);
    try {
      const { data } = await axiosInstance.post<{ workspaceId: number }>(`/invitations/${token}/accept`);
      navigate(`/workspaces/${data.workspaceId}`);
    } catch (requestError) {
      setJoinError(axios.isAxiosError<{ message?: string }>(requestError)
        ? requestError.response?.data?.message ?? t('home.joinFailed')
        : t('home.joinFailed'));
    } finally {
      setIsJoining(false);
    }
  };

  return (
    <div className="min-h-screen bg-canvas text-foreground">
      <header className="flex h-20 items-center justify-between border-b border-foreground/10 px-8">
        <img
          src="/brand/togethub-logo.svg"
          alt="toget'hub"
          className="block"
          style={{ width: '240px', maxWidth: '240px', height: 'auto' }}
        />
        <div className="flex items-center gap-2">
          <ThemeToggle /><LanguageToggle />
          <Link to="/profile" className="rounded-lg px-4 py-2 text-sm font-medium text-foreground/60 transition hover:bg-foreground/5 hover:text-foreground">{t('common.myProfile')}</Link>
          <button
            type="button"
            onClick={handleLogout}
            className="rounded-lg border border-foreground/15 bg-foreground/5 px-4 py-2 text-sm font-medium text-foreground/80 transition hover:border-pink-400/50 hover:bg-pink-400/10 hover:text-foreground"
          >
            {t('common.logout')} <span aria-hidden="true">→</span>
          </button>
        </div>
      </header>

      <div className="mx-auto flex max-w-[1440px] gap-8 px-6 py-8 lg:py-10">
        <aside className="hidden h-fit w-64 shrink-0 rounded-2xl border border-foreground/10 bg-surface/70 p-3 shadow-xl shadow-black/10 lg:sticky lg:top-6 lg:block">
          <p className="px-3 pb-4 pt-2 text-sm font-semibold">{t('home.sidebarTitle', { name: user?.name ?? t('home.me') })}</p>
          <nav className="space-y-1 text-sm text-foreground/65">
            <Link className="block rounded-xl bg-foreground/10 px-3 py-2.5 font-medium text-foreground transition" to="/dashboard">{t('common.homeNav')}</Link>
            <p className="px-3 pb-2 pt-6 text-xs font-semibold tracking-wide text-foreground/35">{t('common.workspace')}</p>
            {workspaces.map((workspace) => (
              <Link key={workspace.id} className="block truncate rounded-xl px-3 py-2.5 transition hover:bg-foreground/5 hover:text-foreground" to={`/workspaces/${workspace.id}`}>
                {workspace.name}
              </Link>
            ))}
          </nav>
        </aside>

        <main className="min-w-0 flex-1 seed-page-enter">
          <div className="rounded-2xl border border-foreground/10 bg-surface/70 px-7 py-7 shadow-xl shadow-black/10 lg:px-9">
            <p className="text-xs font-semibold tracking-wide text-sky-300">WORKSPACE HOME</p>
            <h1 className="mt-2 text-2xl font-semibold tracking-[-0.02em]">{t('home.greeting', { name: user?.name ?? t('home.memberFallback') })}</h1>
            <p className="mt-2 text-sm text-foreground/55">{t('home.subtitle')}</p>
          </div>

          <section className="mt-10" aria-labelledby="workspace-heading">
            <div className="mb-5 flex items-center justify-between">
              <div>
                <h2 id="workspace-heading" className="text-lg font-semibold">{t('home.myWorkspaces')}</h2>
                <p className="mt-1 text-sm text-foreground/45">{t('home.myWorkspacesDesc')}</p>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <button type="button" onClick={() => { setIsJoinOpen((open) => !open); setJoinError(null); }} className="inline-flex items-center rounded-xl border border-foreground/15 bg-foreground/5 px-4 py-2.5 text-sm font-semibold text-foreground/80 transition hover:border-sky-300/40 hover:bg-foreground/10">
                  {t('home.joinByCode')}
                </button>
                <button
                  type="button"
                  onClick={() => setIsCreateOpen((open) => !open)}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#38bdf8] px-4 py-2.5 text-sm font-semibold text-inverse shadow-lg shadow-sky-950/30 transition duration-200 hover:-translate-y-0.5 hover:bg-[#5ac8fa] focus:outline-none focus:ring-2 focus:ring-sky-300 focus:ring-offset-2 focus:ring-offset-canvas"
                >
                  <span className="text-lg leading-none" aria-hidden="true">+</span>
                  {t('home.createWorkspace')}
                </button>
              </div>
            </div>

            {isJoinOpen && (
              <form onSubmit={handleJoinWorkspace} className="seed-page-enter mb-5 rounded-2xl border border-sky-300/25 bg-raised p-5">
                <label htmlFor="invite-code" className="mb-2 block text-sm font-medium text-foreground/85">{t('home.inviteLabel')}</label>
                <div className="flex flex-col gap-3 sm:flex-row">
                  <input id="invite-code" value={inviteInput} onChange={(event) => { setInviteInput(event.target.value); setJoinError(null); }} placeholder={t('home.invitePlaceholder')} className="h-10 min-w-0 flex-1 rounded-xl border border-foreground/10 bg-surface px-3 text-sm text-foreground placeholder:text-foreground/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" required />
                  <button type="submit" disabled={isJoining} className="h-10 rounded-xl bg-sky-400 px-5 text-sm font-semibold text-inverse transition hover:bg-sky-300 disabled:opacity-50">{isJoining ? t('home.joining') : t('home.join')}</button>
                </div>
                {joinError && <p role="alert" className="mt-3 text-sm text-red-300">{joinError}</p>}
              </form>
            )}

            {isCreateOpen && (
              <form onSubmit={handleCreateWorkspace} className="seed-page-enter mb-5 grid gap-3 rounded-2xl border border-sky-300/25 bg-raised p-5 md:grid-cols-[1fr_1fr_auto]">
                <input value={workspaceName} onChange={(event) => setWorkspaceName(event.target.value)} maxLength={100} placeholder={t('home.workspaceNamePlaceholder')} className="h-10 rounded-xl border border-foreground/10 bg-surface px-3 text-sm text-foreground placeholder:text-foreground/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" required />
                <input value={description} onChange={(event) => setDescription(event.target.value)} placeholder={t('common.descriptionOptional')} className="h-10 rounded-xl border border-foreground/10 bg-surface px-3 text-sm text-foreground placeholder:text-foreground/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" />
                <button type="submit" disabled={isCreating} className="h-10 rounded-xl bg-foreground px-5 text-sm font-semibold text-inverse-canvas transition hover:bg-foreground/90 disabled:opacity-50">{isCreating ? t('common.creating') : t('common.create')}</button>
              </form>
            )}

            {error && <p role="alert" className="mb-4 text-sm text-red-300">{error} <button type="button" onClick={() => void loadHome()} className="underline underline-offset-2">{t('common.retry')}</button></p>}

            {isLoading ? (
              <p className="py-10 text-center text-sm text-foreground/50">{t('home.loading')}</p>
            ) : workspaces.length === 0 ? (
              <p className="rounded-2xl border border-dashed border-foreground/15 py-12 text-center text-sm text-foreground/50">{t('home.empty')}</p>
            ) : (
              <div className="grid gap-4 md:grid-cols-2">
                {workspaces.map((workspace, index) => (
                  <Link key={workspace.id} to={`/workspaces/${workspace.id}`} className="seed-card-enter group relative flex min-h-36 items-start gap-4 overflow-hidden rounded-2xl border border-foreground/10 bg-raised/80 p-5 shadow-lg shadow-black/10 transition duration-200 hover:-translate-y-1 hover:border-sky-300/45 hover:bg-surface-hover hover:shadow-xl hover:shadow-black/20" style={{ animationDelay: `${index * 60}ms` }}>
                    <span className={`mt-0.5 h-11 w-11 shrink-0 rounded-2xl ${workspaceColors[index % workspaceColors.length]} shadow-lg shadow-black/20`} />
                    <span className="min-w-0 pr-5">
                      <span className="block truncate font-semibold">{workspace.name}</span>
                      <span className="mt-1.5 block truncate text-sm text-foreground/50">{workspace.description || t('home.noDescription')}</span>
                      {user?.id === workspace.ownerId && <span className="mt-3 inline-flex rounded-md bg-sky-400/10 px-2 py-1 text-[11px] font-semibold tracking-wide text-sky-300">OWNER</span>}
                    </span>
                    <span className="absolute right-5 top-5 text-lg text-foreground/30 transition duration-200 group-hover:translate-x-0.5 group-hover:text-sky-300" aria-hidden="true">→</span>
                  </Link>
                ))}
              </div>
            )}
          </section>
        </main>
      </div>
    </div>
  );
}
