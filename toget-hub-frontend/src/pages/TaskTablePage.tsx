import { useCallback, useDeferredValue, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { createPortal } from 'react-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import ProjectShell from '@/components/project/ProjectShell';
import TaskCreatePanel from '@/components/project/TaskCreatePanel';
import TaskCommentsDialog from '@/components/project/TaskCommentsDialog';
import TaskInfoDialog from '@/components/project/TaskInfoDialog';
import TaskDueDatePopover from '@/components/project/TaskDueDatePopover';
import type { LabelColor, ProjectDetail, ProjectLabel, ProjectMember, ProjectStatus, ProjectTask, TaskLabel } from '@/types/project';
import { useTranslation } from 'react-i18next';
import { dateLocale, statusLabel } from '@/i18n';

const LABEL_COLORS: Array<{ value: LabelColor; hex: string }> = [
  { value: 'BLUE', hex: '#3B82F6' }, { value: 'GREEN', hex: '#22C55E' }, { value: 'YELLOW', hex: '#EAB308' },
  { value: 'ORANGE', hex: '#F97316' }, { value: 'RED', hex: '#EF4444' }, { value: 'PURPLE', hex: '#A855F7' },
  { value: 'PINK', hex: '#EC4899' }, { value: 'GRAY', hex: '#6B7280' },
];
const toolbarDropdownClassName = 'relative inline-flex h-11 w-40 shrink-0 cursor-pointer items-center justify-between gap-2 rounded-xl border border-foreground/10 bg-raised px-3 text-sm text-foreground/75 transition hover:border-foreground/20 hover:bg-foreground/[0.06] focus-within:border-sky-300/50 focus-within:ring-2 focus-within:ring-sky-300/20';

type IconName = 'search' | 'person' | 'filter' | 'sort' | 'chevron' | 'plus' | 'list';

function Icon({ name, className = 'h-4 w-4' }: { name: IconName; className?: string }) {
  const paths: Record<IconName, ReactNode> = {
    search: <><circle cx="10.8" cy="10.8" r="6.3" /><path d="m16 16 4.5 4.5" /></>,
    person: <><circle cx="12" cy="8" r="3.3" /><path d="M5 20c.4-3.7 2.8-5.7 7-5.7s6.6 2 7 5.7" /></>,
    filter: <path d="M4 5h16l-6.2 7v5.1l-3.6 1.9V12L4 5Z" />,
    sort: <><path d="M8 4v16m0-16L5 7m3-3 3 3" /><path d="M16 20V4m0 16 3-3m-3 3-3-3" /></>,
    chevron: <path d="m6 9 6 6 6-6" />,
    plus: <><path d="M12 5v14" /><path d="M5 12h14" /></>,
    list: <><path d="M9 6h11M9 12h11M9 18h11" /><path d="M4 6h.01M4 12h.01M4 18h.01" /></>,
  };

  return <svg aria-hidden="true" viewBox="0 0 24 24" className={className} fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">{paths[name]}</svg>;
}

function getErrorMessage(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error) ? error.response?.data?.message ?? fallback : fallback;
}

function getPickerPosition(rect: DOMRect) {
  const width = Math.min(320, window.innerWidth - 24);
  const top = rect.bottom + 6;
  const maxHeight = Math.max(120, Math.min(460, window.innerHeight - top - 12));
  return { top, left: Math.max(12, Math.min(rect.left, window.innerWidth - width - 12)), maxHeight };
}

function makeRoomBelowPicker(anchor: HTMLElement) {
  const rect = anchor.getBoundingClientRect();
  const desiredHeight = Math.min(420, window.innerHeight - 24);
  const requiredScroll = rect.bottom + desiredHeight + 12 - window.innerHeight;
  if (requiredScroll > 0) window.scrollBy({ top: requiredScroll, behavior: 'smooth' });
}

