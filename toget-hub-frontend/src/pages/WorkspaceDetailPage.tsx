import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import { useAppDispatch } from '@/app/hooks';
import { logout } from '@/features/auth/authSlice';
import type { User } from '@/types';
import { useTranslation } from 'react-i18next';
import ThemeToggle from '@/components/common/ThemeToggle';
import LanguageToggle from '@/components/common/LanguageToggle';
import { dateLocale } from '@/i18n';

interface Workspace { id: number; name: string; description: string | null; ownerId: number; ownerName: string; createdAt: string; }
interface Member { userId: number; name: string; email: string; role: 'OWNER' | 'MEMBER'; joinedAt: string; }
interface Project { id: number; workspaceId: number; name: string; description: string | null; ownerId: number; ownerName: string; }
interface WorkspaceDetailResponse { workspace: Workspace; members: Member[]; }

type WorkspaceView = 'summary' | 'projects' | 'members' | 'workspace-info';
const navigation: Array<{ id: WorkspaceView; labelKey: string }> = [
  { id: 'summary', labelKey: 'workspace.navSummary' },
  { id: 'projects', labelKey: 'common.project' },
  { id: 'members', labelKey: 'common.members' },
  { id: 'workspace-info', labelKey: 'workspace.navInfo' },
];

function errorMessage(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error) ? error.response?.data?.message ?? fallback : fallback;
}

