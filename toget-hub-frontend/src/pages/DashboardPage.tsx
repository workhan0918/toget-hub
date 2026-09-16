import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import axios from 'axios';
import { useAppDispatch } from '@/app/hooks';
import axiosInstance from '@/api/axiosInstance';
import { logout } from '@/features/auth/authSlice';
import type { User } from '@/types';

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

export default function DashboardPage() {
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

  const loadHome = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const [userResponse, workspaceResponse] = await Promise.all([
        axiosInstance.get<User>('/users/me'),
        axiosInstance.get<Workspace[]>('/workspaces'),
      ]);
      setUser(userResponse.data);
      setWorkspaces(workspaceResponse.data);
    } catch (requestError) {
      if (axios.isAxiosError<{ message?: string }>(requestError)) {
        setError(requestError.response?.data?.message ?? '홈 정보를 불러오지 못했습니다.');
      } else {
        setError('홈 정보를 불러오지 못했습니다.');
      }
    } finally {
      setIsLoading(false);
    }
  }, []);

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
        setError(requestError.response?.data?.message ?? '워크스페이스를 생성하지 못했습니다.');
      } else {
        setError('워크스페이스를 생성하지 못했습니다.');
      }
    } finally {
      setIsCreating(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#181b34] text-white">
      <header className="flex h-20 items-center justify-between border-b border-white/10 px-8">
        <img
          src="/brand/togethub-logo.svg"
          alt="toget'hub"
          className="block"
          style={{ width: '240px', maxWidth: '240px', height: 'auto' }}
        />
        <button
          type="button"
          onClick={handleLogout}
          className="rounded-lg border border-white/15 bg-white/5 px-4 py-2 text-sm font-medium text-white/80 transition hover:border-pink-400/50 hover:bg-pink-400/10 hover:text-white"
        >
          로그아웃 <span aria-hidden="true">→</span>
        </button>
      </header>

      <div className="mx-auto flex max-w-[1440px] gap-8 px-6 py-8 lg:py-10">
        <aside className="hidden h-fit w-64 shrink-0 rounded-2xl border border-white/10 bg-[#15172d]/70 p-3 shadow-xl shadow-black/10 lg:sticky lg:top-6 lg:block">
          <p className="px-3 pb-4 pt-2 text-sm font-semibold">{user?.name ?? '나'}의 워크스페이스</p>
          <nav className="space-y-1 text-sm text-white/65">
            <Link className="block rounded-xl bg-white/10 px-3 py-2.5 font-medium text-white transition" to="/dashboard">홈</Link>
            <p className="px-3 pb-2 pt-6 text-xs font-semibold tracking-wide text-white/35">워크스페이스</p>
            {workspaces.map((workspace) => (
              <Link key={workspace.id} className="block truncate rounded-xl px-3 py-2.5 transition hover:bg-white/5 hover:text-white" to={`/workspaces/${workspace.id}`}>
                {workspace.name}
              </Link>
            ))}
          </nav>
        </aside>

        <main className="min-w-0 flex-1 seed-page-enter">
          <div className="rounded-2xl border border-white/10 bg-[#15172d]/70 px-7 py-7 shadow-xl shadow-black/10 lg:px-9">
            <p className="text-xs font-semibold tracking-wide text-sky-300">WORKSPACE HOME</p>
            <h1 className="mt-2 text-2xl font-semibold tracking-[-0.02em]">좋은 하루예요, {user?.name ?? '회원'}님!</h1>
            <p className="mt-2 text-sm text-white/55">최근 워크스페이스와 프로젝트에 빠르게 접근하세요.</p>
          </div>

          <section className="mt-10" aria-labelledby="workspace-heading">
            <div className="mb-5 flex items-center justify-between">
              <div>
                <h2 id="workspace-heading" className="text-lg font-semibold">나의 워크스페이스</h2>
                <p className="mt-1 text-sm text-white/45">참여 중인 워크스페이스를 선택해 작업을 이어가세요.</p>
              </div>
              <button
                type="button"
                onClick={() => setIsCreateOpen((open) => !open)}
                className="inline-flex items-center gap-2 rounded-xl bg-[#38bdf8] px-4 py-2.5 text-sm font-semibold text-[#10132b] shadow-lg shadow-sky-950/30 transition duration-200 hover:-translate-y-0.5 hover:bg-[#5ac8fa] focus:outline-none focus:ring-2 focus:ring-sky-300 focus:ring-offset-2 focus:ring-offset-[#181b34]"
              >
                <span className="text-lg leading-none" aria-hidden="true">+</span>
                워크스페이스 생성
              </button>
            </div>

            {isCreateOpen && (
              <form onSubmit={handleCreateWorkspace} className="seed-page-enter mb-5 grid gap-3 rounded-2xl border border-sky-300/25 bg-[#1b1e3a] p-5 md:grid-cols-[1fr_1fr_auto]">
                <input value={workspaceName} onChange={(event) => setWorkspaceName(event.target.value)} maxLength={100} placeholder="워크스페이스 이름" className="h-10 rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm text-white placeholder:text-white/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" required />
                <input value={description} onChange={(event) => setDescription(event.target.value)} placeholder="설명 (선택)" className="h-10 rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm text-white placeholder:text-white/35 focus:outline-none focus:ring-2 focus:ring-sky-300/60" />
                <button type="submit" disabled={isCreating} className="h-10 rounded-xl bg-white px-5 text-sm font-semibold text-[#181b34] transition hover:bg-white/90 disabled:opacity-50">{isCreating ? '생성 중...' : '생성하기'}</button>
              </form>
            )}

            {error && <p role="alert" className="mb-4 text-sm text-red-300">{error} <button type="button" onClick={() => void loadHome()} className="underline underline-offset-2">다시 시도</button></p>}

            {isLoading ? (
              <p className="py-10 text-center text-sm text-white/50">워크스페이스를 불러오는 중...</p>
            ) : workspaces.length === 0 ? (
              <p className="rounded-2xl border border-dashed border-white/15 py-12 text-center text-sm text-white/50">아직 참여 중인 워크스페이스가 없습니다.</p>
            ) : (
              <div className="grid gap-4 md:grid-cols-2">
                {workspaces.map((workspace, index) => (
                  <Link key={workspace.id} to={`/workspaces/${workspace.id}`} className="seed-card-enter group relative flex min-h-36 items-start gap-4 overflow-hidden rounded-2xl border border-white/10 bg-[#1b1e3a]/80 p-5 shadow-lg shadow-black/10 transition duration-200 hover:-translate-y-1 hover:border-sky-300/45 hover:bg-[#202444] hover:shadow-xl hover:shadow-black/20" style={{ animationDelay: `${index * 60}ms` }}>
                    <span className={`mt-0.5 h-11 w-11 shrink-0 rounded-2xl ${workspaceColors[index % workspaceColors.length]} shadow-lg shadow-black/20`} />
                    <span className="min-w-0 pr-5">
                      <span className="block truncate font-semibold">{workspace.name}</span>
                      <span className="mt-1.5 block truncate text-sm text-white/50">{workspace.description || '설명이 없는 워크스페이스입니다.'}</span>
                      {user?.id === workspace.ownerId && <span className="mt-3 inline-flex rounded-md bg-sky-400/10 px-2 py-1 text-[11px] font-semibold tracking-wide text-sky-300">OWNER</span>}
                    </span>
                    <span className="absolute right-5 top-5 text-lg text-white/30 transition duration-200 group-hover:translate-x-0.5 group-hover:text-sky-300" aria-hidden="true">→</span>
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
