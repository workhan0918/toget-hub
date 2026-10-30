import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import ProjectShell from '@/components/project/ProjectShell';
import type { User } from '@/types';
import type { ProjectDetail, ProjectMember, ProjectStatus, TaskComment, TaskDetail } from '@/types/project';
import { useTranslation } from 'react-i18next';
import DateInput from '@/components/common/DateInput';
import { dateLocale, statusLabel } from '@/i18n';

function errorText(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error) ? error.response?.data?.message ?? fallback : fallback;
}

export default function TaskDetailPage() {
  const { t } = useTranslation();
  const { projectId, taskId } = useParams();
  const navigate = useNavigate();
  const pid = Number(projectId); const tid = Number(taskId);
  const [project, setProject] = useState<ProjectDetail | null>(null);
  const [task, setTask] = useState<TaskDetail | null>(null);
  const [members, setMembers] = useState<ProjectMember[]>([]);
  const [statuses, setStatuses] = useState<ProjectStatus[]>([]);
  const [user, setUser] = useState<User | null>(null);
  const [isEditing, setIsEditing] = useState(false);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [assigneeId, setAssigneeId] = useState('');
  const [statusId, setStatusId] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [comment, setComment] = useState('');
  const [replyTo, setReplyTo] = useState<number | null>(null);
  const [editingCommentId, setEditingCommentId] = useState<number | null>(null);
  const [editingContent, setEditingContent] = useState('');
  const [isLoading, setIsLoading] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!Number.isFinite(pid) || !Number.isFinite(tid)) return;
    setIsLoading(true); setError(null);
    try {
      const [projectResponse, taskResponse, memberResponse, statusResponse, userResponse] = await Promise.all([
        cachedGet<ProjectDetail>(`/projects/${pid}`), cachedGet<TaskDetail>(`/projects/${pid}/tasks/${tid}`), cachedGet<ProjectMember[]>(`/projects/${pid}/members`), cachedGet<ProjectStatus[]>(`/projects/${pid}/statuses`), cachedGet<User>('/users/me'),
      ]);
      const nextTask = taskResponse.data;
      setProject(projectResponse.data); setTask(nextTask); setMembers(memberResponse.data); setStatuses([...statusResponse.data].sort((a, b) => a.position - b.position)); setUser(userResponse.data);
      setTitle(nextTask.title); setDescription(nextTask.description ?? ''); setAssigneeId(nextTask.assigneeId ? String(nextTask.assigneeId) : ''); setStatusId(String(nextTask.statusId)); setDueDate(nextTask.dueDate ?? '');
    } catch (requestError) { setError(errorText(requestError, t('taskDetail.loadFailed'))); }
    finally { setIsLoading(false); }
  }, [pid, tid, t]);
  useEffect(() => { void load(); }, [load]);

  const status = statuses.find((item) => item.id === task?.statusId);
  const assignee = members.find((member) => member.userId === task?.assigneeId);
  const canDeleteTask = user?.id === project?.ownerId || user?.id === task?.creatorId;
  const topComments = useMemo(() => (task?.comments ?? []).filter((item) => item.parentId === null), [task]);
  const repliesByParent = useMemo(() => {
    const map = new Map<number, TaskComment[]>();
    (task?.comments ?? []).filter((item) => item.parentId !== null).forEach((item) => { const parentId = item.parentId as number; map.set(parentId, [...(map.get(parentId) ?? []), item]); });
    return map;
  }, [task]);

  const handleUpdate = async (event: FormEvent) => {
    event.preventDefault(); if (!task || !title.trim() || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try {
      const { data } = await axiosInstance.put<TaskDetail>(`/projects/${pid}/tasks/${tid}`, { title: title.trim(), description: description.trim() || null, assigneeId: assigneeId ? Number(assigneeId) : null, statusId: Number(statusId), dueDate: dueDate || null });
      setTask((current) => current ? { ...current, ...data } : current); setIsEditing(false);
    } catch (requestError) { setError(errorText(requestError, t('task.updateFailed'))); }
    finally { setIsSubmitting(false); }
  };
  const handleDeleteTask = async () => {
    if (!task || !window.confirm(t('taskDetail.deleteConfirm', { title: task.title }))) return;
    try { await axiosInstance.delete(`/projects/${pid}/tasks/${tid}`); navigate(`/projects/${pid}/tableview`); }
    catch (requestError) { setError(errorText(requestError, t('taskDetail.deleteFailed'))); }
  };
  const handleCreateComment = async (event: FormEvent) => {
    event.preventDefault(); if (!comment.trim() || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try { await axiosInstance.post(`/projects/${pid}/tasks/${tid}/comments`, { content: comment.trim(), parentId: replyTo }); setComment(''); setReplyTo(null); await load(); }
    catch (requestError) { setError(errorText(requestError, t('task.commentCreateFailed'))); }
    finally { setIsSubmitting(false); }
  };
  const handleUpdateComment = async (commentId: number) => {
    if (!editingContent.trim()) return;
    try { await axiosInstance.put(`/projects/${pid}/tasks/${tid}/comments/${commentId}`, { content: editingContent.trim() }); setEditingCommentId(null); setEditingContent(''); await load(); }
    catch (requestError) { setError(errorText(requestError, t('task.commentUpdateFailed'))); }
  };
  const handleDeleteComment = async (commentId: number) => {
    if (!window.confirm(t('task.commentDeleteConfirm'))) return;
    try { await axiosInstance.delete(`/projects/${pid}/tasks/${tid}/comments/${commentId}`); await load(); }
    catch (requestError) { setError(errorText(requestError, t('task.commentDeleteFailed'))); }
  };

  if (isLoading) return <main className="min-h-screen bg-canvas p-10 text-center text-foreground/55">{t('taskDetail.loading')}</main>;
  if (!project || !task) return <main className="min-h-screen bg-canvas p-10 text-center text-red-300">{error ?? t('task.notFound')}</main>;

  const CommentCard = ({ item, reply = false }: { item: TaskComment; reply?: boolean }) => <article className={`${reply ? 'ml-8 border-l-2 border-foreground/10 pl-4' : ''}`}><div className="rounded-xl border border-foreground/10 bg-foreground/[0.025] p-4"><div className="flex items-start justify-between gap-3"><div className="flex min-w-0 items-center gap-3"><span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-sky-400/10 text-sm font-semibold text-sky-300">{item.author.slice(0, 1)}</span><div><p className="text-sm font-semibold">{item.author}</p><p className="text-[11px] text-foreground/30">{new Date(item.createdAt).toLocaleString(dateLocale())}{!item.deleted && new Date(item.updatedAt).getTime() > new Date(item.createdAt).getTime() && <span className="ml-1 text-[10px] text-foreground/25">{t('common.edited')}</span>}</p></div></div>{!item.deleted && <div className="flex gap-1">{!reply && <button type="button" onClick={() => { setReplyTo(item.id); setComment(''); }} className="rounded-lg px-2 py-1 text-xs text-foreground/45 hover:bg-foreground/5 hover:text-foreground">{t('common.reply')}</button>}{user?.id === item.authorId && <button type="button" onClick={() => { setEditingCommentId(item.id); setEditingContent(item.content); }} className="rounded-lg px-2 py-1 text-xs text-foreground/45 hover:bg-foreground/5 hover:text-foreground">{t('common.edit')}</button>}{(user?.id === item.authorId || user?.id === project.ownerId) && <button type="button" onClick={() => void handleDeleteComment(item.id)} className="rounded-lg px-2 py-1 text-xs text-red-200/60 hover:bg-red-400/10 hover:text-red-200">{t('common.delete')}</button>}</div>}</div>{editingCommentId === item.id ? <div className="mt-3 flex gap-2"><input value={editingContent} onChange={(event) => setEditingContent(event.target.value)} className="h-10 min-w-0 flex-1 rounded-xl border border-foreground/10 bg-surface px-3 text-sm" /><button type="button" onClick={() => void handleUpdateComment(item.id)} className="rounded-xl bg-foreground px-3 text-xs font-semibold text-inverse-canvas">{t('common.save')}</button></div> : <p className={`mt-3 text-sm leading-6 ${item.deleted ? 'text-foreground/30' : 'text-foreground/75'}`}>{item.content}</p>}</div></article>;

  return <ProjectShell project={project} active="table">
    {error && <p className="mb-5 rounded-xl border border-red-300/25 bg-red-400/10 px-4 py-3 text-sm text-red-200">{error}</p>}
    <div className="grid gap-6 xl:grid-cols-[minmax(0,0.9fr)_minmax(420px,1.1fr)]">
      <section className="rounded-2xl border border-foreground/10 bg-surface/70 p-6 shadow-xl shadow-black/10 lg:p-8">
        <div className="flex items-start justify-between gap-4"><div><p className="text-xs font-semibold tracking-wide text-sky-300">TASK DETAIL</p><h1 className="mt-2 text-3xl font-semibold">{task.title}</h1></div><div className="flex gap-2"><button type="button" onClick={() => setIsEditing((open) => !open)} className="rounded-xl border border-foreground/15 px-3 py-2 text-sm text-foreground/65 hover:bg-foreground/5 hover:text-foreground">{t('common.edit')}</button>{canDeleteTask && <button type="button" onClick={() => void handleDeleteTask()} className="rounded-xl px-3 py-2 text-sm text-red-200/70 hover:bg-red-400/10 hover:text-red-200">{t('common.delete')}</button>}</div></div>
        {isEditing ? <form onSubmit={handleUpdate} className="mt-6 space-y-4"><label><span className="mb-1 block text-xs text-foreground/45">{t('common.title')}</span><input value={title} onChange={(event) => setTitle(event.target.value)} maxLength={300} required className="h-11 w-full rounded-xl border border-foreground/10 bg-raised px-3 text-sm" /></label><label><span className="mb-1 block text-xs text-foreground/45">{t('common.description')}</span><textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={5} className="w-full resize-none rounded-xl border border-foreground/10 bg-raised px-3 py-3 text-sm" /></label><div className="grid gap-3 sm:grid-cols-2"><label><span className="mb-1 block text-xs text-foreground/45">{t('common.assignee')}</span><select value={assigneeId} onChange={(event) => setAssigneeId(event.target.value)} className="h-11 w-full rounded-xl border border-foreground/10 bg-raised px-3 text-sm"><option value="">{t('common.unassigned')}</option>{members.map((member) => <option key={member.userId} value={member.userId}>{member.name}</option>)}</select></label><label><span className="mb-1 block text-xs text-foreground/45">{t('common.status')}</span><select value={statusId} onChange={(event) => setStatusId(event.target.value)} className="h-11 w-full rounded-xl border border-foreground/10 bg-raised px-3 text-sm">{statuses.map((item) => <option key={item.id} value={item.id}>{statusLabel(item.name)}</option>)}</select></label><label><span className="mb-1 block text-xs text-foreground/45">{t('common.dueDate')}</span><DateInput value={dueDate} onChange={setDueDate} className="h-11 w-full rounded-xl border border-foreground/10 bg-raised px-3 text-sm" /></label></div><div className="flex justify-end gap-2"><button type="button" onClick={() => setIsEditing(false)} className="rounded-xl px-4 py-2 text-sm text-foreground/55">{t('common.cancel')}</button><button type="submit" disabled={isSubmitting} className="rounded-xl bg-sky-400 px-5 py-2 text-sm font-semibold text-inverse disabled:opacity-50">{t('common.save')}</button></div></form> : <><dl className="mt-7 space-y-3"><div className="grid grid-cols-[90px_1fr] items-center gap-3"><dt className="text-sm text-foreground/40">{t('common.status')}</dt><dd><span className="inline-flex rounded-lg px-2.5 py-1 text-xs font-semibold" style={{ backgroundColor: `${status?.colorCode ?? '#7dd3fc'}22`, color: status?.colorCode ?? '#7dd3fc' }}>{statusLabel(status?.name) ?? t('common.noStatus')}</span></dd></div><div className="grid grid-cols-[90px_1fr] items-center gap-3"><dt className="text-sm text-foreground/40">{t('common.assignee')}</dt><dd className="text-sm">{assignee?.name ?? t('common.unassigned')}</dd></div><div className="grid grid-cols-[90px_1fr] items-center gap-3"><dt className="text-sm text-foreground/40">{t('common.dueDate')}</dt><dd className="text-sm">{task.dueDate ? new Date(`${task.dueDate}T00:00:00`).toLocaleDateString(dateLocale()) : t('taskDetail.notSet')}</dd></div></dl><div className="mt-7 border-t border-foreground/10 pt-6"><h2 className="text-sm font-semibold text-foreground/55">{t('common.description')}</h2><p className="mt-3 whitespace-pre-wrap text-sm leading-7 text-foreground/70">{task.description || t('taskDetail.noDescription')}</p></div></>}
      </section>
      <section className="rounded-2xl border border-foreground/10 bg-surface/70 p-6 shadow-xl shadow-black/10 lg:p-8"><div><p className="text-xs font-semibold tracking-wide text-sky-300">UPDATES</p><h2 className="mt-1 text-xl font-semibold">{t('taskDetail.commentsTitle', { count: task.comments.length })}</h2></div><form onSubmit={handleCreateComment} className="mt-5 rounded-xl border border-foreground/10 bg-raised p-3">{replyTo && <div className="mb-2 flex items-center justify-between rounded-lg bg-sky-400/10 px-3 py-2 text-xs text-sky-200"><span>{t('taskDetail.replyingTo')}</span><button type="button" onClick={() => setReplyTo(null)}>{t('common.cancel')}</button></div>}<textarea value={comment} onChange={(event) => setComment(event.target.value)} rows={3} placeholder={replyTo ? t('task.replyPlaceholder') : t('taskDetail.updatePlaceholder')} className="w-full resize-none bg-transparent px-1 py-1 text-sm outline-none placeholder:text-foreground/30" /><div className="mt-2 flex justify-end"><button type="submit" disabled={!comment.trim() || isSubmitting} className="rounded-xl bg-sky-400 px-4 py-2 text-xs font-semibold text-inverse disabled:opacity-40">{t('common.submit')}</button></div></form><div className="mt-5 space-y-4">{topComments.map((item) => <div key={item.id} className="space-y-3"><CommentCard item={item} />{(repliesByParent.get(item.id) ?? []).map((reply) => <CommentCard key={reply.id} item={reply} reply />)}</div>)}{topComments.length === 0 && <p className="py-12 text-center text-sm text-foreground/35">{t('taskDetail.firstComment')}</p>}</div></section>
    </div>
  </ProjectShell>;
}
