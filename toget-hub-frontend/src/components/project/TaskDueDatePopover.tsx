import { FormEvent, useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import axios from 'axios';
import axiosInstance from '@/api/axiosInstance';
import type { ProjectTask } from '@/types/project';
import { useTranslation } from 'react-i18next';
import DateInput from '@/components/common/DateInput';

interface TaskDueDatePopoverProps {
  projectId: number;
  task: ProjectTask;
  anchor: HTMLElement;
  onClose: () => void;
  onUpdated: (task: ProjectTask) => void;
}

export default function TaskDueDatePopover({ projectId, task, anchor, onClose, onUpdated }: TaskDueDatePopoverProps) {
  const { t } = useTranslation();
  const popupRef = useRef<HTMLFormElement | null>(null);
  const [dueDate, setDueDate] = useState(task.dueDate ?? '');
  const [position, setPosition] = useState({ top: 0, left: 0 });
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const updatePosition = () => {
      const rect = anchor.getBoundingClientRect();
      const width = Math.min(280, window.innerWidth - 24);
      setPosition({ top: rect.bottom + 6, left: Math.max(12, Math.min(rect.left, window.innerWidth - width - 12)) });
    };
    const rect = anchor.getBoundingClientRect();
    const desiredHeight = Math.min(240, window.innerHeight - 24);
    const missingSpace = rect.bottom + desiredHeight + 12 - window.innerHeight;
    if (missingSpace > 0) window.scrollBy({ top: missingSpace, behavior: 'smooth' });
    updatePosition();
    window.addEventListener('resize', updatePosition);
    window.addEventListener('scroll', updatePosition, true);
    const onPointerDown = (event: PointerEvent) => {
      const target = event.target as Node;
      if (!popupRef.current?.contains(target) && !anchor.contains(target)) onClose();
    };
    const onKeyDown = (event: KeyboardEvent) => { if (event.key === 'Escape') onClose(); };
    document.addEventListener('pointerdown', onPointerDown);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      window.removeEventListener('resize', updatePosition);
      window.removeEventListener('scroll', updatePosition, true);
      document.removeEventListener('pointerdown', onPointerDown);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [anchor, onClose]);

  const save = async (event: FormEvent) => {
    event.preventDefault();
    if (isSaving) return;
    setIsSaving(true); setError(null);
    try {
      const { data } = await axiosInstance.put<ProjectTask>(`/projects/${projectId}/tasks/${task.id}`, {
        title: task.title, description: task.description, assigneeId: task.assigneeId,
        statusId: task.statusId, dueDate: dueDate || null,
        labelIds: (task.labels ?? []).map((label) => label.id),
      });
      onUpdated(data);
      onClose();
    } catch (requestError) {
      setError(axios.isAxiosError<{ message?: string }>(requestError)
        ? requestError.response?.data?.message ?? t('taskDueDate.saveFailed')
        : t('taskDueDate.saveFailed'));
    } finally { setIsSaving(false); }
  };

  return createPortal(<form ref={popupRef} onSubmit={(event) => void save(event)} className="fixed z-[110] w-[min(280px,calc(100vw-24px))] rounded-xl border border-foreground/15 bg-popover p-3.5 text-foreground shadow-2xl shadow-black/50" style={{ top: position.top, left: position.left }}>
    <div className="flex items-center justify-between"><p className="text-xs font-semibold text-foreground/75">{t('taskDueDate.title')}</p><button type="button" onClick={onClose} aria-label={t('taskDueDate.close')} className="rounded px-1 text-lg leading-none text-foreground/40 hover:bg-foreground/10 hover:text-foreground">×</button></div>
    <label className="mt-3 block"><span className="sr-only">{t('taskDueDate.dateLabel')}</span><DateInput autoFocus value={dueDate} onChange={setDueDate} className="h-10 w-full rounded-lg border border-foreground/10 bg-surface px-2.5 text-sm text-foreground outline-none [color-scheme:dark] focus:border-sky-300/50" /></label>
    {error && <p role="alert" className="mt-2 text-xs text-red-200">{error}</p>}
    <div className="mt-3 flex items-center justify-between"><button type="button" onClick={() => setDueDate('')} className="rounded-md px-2 py-1.5 text-xs text-foreground/45 hover:bg-foreground/5 hover:text-foreground">{t('taskDueDate.clear')}</button><div className="flex gap-1.5"><button type="button" onClick={onClose} className="rounded-md px-2.5 py-1.5 text-xs text-foreground/50 hover:bg-foreground/5">{t('common.cancel')}</button><button type="submit" disabled={isSaving} className="rounded-md bg-sky-400 px-3 py-1.5 text-xs font-semibold text-inverse hover:bg-sky-300 disabled:opacity-50">{isSaving ? t('common.saving') : t('common.save')}</button></div></div>
  </form>, document.body);
}
