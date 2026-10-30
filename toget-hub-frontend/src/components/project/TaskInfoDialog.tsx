import { FormEvent, useEffect, useState } from 'react';
import axios from 'axios';
import axiosInstance from '@/api/axiosInstance';
import type { LabelColor, ProjectLabel, ProjectMember, ProjectStatus, ProjectTask, TaskDetail } from '@/types/project';
import { useTranslation } from 'react-i18next';
import DateInput from '@/components/common/DateInput';
import { statusLabel } from '@/i18n';

const LABEL_COLORS: Array<{ value: LabelColor; hex: string }> = [
  { value: 'BLUE', hex: '#3B82F6' }, { value: 'GREEN', hex: '#22C55E' },
  { value: 'YELLOW', hex: '#EAB308' }, { value: 'ORANGE', hex: '#F97316' },
  { value: 'RED', hex: '#EF4444' }, { value: 'PURPLE', hex: '#A855F7' },
  { value: 'PINK', hex: '#EC4899' }, { value: 'GRAY', hex: '#6B7280' },
];

interface TaskInfoDialogProps {
  projectId: number;
  task: ProjectTask;
  members: ProjectMember[];
  statuses: ProjectStatus[];
  onClose: () => void;
  onUpdated: (task: ProjectTask) => void;
  onLabelsChanged?: (labels: ProjectLabel[]) => void;
}

function getMessage(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error)
    ? error.response?.data?.message ?? fallback
    : fallback;
}

