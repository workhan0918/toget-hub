import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import axios from 'axios';
import { cachedGet } from '@/api/axiosInstance';
import ProjectShell from '@/components/project/ProjectShell';
import type { ProjectDashboard, ProjectDetail } from '@/types/project';
import { useTranslation } from 'react-i18next';
import { dateLocale, statusLabel } from '@/i18n';

export default function ProjectDashboardPage() {
  const { t } = useTranslation();
  const { projectId } = useParams(); const id = Number(projectId);
  const [project, setProject] = useState<ProjectDetail | null>(null);
  const [dashboard, setDashboard] = useState<ProjectDashboard | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => { if (!Number.isFinite(id)) return; void (async () => { try { const [projectResponse, dashboardResponse] = await Promise.all([cachedGet<ProjectDetail>(`/projects/${id}`), cachedGet<ProjectDashboard>(`/projects/${id}/dashboard`)]); setProject(projectResponse.data); setDashboard(dashboardResponse.data); } catch (requestError) { setError(axios.isAxiosError<{ message?: string }>(requestError) ? requestError.response?.data?.message ?? t('projectDashboard.loadFailed') : t('projectDashboard.loadFailed')); } finally { setIsLoading(false); } })(); }, [id, t]);
  if (isLoading) return <main className="min-h-screen bg-canvas p-10 text-center text-foreground/55">{t('projectDashboard.loading')}</main>;
  if (!project || !dashboard) return <main className="min-h-screen bg-canvas p-10 text-center text-red-300">{error ?? t('projectDashboard.notFound')}</main>;

  const progress = Math.max(0, Math.min(100, Number(dashboard.progressRate)));
  return <ProjectShell project={project} active="dashboard"><div><p className="text-xs font-semibold tracking-wide text-sky-300">PROJECT DASHBOARD</p><h1 className="mt-2 text-3xl font-semibold">{t('projectDashboard.title')}</h1><p className="mt-2 text-sm text-foreground/45">{t('projectDashboard.subtitle')}</p></div>
    <section className="mt-6 grid gap-4 md:grid-cols-3"><div className="rounded-2xl border border-foreground/10 bg-surface/70 p-6 md:col-span-2"><div className="flex items-end justify-between"><div><p className="text-sm text-foreground/45">{t('projectDashboard.progress')}</p><strong className="mt-2 block text-4xl">{progress.toFixed(0)}%</strong></div><p className="text-sm text-foreground/45">{t('projectDashboard.doneOf', { done: dashboard.doneTasks, total: dashboard.totalTasks })}</p></div><div className="mt-6 h-3 overflow-hidden rounded-full bg-foreground/5"><div className="h-full rounded-full bg-sky-400 transition-all" style={{ width: `${progress}%` }} /></div></div><div className="rounded-2xl border border-foreground/10 bg-surface/70 p-6"><p className="text-sm text-foreground/45">{t('projectDashboard.totalTasks')}</p><strong className="mt-2 block text-4xl">{dashboard.totalTasks}</strong><Link to={`/projects/${id}/tableview`} className="mt-5 inline-block text-sm font-medium text-sky-300">{t('projectDashboard.viewAll')}</Link></div></section>
    <div className="mt-4 grid gap-4 lg:grid-cols-3"><section className="rounded-2xl border border-foreground/10 bg-surface/70 p-6"><h2 className="font-semibold">{t('projectDashboard.byStatus')}</h2><div className="mt-5 space-y-4">{Object.entries(dashboard.statusStats).map(([name, count]) => <div key={name} className="flex items-center justify-between gap-3"><span className="text-sm text-foreground/60">{statusLabel(name)}</span><strong>{count}</strong></div>)}</div></section><section className="rounded-2xl border border-foreground/10 bg-surface/70 p-6"><h2 className="font-semibold">{t('projectDashboard.byAssignee')}</h2><div className="mt-5 space-y-4">{dashboard.assigneeStats.map((item) => <div key={item.assigneeId ?? item.assigneeName} className="flex items-center justify-between gap-3"><div className="flex min-w-0 items-center gap-3"><span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-foreground/10 text-xs text-sky-300">{item.assigneeName.slice(0, 1)}</span><span className="truncate text-sm text-foreground/65">{item.assigneeName}</span></div><strong>{item.taskCount}</strong></div>)}</div></section><section className="rounded-2xl border border-foreground/10 bg-surface/70 p-6"><h2 className="font-semibold">{t('projectDashboard.dueSoon')}</h2><div className="mt-5 space-y-3">{dashboard.dueSoonTasks.map((item) => <Link key={item.taskId} to={`/projects/${id}/tasks/${item.taskId}`} className="block rounded-xl border border-foreground/10 p-3 transition hover:border-sky-300/40 hover:bg-foreground/[0.02]"><p className="truncate text-sm font-medium">{item.title}</p><p className="mt-1 text-xs text-amber-300/80">{new Date(`${item.dueDate}T00:00:00`).toLocaleDateString(dateLocale())}</p></Link>)}{dashboard.dueSoonTasks.length === 0 && <p className="py-8 text-center text-sm text-foreground/35">{t('projectDashboard.noDueSoon')}</p>}</div></section></div>
  </ProjectShell>;
}
