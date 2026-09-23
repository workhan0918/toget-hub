import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import { useAppDispatch } from '@/app/hooks';
import { logout } from '@/features/auth/authSlice';
import type { User } from '@/types';

interface Workspace { id: number; name: string; description: string | null; ownerId: number; ownerName: string; createdAt: string; }
interface Member { userId: number; name: string; email: string; role: 'OWNER' | 'MEMBER'; joinedAt: string; }
interface Project { id: number; workspaceId: number; name: string; description: string | null; ownerId: number; ownerName: string; }
interface WorkspaceDetailResponse { workspace: Workspace; members: Member[]; }

type WorkspaceView = 'summary' | 'projects' | 'members' | 'workspace-info';
const navigation: Array<{ id: WorkspaceView; label: string }> = [
  { id: 'summary', label: '요약' },
  { id: 'projects', label: '프로젝트' },
  { id: 'members', label: '멤버' },
  { id: 'workspace-info', label: '워크스페이스 정보' },
];

function errorMessage(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error) ? error.response?.data?.message ?? fallback : fallback;
}

export default function WorkspaceDetailPage() {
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
      setError(errorMessage(requestError, '워크스페이스 정보를 불러오지 못했습니다.'));
    } finally {
      setIsLoading(false);
    }
  }, [workspaceId]);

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
      setProjectName(''); setProjectDescription(''); setIsProjectFormOpen(false); setNotice('프로젝트를 만들었습니다.');
    } catch (requestError) { setError(errorMessage(requestError, '프로젝트를 만들지 못했습니다.')); }
    finally { setIsSubmitting(false); }
  };

  const handleInvite = async (event: FormEvent) => {
    event.preventDefault();
    if (!workspaceId || !inviteEmail.trim() || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try {
      const { data } = await axiosInstance.post<{ inviteUrl: string }>(`/workspaces/${workspaceId}/invitations`, { email: inviteEmail.trim() });
      await navigator.clipboard?.writeText(data.inviteUrl);
      setInviteEmail(''); setIsInviteFormOpen(false); setNotice('초대 링크를 복사했습니다. 팀원에게 전달해 주세요.');
    } catch (requestError) { setError(errorMessage(requestError, '초대 링크를 만들지 못했습니다.')); }
    finally { setIsSubmitting(false); }
  };

  const handleDelete = async () => {
    if (!workspace || !window.confirm(`“${workspace.name}” 워크스페이스를 삭제할까요? 이 작업은 되돌릴 수 없습니다.`)) return;
    try { await axiosInstance.delete(`/workspaces/${workspace.id}`); navigate('/dashboard'); }
    catch (requestError) { setError(errorMessage(requestError, '워크스페이스를 삭제하지 못했습니다.')); }
  };

  if (isLoading) return <main className="min-h-screen bg-[#181b34] p-10 text-center text-sm text-white/55">워크스페이스를 불러오는 중...</main>;
  if (!workspace) return <main className="min-h-screen bg-[#181b34] p-10 text-center text-sm text-red-300">{error ?? '워크스페이스를 찾을 수 없습니다.'}</main>;

  const projectPreview = projects.slice(0, 3);
  const memberPreview = members.slice(0, 4);
  const sectionTitle = navigation.find((item) => item.id === view)?.label;

  return (
    <div className="min-h-screen bg-[#181b34] text-white">
      <header className="flex h-20 items-center justify-between border-b border-white/10 px-6 lg:px-8">
        <Link to="/dashboard"><img src="/brand/togethub-logo.svg" alt="toget'hub 홈" className="h-auto w-44" /></Link>
        <div className="flex items-center gap-2"><Link to="/dashboard" className="rounded-xl px-3 py-2 text-sm font-medium text-white/65 transition hover:bg-white/5 hover:text-white">홈</Link><Link to="/profile" className="rounded-xl px-3 py-2 text-sm font-medium text-white/65 transition hover:bg-white/5 hover:text-white">내 프로필</Link><button type="button" onClick={handleLogout} className="rounded-xl border border-white/15 bg-white/5 px-3.5 py-2 text-sm font-medium text-white/80 transition hover:bg-pink-400/10 hover:text-white">로그아웃</button></div>
      </header>

      <div className="mx-auto flex max-w-[1440px] gap-8 px-6 py-8 lg:py-10">
        <aside className="hidden h-fit w-64 shrink-0 rounded-2xl border border-white/10 bg-[#15172d]/70 p-3 shadow-xl shadow-black/10 lg:sticky lg:top-6 lg:block">
          <p className="px-3 pb-2 pt-2 text-xs font-semibold tracking-wide text-sky-300">WORKSPACE</p>
          <p className="truncate px-3 pb-5 text-sm font-semibold">{workspace.name}</p>
          <nav className="space-y-1 text-sm">{navigation.map(({ id, label }) => {
            const isActive = view === id;
            return <button key={id} type="button" onClick={() => setView(id)} aria-current={isActive ? 'page' : undefined} className={`block w-full rounded-xl px-3 py-2.5 text-left font-medium transition focus:outline-none focus:ring-2 focus:ring-sky-300/60 ${isActive ? 'bg-white/10 text-white' : 'text-white/65 hover:bg-white/5 hover:text-white'}`}>{id === 'members' ? `${label} ${members.length}` : label}</button>;
          })}</nav>
        </aside>

        <main className="min-w-0 flex-1 seed-page-enter">
          <div className="mb-6 flex items-center gap-3 text-sm text-white/40" style={{ marginBottom: '24px' }}><span>{workspace.name}</span><span>/</span><strong className="font-medium text-sky-300">{sectionTitle}</strong></div>
          {error && <p role="alert" className="mb-5 rounded-xl border border-red-300/25 bg-red-400/10 px-4 py-3 text-sm text-red-200">{error} <button type="button" onClick={() => void loadWorkspace()} className="ml-1 underline underline-offset-2">다시 시도</button></p>}
          {notice && <p role="status" className="mb-5 rounded-xl border border-sky-300/25 bg-sky-400/10 px-4 py-3 text-sm text-sky-100">{notice}</p>}

          {view === 'summary' && <section className="flex flex-col" style={{ gap: '24px' }}>
            <div className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-7 shadow-xl shadow-black/10 lg:p-9"><p className="text-xs font-semibold tracking-wide text-sky-300">WORKSPACE OVERVIEW</p><div className="mt-3 flex flex-wrap items-start justify-between gap-4"><div><h1 className="text-3xl font-semibold tracking-[-0.03em]">{workspace.name}</h1><p className="mt-3 max-w-2xl text-sm leading-6 text-white/55">{workspace.description || '아직 워크스페이스 설명이 없습니다.'}</p></div>{isOwner && <span className="rounded-lg bg-sky-400/10 px-2.5 py-1.5 text-xs font-semibold text-sky-300">OWNER</span>}</div></div>
            <div className="grid gap-4 sm:grid-cols-3"><button type="button" onClick={() => setView('projects')} className="rounded-2xl border border-white/10 bg-[#1b1e3a]/80 p-5 text-left transition hover:-translate-y-0.5 hover:border-sky-300/45"><span className="text-xs text-white/45">프로젝트</span><strong className="mt-2 block text-3xl">{projects.length}</strong><span className="mt-3 block text-sm text-sky-300">프로젝트 전체 보기 →</span></button><button type="button" onClick={() => setView('members')} className="rounded-2xl border border-white/10 bg-[#1b1e3a]/80 p-5 text-left transition hover:-translate-y-0.5 hover:border-sky-300/45"><span className="text-xs text-white/45">멤버</span><strong className="mt-2 block text-3xl">{members.length}</strong><span className="mt-3 block text-sm text-sky-300">멤버 전체 보기 →</span></button><button type="button" onClick={() => setView('workspace-info')} className="rounded-2xl border border-white/10 bg-[#1b1e3a]/80 p-5 text-left transition hover:-translate-y-0.5 hover:border-sky-300/45"><span className="text-xs text-white/45">소유자</span><strong className="mt-2 block truncate text-xl">{workspace.ownerName}</strong><span className="mt-3 block text-sm text-sky-300">정보 자세히 보기 →</span></button></div>
          <div className="grid gap-6 lg:grid-cols-2"><section className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6"><div className="flex items-center justify-between"><h2 className="font-semibold">최근 프로젝트</h2><button type="button" onClick={() => setView('projects')} className="text-sm font-medium text-sky-300">전체 보기</button></div><div className="mt-4 divide-y divide-white/10">{projectPreview.length ? projectPreview.map((project) => <Link key={project.id} to={`/projects/${project.id}`} className="flex items-center justify-between gap-3 py-3 text-sm transition hover:text-sky-300"><span className="truncate font-medium">{project.name}</span><span className="text-white/35">→</span></Link>) : <p className="py-6 text-sm text-white/45">아직 프로젝트가 없습니다.</p>}</div></section><section className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6"><div className="flex items-center justify-between"><h2 className="font-semibold">참여 멤버</h2><button type="button" onClick={() => setView('members')} className="text-sm font-medium text-sky-300">전체 보기</button></div><div className="mt-4 space-y-3">{memberPreview.map((member) => <div key={member.userId} className="flex items-center gap-3"><span className="flex shrink-0 items-center justify-center rounded-full bg-white/10 text-xs font-semibold text-sky-300" style={{ width: '32px', minWidth: '32px', height: '32px', minHeight: '32px', borderRadius: '9999px' }}>{member.name.slice(0, 1)}</span><span className="min-w-0 flex-1 truncate text-sm">{member.name}</span><span className="text-xs text-white/40">{member.role}</span></div>)}</div></section></div>
          </section>}

          {view === 'projects' && <section className="seed-page-enter"><div className="flex flex-wrap items-end justify-between gap-4"><div><p className="text-xs font-semibold tracking-wide text-sky-300">PROJECTS</p><h1 className="mt-2 text-3xl font-semibold">프로젝트</h1><p className="mt-2 text-sm text-white/50">이 워크스페이스의 모든 프로젝트입니다.</p></div>{isOwner && <button type="button" onClick={() => setIsProjectFormOpen((open) => !open)} className="inline-flex h-10 items-center gap-2 rounded-xl bg-[#38bdf8] px-4 text-sm font-semibold text-[#10132b] shadow-lg shadow-sky-950/30 transition hover:-translate-y-0.5 hover:bg-[#5ac8fa]"><span className="text-lg leading-none">+</span> 프로젝트 추가</button>}</div>{isProjectFormOpen && <form onSubmit={handleCreateProject} className="mt-6 grid gap-3 rounded-2xl border border-sky-300/25 bg-[#1b1e3a] p-5 md:grid-cols-[1fr_1fr_auto]"><input value={projectName} onChange={(event) => setProjectName(event.target.value)} maxLength={100} placeholder="프로젝트 이름" className="h-10 rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm placeholder:text-white/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" required /><input value={projectDescription} onChange={(event) => setProjectDescription(event.target.value)} placeholder="설명 (선택)" className="h-10 rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm placeholder:text-white/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" /><button type="submit" disabled={isSubmitting} className="h-10 rounded-xl bg-white px-5 text-sm font-semibold text-[#181b34] disabled:opacity-50">{isSubmitting ? '생성 중...' : '생성하기'}</button></form>}{projects.length === 0 ? <div className="mt-6 flex min-h-52 flex-col items-center justify-center rounded-2xl border border-dashed border-white/15 bg-[#15172d]/45 px-6 py-12 text-center"><span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-sky-400/10 text-2xl text-sky-300">+</span><p className="mt-4 text-base font-semibold text-white/80">아직 프로젝트가 없습니다</p><p className="mt-1 text-sm text-white/45">새 프로젝트를 만들어 팀의 작업을 시작해보세요.</p>{isOwner && <button type="button" onClick={() => setIsProjectFormOpen(true)} className="mt-5 rounded-xl border border-sky-300/30 px-4 py-2 text-sm font-semibold text-sky-300 transition hover:bg-sky-400/10">첫 프로젝트 만들기</button>}</div> : <div className="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-3">{projects.map((project, index) => <Link key={project.id} to={`/projects/${project.id}`} className="seed-card-enter group relative min-h-44 rounded-2xl border border-white/10 bg-[#1b1e3a]/80 p-5 shadow-lg shadow-black/10 transition hover:-translate-y-1 hover:border-sky-300/45 hover:bg-[#202444]" style={{ animationDelay: `${index * 60}ms` }}><p className="font-semibold">{project.name}</p><p className="mt-2 text-sm leading-6 text-white/50">{project.description || '설명이 없는 프로젝트입니다.'}</p><p className="mt-4 text-xs text-white/35">소유자 · {project.ownerName}</p><span className="absolute right-5 top-5 text-lg text-white/30 group-hover:text-sky-300">→</span></Link>)}</div>}</section>}

          {view === 'members' && <section className="seed-page-enter rounded-2xl border border-white/10 bg-[#15172d]/70 p-6 shadow-xl shadow-black/10 lg:p-8"><div className="flex flex-wrap items-end justify-between gap-4"><div><p className="text-xs font-semibold tracking-wide text-sky-300">MEMBERS</p><h1 className="mt-2 text-3xl font-semibold">멤버 {members.length}</h1><p className="mt-2 text-sm text-white/50">워크스페이스에 참여 중인 모든 팀원입니다.</p></div>{isOwner && <button type="button" onClick={() => setIsInviteFormOpen((open) => !open)} className="rounded-xl bg-white/5 px-3.5 py-2 text-sm font-semibold text-sky-300 transition hover:bg-sky-400/10">멤버 초대</button>}</div>{isInviteFormOpen && <form onSubmit={handleInvite} className="mt-6 flex gap-2 rounded-xl bg-[#1b1e3a] p-3"><input type="email" value={inviteEmail} onChange={(event) => setInviteEmail(event.target.value)} placeholder="초대할 팀원의 이메일" className="h-10 min-w-0 flex-1 rounded-lg border border-white/10 bg-[#15172d] px-3 text-sm placeholder:text-white/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" required /><button type="submit" disabled={isSubmitting} className="rounded-lg bg-white px-4 text-sm font-semibold text-[#181b34] disabled:opacity-50">초대 링크 만들기</button></form>}<ul className="mt-6 space-y-3">{members.map((member) => <li key={member.userId} className="flex items-center justify-between gap-4 rounded-xl border border-white/10 bg-white/[0.02] px-4" style={{ paddingTop: '16px', paddingBottom: '16px' }}><div className="flex min-w-0 items-center gap-4"><span className="flex shrink-0 items-center justify-center rounded-full bg-white/10 text-base font-semibold text-sky-300" style={{ width: '48px', minWidth: '48px', height: '48px', minHeight: '48px', borderRadius: '9999px' }}>{member.name.slice(0, 1)}</span><span className="min-w-0"><span className="block truncate font-semibold">{member.name}</span><span className="mt-1 block truncate text-sm text-white/45">{member.email}</span></span></div><span className={`rounded-lg px-2.5 py-1.5 text-xs font-semibold ${member.role === 'OWNER' ? 'bg-sky-400/10 text-sky-300' : 'bg-white/5 text-white/55'}`}>{member.role}</span></li>)}</ul></section>}

          {view === 'workspace-info' && <section className="seed-page-enter space-y-6"><div className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-7 shadow-xl shadow-black/10 lg:p-9"><p className="text-xs font-semibold tracking-wide text-sky-300">WORKSPACE INFORMATION</p><h1 className="mt-2 text-3xl font-semibold">워크스페이스 정보</h1><dl className="mt-8 divide-y divide-white/10"><div className="grid gap-2 py-5 sm:grid-cols-[180px_1fr]"><dt className="text-sm text-white/45">이름</dt><dd className="font-medium">{workspace.name}</dd></div><div className="grid gap-2 py-5 sm:grid-cols-[180px_1fr]"><dt className="text-sm text-white/45">설명</dt><dd className="leading-6 text-white/75">{workspace.description || '등록된 설명이 없습니다.'}</dd></div><div className="grid gap-2 py-5 sm:grid-cols-[180px_1fr]"><dt className="text-sm text-white/45">소유자</dt><dd>{workspace.ownerName}</dd></div><div className="grid gap-2 py-5 sm:grid-cols-[180px_1fr]"><dt className="text-sm text-white/45">생성일</dt><dd>{new Date(workspace.createdAt).toLocaleDateString('ko-KR')}</dd></div></dl></div>{isOwner && <div className="rounded-2xl border border-red-300/20 bg-red-400/5 p-6"><h2 className="font-semibold text-red-100">위험 영역</h2><p className="mt-2 text-sm text-red-100/60">워크스페이스를 삭제하면 관련 멤버와 프로젝트 데이터도 삭제될 수 있습니다.</p><button type="button" onClick={handleDelete} className="mt-5 rounded-xl border border-red-300/25 px-3.5 py-2 text-sm font-semibold text-red-200 transition hover:bg-red-400/10">워크스페이스 삭제</button></div>}</section>}
        </main>
      </div>
    </div>
  );
}