export default function WorkspaceDetailPage() {
  const { t } = useTranslation();
  const { workspaceId } = useParams();
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const [workspace, setWorkspace] = useState<Workspace | null>(null);
  const [members, setMembers] = useState<Member[]>([]);
  const [projects, setProjects] = useState<Project[]>([]);
  const [user, setUser] = useState<User | null>(null);
  const [view, setView] = useState<WorkspaceView>('summary');
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [isProjectFormOpen, setIsProjectFormOpen] = useState(false);
  const [isInviteFormOpen, setIsInviteFormOpen] = useState(false);
  const [projectName, setProjectName] = useState('');
  const [projectDescription, setProjectDescription] = useState('');
  const [inviteEmail, setInviteEmail] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const loadWorkspace = useCallback(async () => {
    if (!workspaceId) return;
    setIsLoading(true);
    setError(null);
    try {
      const [detailResponse, projectResponse, userResponse] = await Promise.all([
        cachedGet<WorkspaceDetailResponse>(`/workspaces/${workspaceId}`),
        cachedGet<Project[]>(`/workspaces/${workspaceId}/projects`),
        cachedGet<User>('/users/me'),
      ]);
      setWorkspace(detailResponse.data.workspace);
      setMembers(detailResponse.data.members);
      setProjects(projectResponse.data);
      setUser(userResponse.data);
    } catch (requestError) {
      setError(errorMessage(requestError, t('workspace.loadFailed')));
    } finally {
      setIsLoading(false);
    }
  }, [workspaceId, t]);

  useEffect(() => { void loadWorkspace(); }, [loadWorkspace]);

  const isOwner = user?.id === workspace?.ownerId;

  const handleLogout = async () => { await dispatch(logout()); navigate('/login'); };

  const handleCreateProject = async (event: FormEvent) => {
    event.preventDefault();
    if (!workspaceId || !projectName.trim() || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try {
      const { data } = await axiosInstance.post<Project>(`/workspaces/${workspaceId}/projects`, { name: projectName.trim(), description: projectDescription.trim() });
      setProjects((current) => [...current, data]);
      setProjectName(''); setProjectDescription(''); setIsProjectFormOpen(false); setNotice(t('workspace.projectCreated'));
    } catch (requestError) { setError(errorMessage(requestError, t('workspace.projectCreateFailed'))); }
    finally { setIsSubmitting(false); }
  };

  const handleInvite = async (event: FormEvent) => {
    event.preventDefault();
    if (!workspaceId || !inviteEmail.trim() || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try {
      const { data } = await axiosInstance.post<{ inviteUrl: string }>(`/workspaces/${workspaceId}/invitations`, { email: inviteEmail.trim() });
      await navigator.clipboard?.writeText(data.inviteUrl);
      setInviteEmail(''); setIsInviteFormOpen(false); setNotice(t('workspace.inviteCopied'));
    } catch (requestError) { setError(errorMessage(requestError, t('workspace.inviteFailed'))); }
    finally { setIsSubmitting(false); }
  };

  const handleDelete = async () => {
    if (!workspace || !window.confirm(t('workspace.deleteConfirm', { name: workspace.name }))) return;
    try { await axiosInstance.delete(`/workspaces/${workspace.id}`); navigate('/dashboard'); }
    catch (requestError) { setError(errorMessage(requestError, t('workspace.deleteFailed'))); }
  };

  if (isLoading) return <main className="min-h-screen bg-canvas p-10 text-center text-sm text-foreground/55">{t('workspace.loading')}</main>;
  if (!workspace) return <main className="min-h-screen bg-canvas p-10 text-center text-sm text-red-300">{error ?? t('workspace.notFound')}</main>;

  const projectPreview = projects.slice(0, 3);
  const memberPreview = members.slice(0, 4);
  const sectionKey = navigation.find((item) => item.id === view)?.labelKey;
  const sectionTitle = sectionKey ? t(sectionKey) : undefined;

  return (
    <div className="min-h-screen bg-canvas text-foreground">
      <header className="flex h-20 items-center justify-between border-b border-foreground/10 px-6 lg:px-8">
        <Link to="/dashboard"><img src="/brand/togethub-logo.svg" alt={t('common.homeAlt')} className="h-auto w-44" /></Link>
        <div className="flex items-center gap-2"><ThemeToggle /><LanguageToggle /><Link to="/dashboard" className="rounded-xl px-3 py-2 text-sm font-medium text-foreground/65 transition hover:bg-foreground/5 hover:text-foreground">{t('common.homeNav')}</Link><Link to="/profile" className="rounded-xl px-3 py-2 text-sm font-medium text-foreground/65 transition hover:bg-foreground/5 hover:text-foreground">{t('common.myProfile')}</Link><button type="button" onClick={handleLogout} className="rounded-xl border border-foreground/15 bg-foreground/5 px-3.5 py-2 text-sm font-medium text-foreground/80 transition hover:bg-pink-400/10 hover:text-foreground">{t('common.logout')}</button></div>
      </header>

      <div className="mx-auto flex max-w-[1440px] gap-8 px-6 py-8 lg:py-10">
        <aside className="hidden h-fit w-64 shrink-0 rounded-2xl border border-foreground/10 bg-surface/70 p-3 shadow-xl shadow-black/10 lg:sticky lg:top-6 lg:block">
          <p className="px-3 pb-2 pt-2 text-xs font-semibold tracking-wide text-sky-300">WORKSPACE</p>
          <p className="truncate px-3 pb-5 text-sm font-semibold">{workspace.name}</p>
          <nav className="space-y-1 text-sm">{navigation.map(({ id, labelKey }) => {
            const label = t(labelKey);
            const isActive = view === id;
            return <button key={id} type="button" onClick={() => setView(id)} aria-current={isActive ? 'page' : undefined} className={`block w-full rounded-xl px-3 py-2.5 text-left font-medium transition focus:outline-none focus:ring-2 focus:ring-sky-300/60 ${isActive ? 'bg-foreground/10 text-foreground' : 'text-foreground/65 hover:bg-foreground/5 hover:text-foreground'}`}>{id === 'members' ? `${label} ${members.length}` : label}</button>;
          })}</nav>
        </aside>

        <main className="min-w-0 flex-1 seed-page-enter">
          <div className="mb-6 flex items-center gap-3 text-sm text-foreground/40" style={{ marginBottom: '24px' }}><span>{workspace.name}</span><span>/</span><strong className="font-medium text-sky-300">{sectionTitle}</strong></div>
          {error && <p role="alert" className="mb-5 rounded-xl border border-red-300/25 bg-red-400/10 px-4 py-3 text-sm text-red-200">{error} <button type="button" onClick={() => void loadWorkspace()} className="ml-1 underline underline-offset-2">{t('common.retry')}</button></p>}
          {notice && <p role="status" className="mb-5 rounded-xl border border-sky-300/25 bg-sky-400/10 px-4 py-3 text-sm text-sky-100">{notice}</p>}

          {view === 'summary' && <section className="flex flex-col" style={{ gap: '24px' }}>
            <div className="rounded-2xl border border-foreground/10 bg-surface/70 p-7 shadow-xl shadow-black/10 lg:p-9"><p className="text-xs font-semibold tracking-wide text-sky-300">WORKSPACE OVERVIEW</p><div className="mt-3 flex flex-wrap items-start justify-between gap-4"><div><h1 className="text-3xl font-semibold tracking-[-0.03em]">{workspace.name}</h1><p className="mt-3 max-w-2xl text-sm leading-6 text-foreground/55">{workspace.description || t('workspace.noDescription')}</p></div>{isOwner && <span className="rounded-lg bg-sky-400/10 px-2.5 py-1.5 text-xs font-semibold text-sky-300">OWNER</span>}</div></div>
            <div className="grid gap-4 sm:grid-cols-3"><button type="button" onClick={() => setView('projects')} className="rounded-2xl border border-foreground/10 bg-raised/80 p-5 text-left transition hover:-translate-y-0.5 hover:border-sky-300/45"><span className="text-xs text-foreground/45">{t('common.project')}</span><strong className="mt-2 block text-3xl">{projects.length}</strong><span className="mt-3 block text-sm text-sky-300">{t('workspace.viewAllProjects')}</span></button><button type="button" onClick={() => setView('members')} className="rounded-2xl border border-foreground/10 bg-raised/80 p-5 text-left transition hover:-translate-y-0.5 hover:border-sky-300/45"><span className="text-xs text-foreground/45">{t('common.members')}</span><strong className="mt-2 block text-3xl">{members.length}</strong><span className="mt-3 block text-sm text-sky-300">{t('workspace.viewAllMembers')}</span></button><button type="button" onClick={() => setView('workspace-info')} className="rounded-2xl border border-foreground/10 bg-raised/80 p-5 text-left transition hover:-translate-y-0.5 hover:border-sky-300/45"><span className="text-xs text-foreground/45">{t('common.owner')}</span><strong className="mt-2 block truncate text-xl">{workspace.ownerName}</strong><span className="mt-3 block text-sm text-sky-300">{t('workspace.viewInfo')}</span></button></div>
          <div className="grid gap-6 lg:grid-cols-2"><section className="rounded-2xl border border-foreground/10 bg-surface/70 p-6"><div className="flex items-center justify-between"><h2 className="font-semibold">{t('workspace.recentProjects')}</h2><button type="button" onClick={() => setView('projects')} className="text-sm font-medium text-sky-300">{t('common.seeAll')}</button></div><div className="mt-4 divide-y divide-foreground/10">{projectPreview.length ? projectPreview.map((project) => <Link key={project.id} to={`/projects/${project.id}`} className="flex items-center justify-between gap-3 py-3 text-sm transition hover:text-sky-300"><span className="truncate font-medium">{project.name}</span><span className="text-foreground/35">→</span></Link>) : <p className="py-6 text-sm text-foreground/45">{t('workspace.noProjects')}</p>}</div></section><section className="rounded-2xl border border-foreground/10 bg-surface/70 p-6"><div className="flex items-center justify-between"><h2 className="font-semibold">{t('workspace.joinedMembers')}</h2><button type="button" onClick={() => setView('members')} className="text-sm font-medium text-sky-300">{t('common.seeAll')}</button></div><div className="mt-4 space-y-3">{memberPreview.map((member) => <div key={member.userId} className="flex items-center gap-3"><span className="flex shrink-0 items-center justify-center rounded-full bg-foreground/10 text-xs font-semibold text-sky-300" style={{ width: '32px', minWidth: '32px', height: '32px', minHeight: '32px', borderRadius: '9999px' }}>{member.name.slice(0, 1)}</span><span className="min-w-0 flex-1 truncate text-sm">{member.name}</span><span className="text-xs text-foreground/40">{member.role}</span></div>)}</div></section></div>
          </section>}

          {view === 'projects' && <section className="seed-page-enter"><div className="flex flex-wrap items-end justify-between gap-4"><div><p className="text-xs font-semibold tracking-wide text-sky-300">PROJECTS</p><h1 className="mt-2 text-3xl font-semibold">{t('common.project')}</h1><p className="mt-2 text-sm text-foreground/50">{t('workspace.projectsDesc')}</p></div>{isOwner && <button type="button" onClick={() => setIsProjectFormOpen((open) => !open)} className="inline-flex h-10 items-center gap-2 rounded-xl bg-[#38bdf8] px-4 text-sm font-semibold text-inverse shadow-lg shadow-sky-950/30 transition hover:-translate-y-0.5 hover:bg-[#5ac8fa]"><span className="text-lg leading-none">+</span> {t('workspace.addProject')}</button>}</div>{isProjectFormOpen && <form onSubmit={handleCreateProject} className="mt-6 grid gap-3 rounded-2xl border border-sky-300/25 bg-raised p-5 md:grid-cols-[1fr_1fr_auto]"><input value={projectName} onChange={(event) => setProjectName(event.target.value)} maxLength={100} placeholder={t('workspace.projectNamePlaceholder')} className="h-10 rounded-xl border border-foreground/10 bg-surface px-3 text-sm placeholder:text-foreground/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" required /><input value={projectDescription} onChange={(event) => setProjectDescription(event.target.value)} placeholder={t('common.descriptionOptional')} className="h-10 rounded-xl border border-foreground/10 bg-surface px-3 text-sm placeholder:text-foreground/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" /><button type="submit" disabled={isSubmitting} className="h-10 rounded-xl bg-foreground px-5 text-sm font-semibold text-inverse-canvas disabled:opacity-50">{isSubmitting ? t('common.creating') : t('common.create')}</button></form>}{projects.length === 0 ? <div className="mt-6 flex min-h-52 flex-col items-center justify-center rounded-2xl border border-dashed border-foreground/15 bg-surface/45 px-6 py-12 text-center"><span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-sky-400/10 text-2xl text-sky-300">+</span><p className="mt-4 text-base font-semibold text-foreground/80">{t('workspace.noProjectsTitle')}</p><p className="mt-1 text-sm text-foreground/45">{t('workspace.noProjectsDesc')}</p>{isOwner && <button type="button" onClick={() => setIsProjectFormOpen(true)} className="mt-5 rounded-xl border border-sky-300/30 px-4 py-2 text-sm font-semibold text-sky-300 transition hover:bg-sky-400/10">{t('workspace.firstProject')}</button>}</div> : <div className="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-3">{projects.map((project, index) => <Link key={project.id} to={`/projects/${project.id}`} className="seed-card-enter group relative min-h-44 rounded-2xl border border-foreground/10 bg-raised/80 p-5 shadow-lg shadow-black/10 transition hover:-translate-y-1 hover:border-sky-300/45 hover:bg-surface-hover" style={{ animationDelay: `${index * 60}ms` }}><p className="font-semibold">{project.name}</p><p className="mt-2 text-sm leading-6 text-foreground/50">{project.description || t('project.noDescription')}</p><p className="mt-4 text-xs text-foreground/35">{t('workspace.projectOwner', { name: project.ownerName })}</p><span className="absolute right-5 top-5 text-lg text-foreground/30 group-hover:text-sky-300">→</span></Link>)}</div>}</section>}

          {view === 'members' && <section className="seed-page-enter rounded-2xl border border-foreground/10 bg-surface/70 p-6 shadow-xl shadow-black/10 lg:p-8"><div className="flex flex-wrap items-end justify-between gap-4"><div><p className="text-xs font-semibold tracking-wide text-sky-300">MEMBERS</p><h1 className="mt-2 text-3xl font-semibold">{t('common.members')} {members.length}</h1><p className="mt-2 text-sm text-foreground/50">{t('workspace.membersDesc')}</p></div>{isOwner && <button type="button" onClick={() => setIsInviteFormOpen((open) => !open)} className="rounded-xl bg-foreground/5 px-3.5 py-2 text-sm font-semibold text-sky-300 transition hover:bg-sky-400/10">{t('workspace.inviteMember')}</button>}</div>{isInviteFormOpen && <form onSubmit={handleInvite} className="mt-6 flex gap-2 rounded-xl bg-raised p-3"><input type="email" value={inviteEmail} onChange={(event) => setInviteEmail(event.target.value)} placeholder={t('workspace.inviteEmailPlaceholder')} className="h-10 min-w-0 flex-1 rounded-lg border border-foreground/10 bg-surface px-3 text-sm placeholder:text-foreground/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" required /><button type="submit" disabled={isSubmitting} className="rounded-lg bg-foreground px-4 text-sm font-semibold text-inverse-canvas disabled:opacity-50">{t('workspace.createInviteLink')}</button></form>}<ul className="mt-6 space-y-3">{members.map((member) => <li key={member.userId} className="flex items-center justify-between gap-4 rounded-xl border border-foreground/10 bg-foreground/[0.02] px-4" style={{ paddingTop: '16px', paddingBottom: '16px' }}><div className="flex min-w-0 items-center gap-4"><span className="flex shrink-0 items-center justify-center rounded-full bg-foreground/10 text-base font-semibold text-sky-300" style={{ width: '48px', minWidth: '48px', height: '48px', minHeight: '48px', borderRadius: '9999px' }}>{member.name.slice(0, 1)}</span><span className="min-w-0"><span className="block truncate font-semibold">{member.name}</span><span className="mt-1 block truncate text-sm text-foreground/45">{member.email}</span></span></div><span className={`rounded-lg px-2.5 py-1.5 text-xs font-semibold ${member.role === 'OWNER' ? 'bg-sky-400/10 text-sky-300' : 'bg-foreground/5 text-foreground/55'}`}>{member.role}</span></li>)}</ul></section>}

          {view === 'workspace-info' && <section className="seed-page-enter space-y-6"><div className="rounded-2xl border border-foreground/10 bg-surface/70 p-7 shadow-xl shadow-black/10 lg:p-9"><p className="text-xs font-semibold tracking-wide text-sky-300">WORKSPACE INFORMATION</p><h1 className="mt-2 text-3xl font-semibold">{t('workspace.navInfo')}</h1><dl className="mt-8 divide-y divide-foreground/10"><div className="grid gap-2 py-5 sm:grid-cols-[180px_1fr]"><dt className="text-sm text-foreground/45">{t('common.name')}</dt><dd className="font-medium">{workspace.name}</dd></div><div className="grid gap-2 py-5 sm:grid-cols-[180px_1fr]"><dt className="text-sm text-foreground/45">{t('common.description')}</dt><dd className="leading-6 text-foreground/75">{workspace.description || t('workspace.infoNoDescription')}</dd></div><div className="grid gap-2 py-5 sm:grid-cols-[180px_1fr]"><dt className="text-sm text-foreground/45">{t('common.owner')}</dt><dd>{workspace.ownerName}</dd></div><div className="grid gap-2 py-5 sm:grid-cols-[180px_1fr]"><dt className="text-sm text-foreground/45">{t('common.createdAt')}</dt><dd>{new Date(workspace.createdAt).toLocaleDateString(dateLocale())}</dd></div></dl></div>{isOwner && <div className="rounded-2xl border border-red-300/20 bg-red-400/5 p-6"><h2 className="font-semibold text-red-100">{t('common.dangerZone')}</h2><p className="mt-2 text-sm text-red-100/60">{t('workspace.dangerDesc')}</p><button type="button" onClick={handleDelete} className="mt-5 rounded-xl border border-red-300/25 px-3.5 py-2 text-sm font-semibold text-red-200 transition hover:bg-red-400/10">{t('workspace.deleteWorkspace')}</button></div>}</section>}
        </main>
      </div>
    </div>
  );
}