export default function TaskTablePage() {
  const { t } = useTranslation();
  const { projectId } = useParams();
  const navigate = useNavigate();
  const id = Number(projectId);
  const [project, setProject] = useState<ProjectDetail | null>(null);
  const [tasks, setTasks] = useState<ProjectTask[]>([]);
  const [statuses, setStatuses] = useState<ProjectStatus[]>([]);
  const [members, setMembers] = useState<ProjectMember[]>([]);
  const [labels, setLabels] = useState<ProjectLabel[]>([]);
  const [selected, setSelected] = useState<Set<number>>(new Set());
  const [query, setQuery] = useState('');
  const deferredQuery = useDeferredValue(query);
  const [statusFilter, setStatusFilter] = useState('all');
  const [memberFilter, setMemberFilter] = useState('all');
  const [sortByName, setSortByName] = useState(false);
  const [collapsed, setCollapsed] = useState<Set<number>>(new Set());
  const [activePicker, setActivePicker] = useState<number | null>(null);
  const pickerAnchorRef = useRef<HTMLElement | null>(null);
  const pickerRef = useRef<HTMLDivElement | null>(null);
  const [pickerPosition, setPickerPosition] = useState({ top: 12, left: 12, maxHeight: 420 });
  const [isAddingLabel, setIsAddingLabel] = useState(false);
  const [newLabelName, setNewLabelName] = useState('');
  const [newLabelColor, setNewLabelColor] = useState<LabelColor>('BLUE');
  const [editingLabelId, setEditingLabelId] = useState<number | null>(null);
  const [editingLabelName, setEditingLabelName] = useState('');
  const [editingLabelColor, setEditingLabelColor] = useState<LabelColor>('BLUE');
  const [savingTasks, setSavingTasks] = useState<Set<number>>(new Set());
  const [isDeleting, setIsDeleting] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [commentTask, setCommentTask] = useState<ProjectTask | null>(null);
  const [infoTask, setInfoTask] = useState<ProjectTask | null>(null);
  const [dueDateTask, setDueDateTask] = useState<ProjectTask | null>(null);
  const [dueDateAnchor, setDueDateAnchor] = useState<HTMLElement | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!Number.isFinite(id)) return;
    setIsLoading(true); setError(null);
    try {
      const [projectResponse, taskResponse, statusResponse, memberResponse, labelResponse] = await Promise.all([
        cachedGet<ProjectDetail>(`/projects/${id}`), cachedGet<ProjectTask[]>(`/projects/${id}/tasks`),
        cachedGet<ProjectStatus[]>(`/projects/${id}/statuses`), cachedGet<ProjectMember[]>(`/projects/${id}/members`),
        cachedGet<ProjectLabel[]>(`/projects/${id}/labels`),
      ]);
      setProject(projectResponse.data);
      setTasks((current) => {
        const knownCounts = new Map(current.map((task) => [task.id, task.commentCount]));
        return taskResponse.data.map((task) => ({
          ...task,
          // 구버전 백엔드 응답에 commentCount가 없을 때 화면에서 확인한 값은 유지한다.
          commentCount: task.commentCount ?? knownCounts.get(task.id) ?? 0,
        }));
      });
      setStatuses([...statusResponse.data].sort((a, b) => a.position - b.position));
      setMembers(memberResponse.data); setLabels(labelResponse.data);
    } catch (requestError) { setError(getErrorMessage(requestError, t('taskTable.loadFailed'))); }
    finally { setIsLoading(false); }
  }, [id, t]);
  useEffect(() => { void load(); }, [load]);

  useEffect(() => {
    if (activePicker === null) return;
    const updatePosition = () => {
      const rect = pickerAnchorRef.current?.getBoundingClientRect();
      if (!rect) return;
      setPickerPosition(getPickerPosition(rect));
    };
    updatePosition();
    window.addEventListener('resize', updatePosition);
    window.addEventListener('scroll', updatePosition, true);
    const onPointerDown = (event: PointerEvent) => {
      const target = event.target as Node;
      if (!pickerRef.current?.contains(target) && !pickerAnchorRef.current?.contains(target)) setActivePicker(null);
    };
    const onKeyDown = (event: KeyboardEvent) => { if (event.key === 'Escape') setActivePicker(null); };
    document.addEventListener('pointerdown', onPointerDown);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      window.removeEventListener('resize', updatePosition);
      window.removeEventListener('scroll', updatePosition, true);
      document.removeEventListener('pointerdown', onPointerDown);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [activePicker]);

  const statusById = useMemo(() => new Map(statuses.map((status) => [status.id, status])), [statuses]);
  const memberById = useMemo(() => new Map(members.map((member) => [member.userId, member])), [members]);
  const visibleTasks = useMemo(() => {
    const needle = deferredQuery.trim().toLocaleLowerCase();
    const filtered = tasks.filter((task) => task.title.toLocaleLowerCase().includes(needle)
      && (statusFilter === 'all' || task.statusId === Number(statusFilter))
      && (memberFilter === 'all' || task.assigneeId === Number(memberFilter)));
    return sortByName ? [...filtered].sort((a, b) => a.title.localeCompare(b.title, 'ko')) : filtered;
  }, [deferredQuery, memberFilter, sortByName, statusFilter, tasks]);
  const groups = useMemo(() => statuses.map((status) => ({ status, tasks: visibleTasks.filter((task) => task.statusId === status.id) })), [statuses, visibleTasks]);
  const toggleOne = (taskId: number) => setSelected((current) => { const next = new Set(current); if (next.has(taskId)) next.delete(taskId); else next.add(taskId); return next; });
  const setSaving = (taskId: number, saving: boolean) => setSavingTasks((current) => { const next = new Set(current); if (saving) next.add(taskId); else next.delete(taskId); return next; });

  const updateCommentCount = useCallback((taskId: number, commentCount: number) => {
    setTasks((current) => current.map((task) => task.id === taskId && task.commentCount !== commentCount
      ? { ...task, commentCount }
      : task));
  }, []);

  const changeStatus = async (task: ProjectTask, nextStatusId: number) => {
    if (task.statusId === nextStatusId || savingTasks.has(task.id)) return;
    const oldStatusId = task.statusId;
    setSaving(task.id, true); setError(null); setNotice(null);
    setTasks((current) => current.map((item) => item.id === task.id ? { ...item, statusId: nextStatusId } : item));
    try {
      await axiosInstance.patch(`/projects/${id}/tasks/${task.id}/status`, { statusId: nextStatusId, position: task.position });
      setNotice(t('taskTable.statusSaved'));
    } catch (requestError) {
      setTasks((current) => current.map((item) => item.id === task.id ? { ...item, statusId: oldStatusId } : item));
      setError(getErrorMessage(requestError, t('taskTable.statusSaveFailed')));
    } finally { setSaving(task.id, false); }
  };

  const changeLabels = async (task: ProjectTask, nextLabels: TaskLabel[]) => {
    if (savingTasks.has(task.id)) return;
    const previousLabels = task.labels ?? [];
    setSaving(task.id, true); setError(null); setNotice(null);
    setTasks((current) => current.map((item) => item.id === task.id ? { ...item, labels: nextLabels } : item));
    try {
      const { data } = await axiosInstance.put<ProjectTask>(`/projects/${id}/tasks/${task.id}`, {
        title: task.title, description: task.description, assigneeId: task.assigneeId, statusId: task.statusId,
        dueDate: task.dueDate, labelIds: nextLabels.map((label) => label.id),
      });
      setTasks((current) => current.map((item) => item.id === task.id ? { ...item, ...data } : item));
      setNotice(t('taskTable.labelsSaved'));
    } catch (requestError) {
      setTasks((current) => current.map((item) => item.id === task.id ? { ...item, labels: previousLabels } : item));
      setError(getErrorMessage(requestError, t('taskTable.labelsSaveFailed')));
    } finally { setSaving(task.id, false); }
  };

  const updateTaskAssignee = async (task: ProjectTask, value: string) => {
    if (savingTasks.has(task.id)) return;
    const nextAssigneeId = value ? Number(value) : null;
    const previousAssigneeId = task.assigneeId;
    setSaving(task.id, true); setError(null); setNotice(null);
    setTasks((current) => current.map((item) => item.id === task.id ? { ...item, assigneeId: nextAssigneeId } : item));
    try {
      const { data } = await axiosInstance.put<ProjectTask>(`/projects/${id}/tasks/${task.id}`, {
        title: task.title, description: task.description, assigneeId: nextAssigneeId, statusId: task.statusId,
        dueDate: task.dueDate, labelIds: (task.labels ?? []).map((label) => label.id),
      });
      setTasks((current) => current.map((item) => item.id === task.id ? { ...item, ...data } : item));
      setNotice(t('taskTable.assigneeSaved'));
    } catch (requestError) {
      setTasks((current) => current.map((item) => item.id === task.id ? { ...item, assigneeId: previousAssigneeId } : item));
      setError(getErrorMessage(requestError, t('taskTable.assigneeSaveFailed')));
    } finally { setSaving(task.id, false); }
  };

  const updateLabel = async (label: ProjectLabel) => {
    if (!editingLabelName.trim()) return;
    const previousLabels = labels; const previousTasks = tasks;
    const colorHex = LABEL_COLORS.find((item) => item.value === editingLabelColor)?.hex ?? label.colorHex;
    const optimistic = { ...label, name: editingLabelName.trim(), color: editingLabelColor, colorHex };
    setLabels((current) => current.map((item) => item.id === label.id ? optimistic : item));
    setTasks((current) => current.map((task) => ({ ...task, labels: (task.labels ?? []).map((item) => item.id === label.id ? { id: label.id, name: optimistic.name, color: optimistic.color, colorHex: optimistic.colorHex } : item) })));
    setEditingLabelId(null); setError(null); setNotice(null);
    try {
      const { data } = await axiosInstance.put<ProjectLabel>(`/projects/${id}/labels/${label.id}`, { name: optimistic.name, color: editingLabelColor });
      setLabels((current) => current.map((item) => item.id === label.id ? data : item));
      setTasks((current) => current.map((task) => ({ ...task, labels: (task.labels ?? []).map((item) => item.id === label.id ? { id: data.id, name: data.name, color: data.color, colorHex: data.colorHex } : item) })));
      setNotice(t('taskTable.labelUpdated'));
    } catch (requestError) { setLabels(previousLabels); setTasks(previousTasks); setError(getErrorMessage(requestError, t('taskTable.labelUpdateFailed'))); }
  };

  const deleteLabel = async (label: ProjectLabel) => {
    if (!window.confirm(t('task.labelDeleteConfirm', { name: label.name }))) return;
    const previousLabels = labels; const previousTasks = tasks;
    setLabels((current) => current.filter((item) => item.id !== label.id));
    setTasks((current) => current.map((task) => ({ ...task, labels: (task.labels ?? []).filter((item) => item.id !== label.id) })));
    try {
      await axiosInstance.delete(`/projects/${id}/labels/${label.id}`);
      setNotice(t('taskTable.labelDeleted')); setError(null);
    } catch (requestError) {
      setLabels(previousLabels); setTasks(previousTasks);
      setError(getErrorMessage(requestError, t('taskTable.labelDeleteFailed')));
    }
  };

  const toggleLabel = (task: ProjectTask, label: ProjectLabel) => {
    const current = task.labels ?? [];
    const isSelected = current.some((item) => item.id === label.id);
    const next = isSelected ? current.filter((item) => item.id !== label.id) : [...current, label];
    void changeLabels(task, next);
  };

  const createLabel = async (task: ProjectTask) => {
    if (!newLabelName.trim()) return;
    setError(null);
    try {
      const { data } = await axiosInstance.post<ProjectLabel>(`/projects/${id}/labels`, { name: newLabelName.trim(), color: newLabelColor });
      setLabels((current) => [...current, data]); setNewLabelName(''); setIsAddingLabel(false);
      const colorHex = data.colorHex || LABEL_COLORS.find((item) => item.value === data.color)?.hex || '#3B82F6';
      void changeLabels(task, [...(task.labels ?? []), { id: data.id, name: data.name, color: data.color, colorHex }]);
    } catch (requestError) { setError(getErrorMessage(requestError, t('taskTable.labelCreateFailed'))); }
  };

  const handleBulkDelete = async () => {
    if (!selected.size || isDeleting || !window.confirm(t('taskTable.bulkDeleteConfirm', { count: selected.size }))) return;
    const deleting = new Set(selected); setIsDeleting(true); setError(null); setNotice(null);
    const previous = tasks;
    setTasks((current) => current.filter((task) => !deleting.has(task.id)));
    try {
      await axiosInstance.delete(`/projects/${id}/tasks`, { data: { taskIds: Array.from(deleting) } });
      setSelected(new Set()); setNotice(t('taskTable.bulkDeleted', { count: deleting.size }));
    } catch (requestError) {
      setTasks(previous); setError(getErrorMessage(requestError, t('taskTable.bulkDeleteFailed')));
    } finally { setIsDeleting(false); }
  };

  const toggleGroup = (statusId: number) => setCollapsed((current) => { const next = new Set(current); if (next.has(statusId)) next.delete(statusId); else next.add(statusId); return next; });

  if (isLoading) return <main className="min-h-screen bg-canvas p-10 text-center text-foreground/55">{t('taskTable.loading')}</main>;
  if (!project) return <main className="min-h-screen bg-canvas p-10 text-center text-red-300">{error ?? t('project.notFound')}</main>;

  return <ProjectShell project={project} active="table">
    <header className="flex flex-wrap items-end justify-between gap-4">
      <div><p className="text-xs font-semibold tracking-wide text-sky-300">PROJECT TABLE</p><h1 className="mt-2 text-3xl font-semibold">{project.name}</h1><p className="mt-2 text-sm text-foreground/45">{t('taskTable.subtitle')}</p></div>
      <button type="button" onClick={() => setIsCreateOpen((open) => !open)} className="inline-flex h-11 items-center justify-center gap-2 rounded-xl bg-sky-400 px-4 text-sm font-semibold text-inverse transition hover:-translate-y-0.5 hover:bg-sky-300"><Icon name="plus" className="h-4 w-4" />{t('taskTable.newTask')}</button>
    </header>

    <nav aria-label={t('task.viewNav')} className="mt-6 flex h-12 items-stretch gap-6 border-b border-foreground/10 text-sm">
      <span aria-current="page" className="relative flex items-center px-2 font-semibold leading-5 text-sky-300 after:absolute after:inset-x-0 after:-bottom-px after:h-0.5 after:bg-sky-300">{t('task.mainTable')}</span>
      <button type="button" onClick={() => navigate(`/projects/${id}/board`)} className="flex items-center px-2 leading-5 text-foreground/45 transition hover:text-foreground">{t('project.navBoard')}</button>
    </nav>

    {error && <div role="alert" className="mt-4 flex items-center justify-between gap-3 rounded-xl border border-red-300/25 bg-red-400/10 px-4 py-3 text-sm text-red-200"><span>{error}</span><button type="button" onClick={() => setError(null)} aria-label={t('taskTable.closeError')}>×</button></div>}
    {notice && !error && <p role="status" className="mt-4 rounded-xl border border-emerald-300/20 bg-emerald-300/[0.07] px-4 py-2.5 text-sm text-emerald-200">{notice}</p>}
    {isCreateOpen && <div className="mt-5"><TaskCreatePanel projectId={project.id} statuses={statuses} members={members} onClose={() => setIsCreateOpen(false)} onCreated={(task) => { setTasks((current) => [...current, task]); setNotice(t('taskTable.created')); setIsCreateOpen(false); }} /></div>}

    <section className="mt-5 overflow-visible rounded-2xl border border-foreground/10 bg-surface/70 shadow-xl shadow-black/10">
      <div className="flex flex-wrap items-center gap-2 border-b border-foreground/10 p-3">
        <label className="relative flex h-11 min-w-40 flex-1 items-center gap-2 rounded-xl px-3 text-sm text-foreground/75 transition hover:bg-foreground/5 sm:max-w-sm"><Icon name="search" className="pointer-events-none h-4 w-4 shrink-0 text-foreground/45" /><span className="sr-only">{t('taskTable.searchLabel')}</span><input value={query} onChange={(event) => setQuery(event.target.value)} className="h-full min-w-0 flex-1 bg-transparent text-sm leading-none outline-none placeholder:text-foreground/40 focus:ring-0" placeholder={t('taskTable.searchPlaceholder')} /></label>
        <label className={toolbarDropdownClassName}>
          <Icon name="person" className="pointer-events-none h-4 w-4 shrink-0 text-foreground/65" />
          <span className="min-w-0 flex-1 truncate">{memberFilter === 'all' ? t('common.assignee') : members.find((member) => String(member.userId) === memberFilter)?.name ?? t('common.assignee')}</span>
          <Icon name="chevron" className="pointer-events-none h-3.5 w-3.5 shrink-0 text-foreground/50" />
          <span className="sr-only">{t('taskTable.assigneeFilter')}</span>
          <select aria-label={t('taskTable.assigneeFilter')} value={memberFilter} onChange={(event) => setMemberFilter(event.target.value)} className="absolute inset-0 z-10 h-full w-full cursor-pointer opacity-0">
            <option className="bg-popover text-foreground" value="all">{t('common.assignee')}</option>
            {members.map((member) => <option className="bg-popover text-foreground" key={member.userId} value={member.userId}>{member.name}</option>)}
          </select>
        </label>
        <label className={toolbarDropdownClassName}>
          <Icon name="filter" className="pointer-events-none h-4 w-4 shrink-0 text-foreground/65" />
          <span className="min-w-0 flex-1 truncate">{statusFilter === 'all' ? t('taskTable.filter') : statusLabel(statuses.find((status) => String(status.id) === statusFilter)?.name) ?? t('taskTable.filter')}</span>
          <Icon name="chevron" className="pointer-events-none h-3.5 w-3.5 shrink-0 text-foreground/50" />
          <span className="sr-only">{t('taskTable.statusFilter')}</span>
          <select aria-label={t('taskTable.statusFilter')} value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)} className="absolute inset-0 z-10 h-full w-full cursor-pointer opacity-0">
            <option className="bg-popover text-foreground" value="all">{t('taskTable.filter')}</option>
            {statuses.map((status) => <option className="bg-popover text-foreground" key={status.id} value={status.id}>{statusLabel(status.name)}</option>)}
          </select>
        </label>
        <button type="button" onClick={() => setSortByName((current) => !current)} aria-pressed={sortByName} className={`inline-flex h-11 shrink-0 items-center justify-center gap-2 rounded-xl px-3 text-sm leading-none transition hover:bg-foreground/5 ${sortByName ? 'text-sky-300' : 'text-foreground/65'}`}><Icon name="sort" className="h-4 w-4" />{t('taskTable.sort')}</button>
        <span className="ml-auto hidden text-xs text-foreground/35 sm:block">{t('taskTable.itemCount', { count: visibleTasks.length })}</span>
        {selected.size > 0 && <button type="button" onClick={() => void handleBulkDelete()} disabled={isDeleting} className="h-9 rounded-lg border border-red-300/25 px-3 text-sm font-medium text-red-200 transition hover:bg-red-400/10 disabled:opacity-50">{isDeleting ? t('common.deleting') : t('taskTable.deleteCount', { count: selected.size })}</button>}
      </div>

      {visibleTasks.length === 0 ? <div className="px-6 py-16 text-center"><div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-sky-300/10 text-sky-200"><Icon name="list" className="h-6 w-6" /></div><p className="mt-4 font-medium text-foreground/75">{tasks.length ? t('taskTable.noMatch') : t('taskTable.empty')}</p><p className="mt-1 text-sm text-foreground/40">{t('taskTable.emptyHint')}</p>{!tasks.length && <button type="button" onClick={() => setIsCreateOpen(true)} className="mt-4 inline-flex items-center justify-center gap-1.5 rounded-lg px-3 py-2 text-sm font-semibold text-sky-300 transition hover:bg-sky-300/10"><Icon name="plus" className="h-4 w-4" />{t('taskTable.firstTask')}</button>}</div> : <div className="space-y-7 px-3 py-5 sm:px-5">
        {groups.filter(({ tasks: groupedTasks }) => groupedTasks.length > 0 || statusFilter === 'all').map(({ status, tasks: groupedTasks }) => {
          const isCollapsed = collapsed.has(status.id);
          return <section key={status.id}>
            <button type="button" onClick={() => toggleGroup(status.id)} aria-expanded={!isCollapsed} className="mb-2 flex items-center gap-2 rounded-lg px-2 py-1 text-sm font-semibold transition hover:bg-foreground/5">
              <Icon name="chevron" className={`h-4 w-4 transition-transform ${isCollapsed ? '-rotate-90' : ''}`} /><span style={{ color: status.colorCode }}>{statusLabel(status.name)}</span><span className="font-normal text-foreground/35">{groupedTasks.length}</span>
            </button>
            {!isCollapsed && <div className="overflow-x-auto rounded-xl border border-foreground/10"><table className="w-full min-w-[960px] table-fixed border-collapse text-left text-sm"><colgroup><col className="w-11" /><col /><col className="w-14" /><col className="w-52" /><col className="w-64" /><col className="w-32" /></colgroup><thead className="bg-foreground/[0.035] text-xs text-foreground/50"><tr>
              <th className="px-3 py-3"><input type="checkbox" checked={groupedTasks.length > 0 && groupedTasks.every((task) => selected.has(task.id))} onChange={() => setSelected((current) => { const next = new Set(current); if (groupedTasks.every((task) => selected.has(task.id))) groupedTasks.forEach((task) => next.delete(task.id)); else groupedTasks.forEach((task) => next.add(task.id)); return next; })} aria-label={t('taskTable.selectGroup', { name: statusLabel(status.name) })} className="h-4 w-4 accent-sky-400" /></th>
              <th className="px-3 py-3">{t('taskTable.colTask')}</th><th className="px-2 py-3 text-center">{t('taskTable.colComments')}</th><th className="px-3 py-3">{t('common.assignee')}</th><th className="px-3 py-3">{t('taskTable.colStatusLabel')}</th><th className="px-3 py-3">{t('common.dueDate')}</th>
            </tr></thead><tbody className="divide-y divide-foreground/[0.08]">{groupedTasks.map((task) => {
              const assignee = task.assigneeId ? memberById.get(task.assigneeId) : null;
              const taskLabels = task.labels ?? [];
              const isSaving = savingTasks.has(task.id);
              return <tr key={task.id} className="group transition-colors hover:bg-foreground/[0.035]">
                <td className="px-3 py-3"><input type="checkbox" checked={selected.has(task.id)} onChange={() => toggleOne(task.id)} aria-label={t('taskTable.selectTask', { title: task.title })} className="h-4 w-4 accent-sky-400" /></td>
                <td className="px-3 py-3"><button type="button" onClick={() => setInfoTask(task)} className="block w-full truncate text-left font-medium text-foreground/85 transition hover:text-sky-200">{task.title}</button>{task.description && <p className="mt-1 w-full truncate text-xs text-foreground/35">{task.description}</p>}</td>
                <td className="px-2 py-3 text-center"><button type="button" onClick={() => setCommentTask(task)} aria-label={t('taskTable.viewComments', { title: task.title, count: task.commentCount ?? 0 })} className="relative inline-flex h-8 w-8 items-center justify-center rounded-full border border-foreground/15 bg-foreground/[0.03] text-foreground/55 transition hover:border-sky-300/50 hover:bg-sky-300/10 hover:text-sky-200"><svg aria-hidden="true" viewBox="0 0 24 24" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="1.8"><path strokeLinecap="round" strokeLinejoin="round" d="M7 18.5 3.5 21V6.8A2.8 2.8 0 0 1 6.3 4h11.4a2.8 2.8 0 0 1 2.8 2.8v8.4a2.8 2.8 0 0 1-2.8 2.8H7Z" /></svg><span aria-hidden="true" className="absolute -right-1 -top-1 flex h-[17px] min-w-[17px] items-center justify-center rounded-full border border-surface bg-sky-400 px-1 text-[9px] font-bold leading-none text-inverse">{task.commentCount ?? 0}</span></button></td>
                <td className="px-3 py-2"><label className="flex h-9 min-w-0 items-center gap-2 rounded-lg px-1.5 transition hover:bg-foreground/5"><span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-sky-300/10 text-xs font-semibold text-sky-200">{assignee ? assignee.name.slice(0, 1) : <Icon name="plus" className="h-3.5 w-3.5" />}</span><select aria-label={t('taskTable.taskAssignee', { title: task.title })} title={assignee?.name ?? t('common.unassigned')} value={task.assigneeId ?? ''} disabled={isSaving} onChange={(event) => void updateTaskAssignee(task, event.target.value)} className="min-w-0 flex-1 appearance-none truncate bg-transparent text-xs leading-none text-foreground/85 outline-none disabled:opacity-50"><option className="bg-popover text-foreground" value="">{t('common.unassigned')}</option>{members.map((member) => <option className="bg-popover text-foreground" key={member.userId} value={member.userId}>{member.name}</option>)}</select><Icon name="chevron" className="h-3.5 w-3.5 shrink-0 text-foreground/45" /></label></td>
                <td className="px-3 py-2.5"><button type="button" aria-expanded={activePicker === task.id} onClick={(event) => { const target = event.currentTarget; if (activePicker === task.id) { setActivePicker(null); return; } pickerAnchorRef.current = target; makeRoomBelowPicker(target); setPickerPosition(getPickerPosition(target.getBoundingClientRect())); setActivePicker(task.id); setIsAddingLabel(false); }} className="flex min-h-9 w-full flex-wrap items-center gap-1.5 rounded-lg px-1 py-1 text-left transition hover:bg-foreground/5 focus:outline-none focus:ring-2 focus:ring-sky-300/40"><span className="rounded-md px-2.5 py-1 text-xs font-semibold" style={{ backgroundColor: `${statusById.get(task.statusId)?.colorCode ?? '#7dd3fc'}25`, color: statusById.get(task.statusId)?.colorCode ?? '#7dd3fc' }}>{statusLabel(statusById.get(task.statusId)?.name) ?? t('common.noStatus')}</span>{taskLabels.slice(0, 2).map((label) => <span key={label.id} className="rounded-full px-2 py-1 text-[10px] font-medium" style={{ backgroundColor: `${label.colorHex}22`, color: label.colorHex }}>{label.name}</span>)}{taskLabels.length > 2 && <span className="text-[10px] text-foreground/45">+{taskLabels.length - 2}</span>}{isSaving && <span className="ml-auto h-3 w-3 animate-spin rounded-full border border-foreground/25 border-t-sky-300" aria-label={t('common.saving')} />}</button></td>
                <td className="px-3 py-2"><button type="button" onClick={(event) => { setDueDateAnchor(event.currentTarget); setDueDateTask(task); }} aria-label={t('taskTable.changeDueDate', { title: task.title })} className="min-h-9 min-w-16 rounded-lg px-2 text-left text-sm text-foreground/65 transition hover:bg-foreground/5 hover:text-sky-200">{task.dueDate ? new Date(`${task.dueDate}T00:00:00`).toLocaleDateString(dateLocale(), { month: 'numeric', day: 'numeric' }) : <span className="text-foreground/30">{t('taskTable.addDate')}</span>}</button></td>
              </tr>;
            })}</tbody></table></div>}
          </section>;
        })}
      </div>}
    </section>
    {activePicker !== null && (() => {
      const task = tasks.find((item) => item.id === activePicker);
      if (!task) return null;
      const taskLabels = task.labels ?? [];
      const isSaving = savingTasks.has(task.id);
      return createPortal(<div ref={pickerRef} role="dialog" aria-label={t('taskTable.pickerLabel')} className="fixed z-[100] w-[min(320px,calc(100vw-24px))] overflow-y-auto rounded-xl border border-foreground/15 bg-popover p-3 text-foreground shadow-2xl shadow-black/50" style={{ top: pickerPosition.top, left: pickerPosition.left, maxHeight: pickerPosition.maxHeight }}>
        <div className="flex items-center justify-between"><p className="text-xs font-semibold text-foreground/55">{t('taskTable.changeStatus')}</p><button type="button" onClick={() => setActivePicker(null)} aria-label={t('taskTable.closeMenu')} className="rounded px-1 text-foreground/45 hover:bg-foreground/10">×</button></div>
        <div className="mt-2 grid grid-cols-2 gap-1.5">{statuses.map((option) => <button key={option.id} type="button" onClick={() => void changeStatus(task, option.id)} className="truncate rounded-lg px-2 py-2 text-left text-xs transition hover:bg-foreground/10" style={{ color: option.colorCode, backgroundColor: task.statusId === option.id ? `${option.colorCode}20` : undefined }}>{task.statusId === option.id ? '✓ ' : ''}{statusLabel(option.name)}</button>)}</div>
        <div className="my-3 border-t border-foreground/10" />
        <div className="flex items-center justify-between"><p className="text-xs font-semibold text-foreground/55">{t('task.labels')}</p><button type="button" onClick={() => setIsAddingLabel((current) => !current)} className="rounded-md px-2 py-1 text-xs font-medium text-sky-200 transition hover:bg-sky-300/10">{t('task.addLabel')}</button></div>
        <div className="mt-2 space-y-1">{labels.length ? labels.map((label) => { const checked = taskLabels.some((item) => item.id === label.id); const editing = editingLabelId === label.id; return <div key={label.id} className="rounded-lg px-1.5 py-1 transition hover:bg-foreground/5">{editing ? <div className="space-y-2"><input value={editingLabelName} onChange={(event) => setEditingLabelName(event.target.value)} maxLength={50} aria-label={t('task.editLabelName')} className="h-8 w-full rounded-md border border-foreground/10 bg-surface px-2 text-xs text-foreground outline-none placeholder:text-foreground/40" /><div className="flex items-center justify-between"><div className="flex gap-1">{LABEL_COLORS.map((color) => <button key={color.value} type="button" aria-label={t('common.colorAria', { color: color.value })} aria-pressed={editingLabelColor === color.value} onClick={() => setEditingLabelColor(color.value)} className={`h-5 w-5 rounded-full border-2 transition ${editingLabelColor === color.value ? 'scale-110 border-foreground shadow-[0_0_0_1px_rgba(255,255,255,0.35)]' : 'border-transparent'}`} style={{ backgroundColor: color.hex }} />)}</div><div className="flex gap-1"><button type="button" onClick={() => setEditingLabelId(null)} className="rounded px-2 py-1 text-[10px] text-foreground/45 hover:bg-foreground/5">{t('common.cancel')}</button><button type="button" onClick={() => void updateLabel(label)} className="rounded bg-sky-400 px-2 py-1 text-[10px] font-semibold text-inverse">{t('common.save')}</button></div></div></div> : <div className="flex items-center gap-1"><label className="flex min-w-0 flex-1 cursor-pointer items-center gap-2 rounded-md py-1 text-xs"><input type="checkbox" checked={checked} disabled={isSaving} onChange={() => toggleLabel(task, label)} className="h-3.5 w-3.5 accent-sky-400" /><span className="h-3 w-3 shrink-0 rounded-full" style={{ backgroundColor: label.colorHex }} /><span className="min-w-0 flex-1 truncate text-foreground/75">{label.name}</span>{checked && <span className="text-sky-300">✓</span>}</label><button type="button" onClick={() => { setEditingLabelId(label.id); setEditingLabelName(label.name); setEditingLabelColor(label.color); }} aria-label={t('taskTable.editLabelAria', { name: label.name })} className="rounded px-1.5 py-1 text-[10px] text-foreground/40 hover:bg-foreground/10 hover:text-foreground">{t('common.edit')}</button><button type="button" onClick={() => void deleteLabel(label)} aria-label={t('taskTable.deleteLabelAria', { name: label.name })} className="rounded px-1.5 py-1 text-[10px] text-red-200/60 hover:bg-red-400/10 hover:text-red-200">{t('common.delete')}</button></div>}</div>; }) : <p className="px-2 py-2 text-xs text-foreground/35">{t('taskTable.noLabels')}</p>}</div>
        {isAddingLabel && <form className="mt-3 border-t border-foreground/10 pt-3" onSubmit={(event) => { event.preventDefault(); void createLabel(task); }}><label className="sr-only" htmlFor={`label-name-${task.id}`}>{t('task.newLabelName')}</label><input id={`label-name-${task.id}`} autoFocus value={newLabelName} onChange={(event) => setNewLabelName(event.target.value)} maxLength={50} placeholder={t('task.labelNamePlaceholder')} className="h-9 w-full rounded-lg border border-foreground/10 bg-surface px-2.5 text-xs text-foreground outline-none placeholder:text-foreground/40 focus:border-sky-300/50" /><div className="mt-2 flex items-center justify-between gap-2"><div className="flex gap-1">{LABEL_COLORS.map((color) => <button key={color.value} type="button" aria-label={t('common.colorAria', { color: color.value })} aria-pressed={newLabelColor === color.value} onClick={() => setNewLabelColor(color.value)} className={`h-6 w-6 rounded-full border-2 transition ${newLabelColor === color.value ? 'scale-110 border-foreground shadow-[0_0_0_1px_rgba(255,255,255,0.35)]' : 'border-transparent'}`} style={{ backgroundColor: color.hex }} />)}</div><button type="submit" disabled={!newLabelName.trim()} className="rounded-lg bg-sky-400 px-3 py-1.5 text-xs font-semibold text-inverse disabled:opacity-40">{t('common.add')}</button></div></form>}
      </div>, document.body);
    })()}
    {commentTask && <TaskCommentsDialog projectId={id} task={commentTask} onClose={() => setCommentTask(null)} onCountChange={updateCommentCount} />}
    {infoTask && <TaskInfoDialog projectId={id} task={infoTask} members={members} statuses={statuses} onClose={() => setInfoTask(null)} onUpdated={(updated) => setTasks((current) => current.map((task) => task.id === updated.id ? { ...task, ...updated } : task))} onLabelsChanged={(nextLabels) => { setLabels(nextLabels); const labelsById = new Map(nextLabels.map((label) => [label.id, label])); setTasks((current) => current.map((task) => ({ ...task, labels: (task.labels ?? []).flatMap((label) => { const latest = labelsById.get(label.id); return latest ? [latest] : []; }) }))); }} />}
    {dueDateTask && dueDateAnchor && <TaskDueDatePopover projectId={id} task={dueDateTask} anchor={dueDateAnchor} onClose={() => { setDueDateTask(null); setDueDateAnchor(null); }} onUpdated={(updated) => { setTasks((current) => current.map((task) => task.id === updated.id ? { ...task, ...updated } : task)); setDueDateTask(null); setDueDateAnchor(null); }} />}
  </ProjectShell>;
}
