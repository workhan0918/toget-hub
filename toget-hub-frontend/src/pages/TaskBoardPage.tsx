import { DragEvent, KeyboardEvent, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import ProjectShell from '@/components/project/ProjectShell';
import TaskCreatePanel from '@/components/project/TaskCreatePanel';
import TaskInfoDialog from '@/components/project/TaskInfoDialog';
import type { ProjectDetail, ProjectMember, ProjectStatus, ProjectTask } from '@/types/project';
import { useTranslation } from 'react-i18next';
import { statusLabel } from '@/i18n';

const TASK_DRAG_TYPE = 'application/x-togethub-task-id';

export default function TaskBoardPage() {
  const { t } = useTranslation();
  const { projectId } = useParams();
  const navigate = useNavigate();
  const id = Number(projectId);
  const [project, setProject] = useState<ProjectDetail | null>(null);
  const [tasks, setTasks] = useState<ProjectTask[]>([]);
  const [statuses, setStatuses] = useState<ProjectStatus[]>([]);
  const [members, setMembers] = useState<ProjectMember[]>([]);
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [infoTask, setInfoTask] = useState<ProjectTask | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [draggedTaskId, setDraggedTaskId] = useState<number | null>(null);
  const [dragOverStatusId, setDragOverStatusId] = useState<number | null>(null);
  const [movingTaskId, setMovingTaskId] = useState<number | null>(null);
  const suppressCardClick = useRef(false);

  const load = useCallback(async () => {
    if (!Number.isFinite(id)) return;
    setIsLoading(true);
    setError(null);

    try {
      const [projectResponse, taskResponse, statusResponse, memberResponse] = await Promise.all([
        cachedGet<ProjectDetail>(`/projects/${id}`),
        cachedGet<ProjectTask[]>(`/projects/${id}/tasks`),
        cachedGet<ProjectStatus[]>(`/projects/${id}/statuses`),
        cachedGet<ProjectMember[]>(`/projects/${id}/members`),
      ]);
      setProject(projectResponse.data);
      setTasks(taskResponse.data);
      setStatuses([...statusResponse.data].sort((a, b) => a.position - b.position));
      setMembers(memberResponse.data);
    } catch (requestError) {
      setError(
        axios.isAxiosError<{ message?: string }>(requestError)
          ? requestError.response?.data?.message ?? t('taskBoard.loadFailed')
          : t('taskBoard.loadFailed'),
      );
    } finally {
      setIsLoading(false);
    }
  }, [id, t]);

  useEffect(() => {
    void load();
  }, [load]);

  const memberById = useMemo(
    () => new Map(members.map((member) => [member.userId, member])),
    [members],
  );

  const clearDragState = () => {
    setDraggedTaskId(null);
    setDragOverStatusId(null);
    window.setTimeout(() => {
      suppressCardClick.current = false;
    }, 0);
  };

  const handleDragStart = (event: DragEvent<HTMLElement>, taskId: number) => {
    suppressCardClick.current = true;
    setDraggedTaskId(taskId);
    event.dataTransfer.setData(TASK_DRAG_TYPE, String(taskId));
    event.dataTransfer.setData('text/plain', String(taskId));
    event.dataTransfer.effectAllowed = 'move';
  };

  const handleDragOver = (event: DragEvent<HTMLElement>, statusId: number) => {
    event.preventDefault();
    event.dataTransfer.dropEffect = 'move';
    setDragOverStatusId(statusId);
  };

  const handleDrop = async (event: DragEvent<HTMLElement>, status: ProjectStatus) => {
    event.preventDefault();
    const rawTaskId = event.dataTransfer.getData(TASK_DRAG_TYPE)
      || event.dataTransfer.getData('text/plain');
    const taskId = Number(rawTaskId);
    const task = tasks.find((item) => item.id === taskId);
    setDragOverStatusId(null);

    if (!task || task.statusId === status.id || movingTaskId !== null) {
      clearDragState();
      return;
    }

    const previousTasks = tasks;
    const position = tasks.filter((item) => item.statusId === status.id).length;
    setError(null);
    setMovingTaskId(taskId);
    setTasks((current) => current.map((item) => (
      item.id === taskId ? { ...item, statusId: status.id, position } : item
    )));

    try {
      const response = await axiosInstance.patch<ProjectTask>(
        `/projects/${id}/tasks/${taskId}/status`,
        { statusId: status.id, position },
      );
      setTasks((current) => current.map((item) => (
        item.id === taskId ? { ...item, ...response.data } : item
      )));
    } catch (requestError) {
      setTasks(previousTasks);
      setError(
        axios.isAxiosError<{ message?: string }>(requestError)
          ? requestError.response?.data?.message ?? t('taskBoard.moveFailed')
          : t('taskBoard.moveFailed'),
      );
    } finally {
      setMovingTaskId(null);
      clearDragState();
    }
  };

  const openTask = (taskId: number) => {
    if (!suppressCardClick.current) {
      const task = tasks.find((item) => item.id === taskId);
      if (task) setInfoTask(task);
    }
  };

  const handleCardKeyDown = (event: KeyboardEvent<HTMLElement>, taskId: number) => {
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault();
      openTask(taskId);
    }
  };

  if (isLoading) {
    return <main className="min-h-screen bg-canvas p-10 text-center text-foreground/55">{t('taskBoard.loading')}</main>;
  }
  if (!project) {
    return <main className="min-h-screen bg-canvas p-10 text-center text-red-300">{error ?? t('project.notFound')}</main>;
  }

  return (
    <ProjectShell project={project} active="board">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-xs font-semibold tracking-wide text-sky-300">KANBAN BOARD</p>
          <h1 className="mt-2 text-3xl font-semibold">{project.name}</h1>
          <p className="mt-2 text-sm text-foreground/45">{t('taskBoard.subtitle')}</p>
        </div>
        <button
          type="button"
          onClick={() => setIsCreateOpen((open) => !open)}
          className="inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-sky-400 px-4 text-sm font-semibold leading-none text-inverse hover:bg-sky-300"
        >
          <svg aria-hidden="true" viewBox="0 0 24 24" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round"><path d="M12 5v14M5 12h14" /></svg>
          {t('taskBoard.addTask')}
        </button>
      </div>

      <nav aria-label={t('task.viewNav')} className="mt-6 flex h-12 items-stretch gap-6 border-b border-foreground/10 text-sm">
        <button
          type="button"
          onClick={() => navigate(`/projects/${id}/tableview`)}
          className="flex items-center px-2 leading-5 text-foreground/45 transition hover:text-foreground"
        >
          {t('task.mainTable')}
        </button>
        <span
          aria-current="page"
          className="relative flex items-center px-2 font-semibold leading-5 text-sky-300 after:absolute after:inset-x-0 after:-bottom-px after:h-0.5 after:bg-sky-300"
        >
          {t('project.navBoard')}
        </span>
      </nav>

      {error && (
        <p className="mt-5 rounded-xl border border-red-300/25 bg-red-400/10 px-4 py-3 text-sm text-red-200">
          {error}
        </p>
      )}

      {isCreateOpen && (
        <div className="mt-6">
          <TaskCreatePanel
            projectId={project.id}
            statuses={statuses}
            members={members}
            onClose={() => setIsCreateOpen(false)}
            onCreated={(task) => {
              setTasks((current) => [...current, task]);
              setIsCreateOpen(false);
            }}
          />
        </div>
      )}

      <div className="mt-6 grid items-start gap-4 xl:grid-cols-3">
        {statuses.map((status) => {
          const columnTasks = tasks
            .filter((task) => task.statusId === status.id)
            .sort((a, b) => a.position - b.position);
          const isDropTarget = dragOverStatusId === status.id
            && tasks.find((task) => task.id === draggedTaskId)?.statusId !== status.id;

          return (
            <section
              key={status.id}
              onDragEnter={(event) => handleDragOver(event, status.id)}
              onDragOver={(event) => handleDragOver(event, status.id)}
              onDrop={(event) => void handleDrop(event, status)}
              className={`min-h-[420px] rounded-2xl border p-4 transition-colors ${
                isDropTarget
                  ? 'border-sky-300/70 bg-sky-400/10'
                  : 'border-foreground/10 bg-raised/75'
              }`}
            >
              <header className="mb-4 flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="h-2.5 w-2.5 rounded-full" style={{ backgroundColor: status.colorCode }} />
                  <h2 className="font-semibold">{statusLabel(status.name)}</h2>
                </div>
                <span className="rounded-lg bg-foreground/5 px-2 py-1 text-xs text-foreground/45">
                  {columnTasks.length}
                </span>
              </header>

              <div className="space-y-3">
                {columnTasks.map((task, index) => (
                  <article
                    key={task.id}
                    role="button"
                    tabIndex={0}
                    draggable={movingTaskId === null}
                    aria-label={t('taskBoard.openInfo', { title: task.title })}
                    onClick={() => openTask(task.id)}
                    onKeyDown={(event) => handleCardKeyDown(event, task.id)}
                    onDragStart={(event) => handleDragStart(event, task.id)}
                    onDragEnd={clearDragState}
                    className={`seed-card-enter block cursor-grab rounded-xl border bg-surface p-4 shadow-lg shadow-black/10 transition active:cursor-grabbing ${
                      draggedTaskId === task.id
                        ? 'scale-[0.98] border-sky-300/50 opacity-45'
                        : 'border-foreground/10 hover:-translate-y-0.5 hover:border-sky-300/40'
                    }`}
                    style={{ animationDelay: `${index * 45}ms` }}
                  >
                    <p className="font-medium">{task.title}</p>
                    {(task.labels?.length ?? 0) > 0 && (
                      <div className="mt-2 flex flex-wrap gap-1.5" aria-label={t('taskBoard.labelsAria')}>
                        {task.labels?.map((label) => (
                          <span
                            key={label.id}
                            className="max-w-full truncate rounded-full px-2 py-0.5 text-[10px] font-medium"
                            style={{ backgroundColor: `${label.colorHex}22`, color: label.colorHex }}
                          >
                            {label.name}
                          </span>
                        ))}
                      </div>
                    )}
                    <p className="mt-2 line-clamp-2 text-xs leading-5 text-foreground/40">
                      {task.description || t('taskBoard.noDescription')}
                    </p>
                    <div className="mt-4 flex items-center justify-between text-xs text-foreground/35">
                      <span>{task.assigneeId ? memberById.get(task.assigneeId)?.name ?? t('taskBoard.unknown') : t('common.unassigned')}</span>
                      <span>{movingTaskId === task.id ? t('taskBoard.moving') : task.dueDate ?? t('taskBoard.noDueDate')}</span>
                    </div>
                  </article>
                ))}

                {columnTasks.length === 0 && (
                  <div className={`rounded-xl border border-dashed px-4 py-10 text-center text-xs transition-colors ${
                    isDropTarget ? 'border-sky-300/50 text-sky-200' : 'border-foreground/10 text-foreground/30'
                  }`}
                  >
                    {isDropTarget ? t('taskBoard.dropHere') : t('taskBoard.emptyColumn')}
                  </div>
                )}
              </div>
            </section>
          );
        })}
      </div>
      {infoTask && <TaskInfoDialog projectId={id} task={infoTask} members={members} statuses={statuses} onClose={() => setInfoTask(null)} onUpdated={(updated) => setTasks((current) => current.map((task) => task.id === updated.id ? { ...task, ...updated } : task))} />}
    </ProjectShell>
  );
}