export default function TaskInfoDialog({ projectId, task, members, statuses, onClose, onUpdated, onLabelsChanged }: TaskInfoDialogProps) {
  const { t } = useTranslation();
  const [labels, setLabels] = useState<ProjectLabel[]>([]);
  const [selectedLabelIds, setSelectedLabelIds] = useState<Set<number>>(new Set((task.labels ?? []).map((label) => label.id)));
  const [newLabelName, setNewLabelName] = useState('');
  const [newLabelColor, setNewLabelColor] = useState<LabelColor>('BLUE');
  const [isAddingLabel, setIsAddingLabel] = useState(false);
  const [editingLabelId, setEditingLabelId] = useState<number | null>(null);
  const [editingLabelName, setEditingLabelName] = useState('');
  const [editingLabelColor, setEditingLabelColor] = useState<LabelColor>('BLUE');
  const [isMutatingLabel, setIsMutatingLabel] = useState(false);
  const [title, setTitle] = useState(task.title);
  const [description, setDescription] = useState(task.description ?? '');
  const [assigneeId, setAssigneeId] = useState(task.assigneeId ? String(task.assigneeId) : '');
  const [statusId, setStatusId] = useState(String(task.statusId));
  const [dueDate, setDueDate] = useState(task.dueDate ?? '');
  const [isLoading, setIsLoading] = useState(true);
  const [isReady, setIsReady] = useState(false);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    const load = async () => {
      try {
        const [taskResponse, labelResponse] = await Promise.all([
          axiosInstance.get<TaskDetail>(`/projects/${projectId}/tasks/${task.id}`),
          axiosInstance.get<ProjectLabel[]>(`/projects/${projectId}/labels`),
        ]);
        if (cancelled) return;
        const data = taskResponse.data;
        setLabels(labelResponse.data);
        setSelectedLabelIds(new Set((data.labels ?? []).map((label) => label.id)));
        setTitle(data.title);
        setDescription(data.description ?? '');
        setAssigneeId(data.assigneeId ? String(data.assigneeId) : '');
        setStatusId(String(data.statusId));
        setDueDate(data.dueDate ?? '');
        setIsReady(true);
      } catch (requestError) {
        if (!cancelled) setError(getMessage(requestError, t('taskInfo.loadFailed')));
      } finally {
        if (!cancelled) setIsLoading(false);
      }
    };
    void load();
    return () => { cancelled = true; };
  }, [projectId, task.id, t]);

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => { if (event.key === 'Escape') onClose(); };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [onClose]);

  const toggleLabel = (labelId: number) => setSelectedLabelIds((current) => {
    const next = new Set(current);
    if (next.has(labelId)) next.delete(labelId); else next.add(labelId);
    return next;
  });

  const createLabel = async () => {
    if (!newLabelName.trim() || isMutatingLabel) return;
    setIsMutatingLabel(true); setError(null);
    try {
      const { data } = await axiosInstance.post<ProjectLabel>(`/projects/${projectId}/labels`, {
        name: newLabelName.trim(), color: newLabelColor,
      });
      const nextLabels = [...labels, data];
      setLabels(nextLabels);
      onLabelsChanged?.(nextLabels);
      setSelectedLabelIds((current) => new Set(current).add(data.id));
      setNewLabelName(''); setIsAddingLabel(false);
    } catch (requestError) { setError(getMessage(requestError, t('taskInfo.labelCreateFailed'))); }
    finally { setIsMutatingLabel(false); }
  };

  const updateLabel = async (label: ProjectLabel) => {
    if (!editingLabelName.trim() || isMutatingLabel) return;
    setIsMutatingLabel(true); setError(null);
    try {
      const { data } = await axiosInstance.put<ProjectLabel>(`/projects/${projectId}/labels/${label.id}`, {
        name: editingLabelName.trim(), color: editingLabelColor,
      });
      const nextLabels = labels.map((item) => item.id === label.id ? data : item);
      setLabels(nextLabels);
      onLabelsChanged?.(nextLabels);
      setEditingLabelId(null);
    } catch (requestError) { setError(getMessage(requestError, t('taskInfo.labelUpdateFailed'))); }
    finally { setIsMutatingLabel(false); }
  };

  const deleteLabel = async (label: ProjectLabel) => {
    if (isMutatingLabel || !window.confirm(t('task.labelDeleteConfirm', { name: label.name }))) return;
    setIsMutatingLabel(true); setError(null);
    try {
      await axiosInstance.delete(`/projects/${projectId}/labels/${label.id}`);
      const nextLabels = labels.filter((item) => item.id !== label.id);
      setLabels(nextLabels);
      onLabelsChanged?.(nextLabels);
      setSelectedLabelIds((current) => { const next = new Set(current); next.delete(label.id); return next; });
      if (editingLabelId === label.id) setEditingLabelId(null);
    } catch (requestError) { setError(getMessage(requestError, t('taskInfo.labelDeleteFailed'))); }
    finally { setIsMutatingLabel(false); }
  };

  const save = async (event: FormEvent) => {
    event.preventDefault();
    if (!title.trim() || !isReady || isSaving || isMutatingLabel) return;
    setIsSaving(true); setError(null);
    try {
      const { data } = await axiosInstance.put<ProjectTask>(`/projects/${projectId}/tasks/${task.id}`, {
        title: title.trim(), description: description.trim() || null,
        assigneeId: assigneeId ? Number(assigneeId) : null, statusId: Number(statusId),
        dueDate: dueDate || null, labelIds: Array.from(selectedLabelIds),
      });
      onUpdated(data);
      onClose();
    } catch (requestError) {
      setError(axios.isAxiosError<{ message?: string }>(requestError)
        ? requestError.response?.data?.message ?? t('task.updateFailed')
        : t('task.updateFailed'));
    } finally { setIsSaving(false); }
  };

  return <div className="fixed inset-0 z-[120] flex items-center justify-center bg-transparent p-4 backdrop-blur-[2px] backdrop-contrast-75" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
    <section role="dialog" aria-modal="true" aria-labelledby="task-info-title" className="flex max-h-[85vh] w-full max-w-xl flex-col overflow-hidden rounded-2xl border border-foreground/15 bg-raised shadow-2xl shadow-black/50">
      <header className="flex items-start justify-between gap-4 border-b border-foreground/10 px-5 py-4 sm:px-6"><div className="min-w-0"><p className="text-xs font-semibold tracking-wide text-sky-300">TASK INFORMATION</p><h2 id="task-info-title" className="mt-1 truncate text-lg font-semibold">{t('taskInfo.title')}</h2></div><button type="button" onClick={onClose} aria-label={t('taskInfo.close')} className="rounded-lg px-2 py-1 text-xl leading-none text-foreground/45 transition hover:bg-foreground/10 hover:text-foreground">×</button></header>
      <form onSubmit={(event) => void save(event)} className="min-h-0 flex-1 overflow-y-auto p-5 sm:p-6">
        {error && <p role="alert" className="mb-4 rounded-lg border border-red-300/20 bg-red-400/10 px-3 py-2 text-sm text-red-200">{error}</p>}
        {isLoading ? <p className="py-12 text-center text-sm text-foreground/45">{t('taskInfo.loading')}</p> : !isReady ? <p className="py-12 text-center text-sm text-foreground/45">{t('taskInfo.notReady')}</p> : <div className="space-y-4">
          <label className="block"><span className="mb-1.5 block text-xs font-medium text-foreground/55">{t('taskInfo.taskTitle')}</span><input autoFocus value={title} onChange={(event) => setTitle(event.target.value)} maxLength={300} required className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm text-foreground outline-none focus:border-sky-300/40" /></label>
          <label className="block"><span className="mb-1.5 block text-xs font-medium text-foreground/55">{t('common.description')}</span><textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={4} className="w-full resize-y rounded-xl border border-foreground/10 bg-surface px-3 py-2.5 text-sm leading-6 text-foreground outline-none focus:border-sky-300/40" placeholder={t('taskInfo.descPlaceholder')} /></label>
          <div className="grid gap-3 sm:grid-cols-2">
            <label className="block"><span className="mb-1.5 block text-xs font-medium text-foreground/55">{t('common.assignee')}</span><select value={assigneeId} onChange={(event) => setAssigneeId(event.target.value)} className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm text-foreground outline-none focus:border-sky-300/40"><option className="bg-popover text-foreground" value="">{t('common.unassigned')}</option>{members.map((member) => <option className="bg-popover text-foreground" key={member.userId} value={member.userId}>{member.name}</option>)}</select></label>
            <label className="block"><span className="mb-1.5 block text-xs font-medium text-foreground/55">{t('common.status')}</span><select value={statusId} onChange={(event) => setStatusId(event.target.value)} className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm text-foreground outline-none focus:border-sky-300/40">{statuses.map((status) => <option className="bg-popover text-foreground" key={status.id} value={status.id}>{statusLabel(status.name)}</option>)}</select></label>
            <label className="block sm:col-span-2"><span className="mb-1.5 block text-xs font-medium text-foreground/55">{t('common.dueDate')}</span><DateInput value={dueDate} onChange={setDueDate} className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm text-foreground outline-none focus:border-sky-300/40" /></label>
          </div>
          <div className="border-t border-foreground/10 pt-4">
            <div className="flex items-center justify-between gap-3"><p className="text-xs font-medium text-foreground/55">{t('task.labels')}</p><button type="button" onClick={() => setIsAddingLabel((current) => !current)} className="rounded-lg px-2 py-1 text-xs font-semibold text-sky-200 hover:bg-sky-300/10">{t('task.addLabel')}</button></div>
            <div className="mt-2 space-y-1.5">{labels.length === 0 ? <p className="rounded-lg border border-dashed border-foreground/10 px-3 py-3 text-xs text-foreground/40">{t('taskInfo.noLabels')}</p> : labels.map((label) => <div key={label.id} className="rounded-lg border border-foreground/10 bg-surface/70 p-2.5">
              {editingLabelId === label.id ? <div className="space-y-2">
                <input aria-label={t('task.editLabelName')} value={editingLabelName} onChange={(event) => setEditingLabelName(event.target.value)} maxLength={50} className="h-9 w-full rounded-lg border border-foreground/10 bg-raised px-2.5 text-xs text-foreground outline-none focus:border-sky-300/40" />
                <div className="flex flex-wrap gap-1.5">{LABEL_COLORS.map((color) => <button key={color.value} type="button" aria-label={t('common.colorAria', { color: color.value })} aria-pressed={editingLabelColor === color.value} onClick={() => setEditingLabelColor(color.value)} className={`h-6 w-6 rounded-full border-2 ${editingLabelColor === color.value ? 'border-foreground ring-1 ring-foreground/40' : 'border-transparent'}`} style={{ backgroundColor: color.hex }} />)}</div>
                <div className="flex justify-end gap-2"><button type="button" onClick={() => setEditingLabelId(null)} className="px-2 py-1 text-xs text-foreground/50">{t('common.cancel')}</button><button type="button" disabled={isMutatingLabel || !editingLabelName.trim()} onClick={() => void updateLabel(label)} className="rounded-md bg-sky-400 px-2.5 py-1 text-xs font-semibold text-inverse disabled:opacity-40">{t('common.save')}</button></div>
              </div> : <div className="flex items-center gap-2"><label className="flex min-w-0 flex-1 cursor-pointer items-center gap-2 text-xs"><input type="checkbox" checked={selectedLabelIds.has(label.id)} onChange={() => toggleLabel(label.id)} className="h-4 w-4 accent-sky-400" /><span className="h-3 w-3 shrink-0 rounded-full" style={{ backgroundColor: label.colorHex }} /><span className="truncate text-foreground/80">{label.name}</span></label><button type="button" onClick={() => { setEditingLabelId(label.id); setEditingLabelName(label.name); setEditingLabelColor(label.color); }} className="px-1.5 py-1 text-xs text-foreground/45 hover:text-foreground">{t('common.edit')}</button><button type="button" disabled={isMutatingLabel} onClick={() => void deleteLabel(label)} className="px-1.5 py-1 text-xs text-red-200/70 hover:text-red-200 disabled:opacity-40">{t('common.delete')}</button></div>}
            </div>)}</div>
            {isAddingLabel && <div className="mt-3 space-y-2 rounded-xl border border-sky-300/15 bg-surface p-3"><input aria-label={t('task.newLabelName')} value={newLabelName} onChange={(event) => setNewLabelName(event.target.value)} onKeyDown={(event) => { if (event.key === 'Enter') { event.preventDefault(); void createLabel(); } }} maxLength={50} placeholder={t('task.labelNamePlaceholder')} className="h-9 w-full rounded-lg border border-foreground/10 bg-raised px-2.5 text-xs text-foreground outline-none placeholder:text-foreground/35 focus:border-sky-300/40" /><div className="flex flex-wrap gap-1.5">{LABEL_COLORS.map((color) => <button key={color.value} type="button" aria-label={t('common.colorAria', { color: color.value })} aria-pressed={newLabelColor === color.value} onClick={() => setNewLabelColor(color.value)} className={`h-6 w-6 rounded-full border-2 ${newLabelColor === color.value ? 'border-foreground ring-1 ring-foreground/40' : 'border-transparent'}`} style={{ backgroundColor: color.hex }} />)}</div><div className="flex justify-end"><button type="button" disabled={!newLabelName.trim() || isMutatingLabel} onClick={() => void createLabel()} className="rounded-md bg-sky-400 px-3 py-1.5 text-xs font-semibold text-inverse disabled:opacity-40">{t('taskInfo.createLabel')}</button></div></div>}
          </div>
        </div>}
        <footer className="mt-6 flex justify-end gap-2 border-t border-foreground/10 pt-4"><button type="button" onClick={onClose} className="rounded-lg px-4 py-2 text-sm text-foreground/55 transition hover:bg-foreground/5 hover:text-foreground">{t('common.close')}</button><button type="submit" disabled={!isReady || isSaving || isMutatingLabel || !title.trim()} className="rounded-lg bg-sky-400 px-4 py-2 text-sm font-semibold text-inverse transition hover:bg-sky-300 disabled:cursor-not-allowed disabled:opacity-40">{isSaving ? t('common.saving') : t('taskInfo.saveChanges')}</button></footer>
      </form>
    </section>
  </div>;
}
