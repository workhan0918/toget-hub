import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import axios from 'axios';
import { cachedGet } from '@/api/axiosInstance';
import ProjectShell from '@/components/project/ProjectShell';
import type { ProjectDashboard, ProjectDetail } from '@/types/project';

export default function ProjectDashboardPage() {
  const { projectId } = useParams(); const id = Number(projectId);
  const [project, setProject] = useState<ProjectDetail | null>(null);
  const [dashboard, setDashboard] = useState<ProjectDashboard | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => { if (!Number.isFinite(id)) return; void (async () => { try { const [projectResponse, dashboardResponse] = await Promise.all([cachedGet<ProjectDetail>(`/projects/${id}`), cachedGet<ProjectDashboard>(`/projects/${id}/dashboard`)]); setProject(projectResponse.data); setDashboard(dashboardResponse.data); } catch (requestError) { setError(axios.isAxiosError<{ message?: string }>(requestError) ? requestError.response?.data?.message ?? '대시보드를 불러오지 못했습니다.' : '대시보드를 불러오지 못했습니다.'); } finally { setIsLoading(false); } })(); }, [id]);
  if (isLoading) return <main className="min-h-screen bg-[#181b34] p-10 text-center text-white/55">대시보드를 불러오는 중...</main>;
  if (!project || !dashboard) return <main className="min-h-screen bg-[#181b34] p-10 text-center text-red-300">{error ?? '대시보드를 찾을 수 없습니다.'}</main>;

  const progress = Math.max(0, Math.min(100, Number(dashboard.progressRate)));
  return <ProjectShell project={project} active="dashboard"><div><p className="text-xs font-semibold tracking-wide text-sky-300">PROJECT DASHBOARD</p><h1 className="mt-2 text-3xl font-semibold">진행 현황</h1><p className="mt-2 text-sm text-white/45">프로젝트의 상태와 담당자별 작업량을 확인하세요.</p></div>
    <section className="mt-6 grid gap-4 md:grid-cols-3"><div className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6 md:col-span-2"><div className="flex items-end justify-between"><div><p className="text-sm text-white/45">전체 진척률</p><strong className="mt-2 block text-4xl">{progress.toFixed(0)}%</strong></div><p className="text-sm text-white/45">{dashboard.doneTasks} / {dashboard.totalTasks} 완료</p></div><div className="mt-6 h-3 overflow-hidden rounded-full bg-white/5"><div className="h-full rounded-full bg-sky-400 transition-all" style={{ width: `${progress}%` }} /></div></div><div className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6"><p className="text-sm text-white/45">전체 태스크</p><strong className="mt-2 block text-4xl">{dashboard.totalTasks}</strong><Link to={`/projects/${id}/tableview`} className="mt-5 inline-block text-sm font-medium text-sky-300">전체 보기 →</Link></div></section>
    <div className="mt-4 grid gap-4 lg:grid-cols-3"><section className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6"><h2 className="font-semibold">상태별 태스크</h2><div className="mt-5 space-y-4">{Object.entries(dashboard.statusStats).map(([name, count]) => <div key={name} className="flex items-center justify-between gap-3"><span className="text-sm text-white/60">{name}</span><strong>{count}</strong></div>)}</div></section><section className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6"><h2 className="font-semibold">담당자별 태스크</h2><div className="mt-5 space-y-4">{dashboard.assigneeStats.map((item) => <div key={item.assigneeId ?? item.assigneeName} className="flex items-center justify-between gap-3"><div className="flex min-w-0 items-center gap-3"><span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-white/10 text-xs text-sky-300">{item.assigneeName.slice(0, 1)}</span><span className="truncate text-sm text-white/65">{item.assigneeName}</span></div><strong>{item.taskCount}</strong></div>)}</div></section><section className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6"><h2 className="font-semibold">마감 임박</h2><div className="mt-5 space-y-3">{dashboard.dueSoonTasks.map((item) => <Link key={item.taskId} to={`/projects/${id}/tasks/${item.taskId}`} className="block rounded-xl border border-white/10 p-3 transition hover:border-sky-300/40 hover:bg-white/[0.02]"><p className="truncate text-sm font-medium">{item.title}</p><p className="mt-1 text-xs text-amber-300/80">{new Date(`${item.dueDate}T00:00:00`).toLocaleDateString('ko-KR')}</p></Link>)}{dashboard.dueSoonTasks.length === 0 && <p className="py-8 text-center text-sm text-white/35">3일 이내 마감 태스크가 없습니다.</p>}</div></section></div>
  </ProjectShell>;
}
