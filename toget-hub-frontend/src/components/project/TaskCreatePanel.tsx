import { FormEvent, useEffect, useState } from 'react';
import axios from 'axios';
import axiosInstance from '@/api/axiosInstance';
import type { ProjectMember, ProjectStatus, ProjectTask } from '@/types/project';
import { useTranslation } from 'react-i18next';
import DateInput from '@/components/common/DateInput';
import { statusLabel } from '@/i18n';

interface TaskCreatePanelProps {
  projectId: number;
  statuses: ProjectStatus[];
  members: ProjectMember[];
  onCreated: (task: ProjectTask) => void;
  onClose: () => void;
}

export default function TaskCreatePanel({ projectId, statuses, members, onCreated, onClose }: TaskCreatePanelProps) {
  const { t } = useTranslation();
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [assigneeId, setAssigneeId] = useState('');
  const [statusId, setStatusId] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!statusId && statuses[0]) setStatusId(String(statuses[0].id));
  }, [statusId, statuses]);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (!title.trim() || isSubmitting) return;
    setIsSubmitting(true);
    setError(null);
    try {
      const { data } = await axiosInstance.post<ProjectTask>(`/projects/${projectId}/tasks`, {
        title: title.trim(),
        description: description.trim() || null,
        assigneeId: assigneeId ? Number(assigneeId) : null,
        statusId: statusId ? Number(statusId) : null,
        dueDate: dueDate || null,
      });
      onCreated(data);
    } catch (requestError) {
      setError(axios.isAxiosError<{ message?: string }>(requestError) ? requestError.response?.data?.message ?? t('taskCreate.createFailed') : t('taskCreate.createFailed'));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="seed-page-enter rounded-2xl border border-sky-300/25 bg-raised p-5 shadow-xl shadow-black/15">
      <div className="flex items-center justify-between gap-4">
        <div><p className="text-xs font-semibold tracking-wide text-sky-300">NEW TASK</p><h2 className="mt-1 font-semibold">{t('taskCreate.title')}</h2></div>
        <button type="button" onClick={onClose} className="rounded-lg px-2.5 py-1.5 text-sm text-foreground/50 hover:bg-foreground/5 hover:text-foreground">{t('common.close')}</button>
      </div>
      <div className="mt-5 grid gap-4 lg:grid-cols-2">
        <label className="lg:col-span-2"><span className="mb-1.5 block text-xs text-foreground/50">{t('common.title')}</span><input value={title} onChange={(event) => setTitle(event.target.value)} maxLength={300} required className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" placeholder={t('taskCreate.titlePlaceholder')} /></label>
        <label><span className="mb-1.5 block text-xs text-foreground/50">{t('common.assignee')}</span><select value={assigneeId} onChange={(event) => setAssigneeId(event.target.value)} className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60"><option value="">{t('common.unassigned')}</option>{members.map((member) => <option key={member.userId} value={member.userId}>{member.name}</option>)}</select></label>
        <label><span className="mb-1.5 block text-xs text-foreground/50">{t('common.status')}</span><select value={statusId} onChange={(event) => setStatusId(event.target.value)} className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60">{statuses.map((status) => <option key={status.id} value={status.id}>{statusLabel(status.name)}</option>)}</select></label>
        <label><span className="mb-1.5 block text-xs text-foreground/50">{t('common.dueDate')}</span><DateInput value={dueDate} onChange={setDueDate} className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label>
        <label className="lg:col-span-2"><span className="mb-1.5 block text-xs text-foreground/50">{t('common.description')}</span><textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={4} className="w-full resize-none rounded-xl border border-foreground/10 bg-surface px-3 py-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" placeholder={t('taskCreate.descPlaceholder')} /></label>
      </div>
      {error && <p className="mt-3 text-sm text-red-300">{error}</p>}
      <div className="mt-5 flex justify-end gap-2"><button type="button" onClick={onClose} className="h-10 rounded-xl px-4 text-sm text-foreground/60 hover:bg-foreground/5">{t('common.cancel')}</button><button type="submit" disabled={isSubmitting} className="h-10 rounded-xl bg-sky-400 px-5 text-sm font-semibold text-inverse hover:bg-sky-300 disabled:opacity-50">{isSubmitting ? t('common.creating') : t('taskCreate.submit')}</button></div>
    </form>
  );
}
