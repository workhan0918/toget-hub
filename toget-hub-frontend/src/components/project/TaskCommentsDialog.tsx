import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import type { User } from '@/types';
import type { ProjectTask, TaskComment } from '@/types/project';
import { useTranslation } from 'react-i18next';
import { dateLocale } from '@/i18n';

interface TaskCommentsDialogProps {
  projectId: number;
  task: ProjectTask;
  onClose: () => void;
  onCountChange?: (taskId: number, count: number) => void;
}

function messageFor(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error)
    ? error.response?.data?.message ?? fallback
    : fallback;
}

export default function TaskCommentsDialog({ projectId, task, onClose, onCountChange }: TaskCommentsDialogProps) {
  const { t } = useTranslation();
  const [comments, setComments] = useState<TaskComment[]>([]);
  const [content, setContent] = useState('');
  const [replyTo, setReplyTo] = useState<number | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [deletingCommentId, setDeletingCommentId] = useState<number | null>(null);
  const [editingCommentId, setEditingCommentId] = useState<number | null>(null);
  const [editingContent, setEditingContent] = useState('');
  const [updatingCommentId, setUpdatingCommentId] = useState<number | null>(null);
  const [currentUserId, setCurrentUserId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadComments = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const { data } = await axiosInstance.get<TaskComment[]>(`/projects/${projectId}/tasks/${task.id}/comments`);
      setComments(data);
      onCountChange?.(task.id, data.length);
    } catch (requestError) {
      setError(messageFor(requestError, t('taskComments.loadFailed')));
    } finally {
      setIsLoading(false);
    }
  }, [onCountChange, projectId, task.id, t]);

  useEffect(() => { void loadComments(); }, [loadComments]);
  useEffect(() => {
    void cachedGet<User>('/users/me')
      .then(({ data }) => setCurrentUserId(data.id))
      .catch((requestError) => setError(messageFor(requestError, t('taskComments.loadFailed'))));
  }, [t]);
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => { if (event.key === 'Escape') onClose(); };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [onClose]);

  const topComments = useMemo(() => comments.filter((item) => item.parentId === null), [comments]);
  const repliesByParent = useMemo(() => {
    const result = new Map<number, TaskComment[]>();
    comments.filter((item) => item.parentId !== null).forEach((item) => {
      const parentId = item.parentId as number;
      result.set(parentId, [...(result.get(parentId) ?? []), item]);
    });
    return result;
  }, [comments]);

  const submitComment = async (event: FormEvent) => {
    event.preventDefault();
    if (!content.trim() || isSubmitting) return;
    setIsSubmitting(true);
    setError(null);
    try {
      await axiosInstance.post(`/projects/${projectId}/tasks/${task.id}/comments`, {
        content: content.trim(), parentId: replyTo,
      });
      setContent('');
      setReplyTo(null);
      await loadComments();
    } catch (requestError) {
      setError(axios.isAxiosError<{ message?: string }>(requestError)
        ? requestError.response?.data?.message ?? t('task.commentCreateFailed')
        : t('task.commentCreateFailed'));
    } finally {
      setIsSubmitting(false);
    }
  };

  const deleteComment = async (commentId: number) => {
    if (deletingCommentId !== null || !window.confirm(t('task.commentDeleteConfirm'))) return;
    setDeletingCommentId(commentId);
    setError(null);
    try {
      await axiosInstance.delete(`/projects/${projectId}/tasks/${task.id}/comments/${commentId}`);
      if (replyTo === commentId) setReplyTo(null);
      if (editingCommentId === commentId) {
        setEditingCommentId(null);
        setEditingContent('');
      }
      await loadComments();
    } catch (requestError) {
      setError(axios.isAxiosError<{ message?: string }>(requestError)
        ? requestError.response?.data?.message ?? t('task.commentDeleteFailed')
        : t('task.commentDeleteFailed'));
    } finally {
      setDeletingCommentId(null);
    }
  };

  const startEditing = (item: TaskComment) => {
    setEditingCommentId(item.id);
    setEditingContent(item.content);
    setError(null);
  };

  const cancelEditing = () => {
    setEditingCommentId(null);
    setEditingContent('');
  };

  const updateComment = async (commentId: number) => {
    const nextContent = editingContent.trim();
    if (!nextContent || updatingCommentId !== null) return;
    setUpdatingCommentId(commentId);
    setError(null);
    try {
      await axiosInstance.put(`/projects/${projectId}/tasks/${task.id}/comments/${commentId}`, {
        content: nextContent,
      });
      cancelEditing();
      await loadComments();
    } catch (requestError) {
      setError(axios.isAxiosError<{ message?: string }>(requestError)
        ? requestError.response?.data?.message ?? t('task.commentUpdateFailed')
        : t('task.commentUpdateFailed'));
    } finally {
      setUpdatingCommentId(null);
    }
  };

  return <div className="fixed inset-0 z-[120] flex items-center justify-center bg-transparent p-4 backdrop-blur-[2px] backdrop-contrast-75" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
    <section role="dialog" aria-modal="true" aria-labelledby="task-comments-title" className="flex max-h-[min(82vh,760px)] w-full max-w-2xl flex-col overflow-hidden rounded-2xl border border-foreground/15 bg-raised shadow-2xl shadow-black/50">
      <header className="flex items-start justify-between gap-4 border-b border-foreground/10 px-5 py-4 sm:px-6">
        <div className="min-w-0"><p className="text-xs font-semibold tracking-wide text-sky-300">TASK UPDATES</p><h2 id="task-comments-title" className="mt-1 truncate text-lg font-semibold">{task.title}</h2><p className="mt-1 text-xs text-foreground/40">{t('taskComments.count', { count: comments.length })}</p></div>
        <button type="button" onClick={onClose} aria-label={t('taskComments.close')} className="rounded-lg px-2 py-1 text-xl leading-none text-foreground/45 transition hover:bg-foreground/10 hover:text-foreground">×</button>
      </header>

      {error && <div role="alert" className="mx-5 mt-4 rounded-lg border border-red-300/20 bg-red-400/10 px-3 py-2 text-sm text-red-200 sm:mx-6">{error}</div>}

      <div className="min-h-0 flex-1 space-y-3 overflow-y-auto px-5 py-4 sm:px-6">
        {isLoading ? <p className="py-10 text-center text-sm text-foreground/45">{t('taskComments.loading')}</p> : topComments.length === 0 ? <div className="py-12 text-center"><span className="mx-auto flex h-12 w-12 items-center justify-center rounded-full border border-foreground/10 bg-foreground/[0.03] text-sky-200">◎</span><p className="mt-3 text-sm font-medium text-foreground/70">{t('taskComments.empty')}</p><p className="mt-1 text-xs text-foreground/40">{t('taskComments.emptyHint')}</p></div> : topComments.map((item) => <article key={item.id} className="space-y-2">
          <CommentCard item={item} onReply={() => { setReplyTo(item.id); setContent(''); }} canEdit={currentUserId === item.authorId} onEdit={() => startEditing(item)} isEditing={editingCommentId === item.id} editingContent={editingContent} onEditingContentChange={setEditingContent} isUpdating={updatingCommentId === item.id} onCancelEdit={cancelEditing} onSave={() => void updateComment(item.id)} canDelete={currentUserId === item.authorId} isDeleting={deletingCommentId === item.id} onDelete={() => void deleteComment(item.id)} />
          {(repliesByParent.get(item.id) ?? []).map((reply) => <CommentCard key={reply.id} item={reply} reply canEdit={currentUserId === reply.authorId} onEdit={() => startEditing(reply)} isEditing={editingCommentId === reply.id} editingContent={editingContent} onEditingContentChange={setEditingContent} isUpdating={updatingCommentId === reply.id} onCancelEdit={cancelEditing} onSave={() => void updateComment(reply.id)} canDelete={currentUserId === reply.authorId} isDeleting={deletingCommentId === reply.id} onDelete={() => void deleteComment(reply.id)} />)}
        </article>)}
      </div>

      <form onSubmit={(event) => void submitComment(event)} className="border-t border-foreground/10 bg-surface/70 p-4 sm:px-6">
        {replyTo !== null && <div className="mb-2 flex items-center justify-between rounded-lg bg-sky-300/[0.08] px-3 py-2 text-xs text-sky-200"><span>{t('taskComments.replying')}</span><button type="button" onClick={() => setReplyTo(null)} className="text-foreground/50 hover:text-foreground">{t('common.cancel')}</button></div>}
        <textarea value={content} onChange={(event) => setContent(event.target.value)} rows={3} maxLength={2000} placeholder={replyTo ? t('task.replyPlaceholder') : t('taskComments.placeholder')} className="w-full resize-none rounded-xl border border-foreground/10 bg-raised px-3 py-2.5 text-sm text-foreground outline-none placeholder:text-foreground/35 focus:border-sky-300/40" />
        <div className="mt-2 flex items-center justify-between"><span className="text-[11px] text-foreground/30">{t('taskComments.hint')}</span><button type="submit" disabled={!content.trim() || isSubmitting} className="rounded-lg bg-sky-400 px-4 py-2 text-xs font-semibold text-inverse transition hover:bg-sky-300 disabled:cursor-not-allowed disabled:opacity-40">{isSubmitting ? t('common.submitting') : t('common.submit')}</button></div>
      </form>
    </section>
  </div>;
}

function CommentCard({ item, reply = false, onReply, canEdit = false, onEdit, isEditing = false, editingContent = '', onEditingContentChange, isUpdating = false, onCancelEdit, onSave, canDelete = false, isDeleting = false, onDelete }: { item: TaskComment; reply?: boolean; onReply?: () => void; canEdit?: boolean; onEdit?: () => void; isEditing?: boolean; editingContent?: string; onEditingContentChange?: (content: string) => void; isUpdating?: boolean; onCancelEdit?: () => void; onSave?: () => void; canDelete?: boolean; isDeleting?: boolean; onDelete?: () => void }) {
  const { t } = useTranslation();
  return <div className={`rounded-xl border border-foreground/10 bg-foreground/[0.025] p-3.5 ${reply ? 'ml-8 border-l-2 border-l-sky-300/30' : ''}`}>
    <div className="flex items-start justify-between gap-3"><div className="flex min-w-0 items-center gap-2.5"><span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-sky-300/10 text-xs font-semibold text-sky-200">{item.author.slice(0, 1)}</span><div className="min-w-0"><p className="truncate text-xs font-semibold text-foreground/80">{item.author}</p><p className="mt-0.5 text-[10px] text-foreground/35">{new Date(item.createdAt).toLocaleString(dateLocale())}{!item.deleted && new Date(item.updatedAt).getTime() > new Date(item.createdAt).getTime() && <span className="ml-1 text-[9px] text-foreground/30">{t('common.edited')}</span>}</p></div></div>{!item.deleted && <div className="flex items-center gap-1">{!reply && onReply && <button type="button" onClick={onReply} className="rounded-md px-2 py-1 text-[11px] text-foreground/45 transition hover:bg-foreground/5 hover:text-sky-200">{t('common.reply')}</button>}{canEdit && onEdit && <button type="button" onClick={onEdit} className="rounded-md px-2 py-1 text-[11px] text-foreground/45 transition hover:bg-foreground/5 hover:text-sky-200">{t('common.edit')}</button>}{canDelete && onDelete && <button type="button" disabled={isDeleting} onClick={onDelete} className="rounded-md px-2 py-1 text-[11px] text-red-200/60 transition hover:bg-red-400/10 hover:text-red-200 disabled:cursor-not-allowed disabled:opacity-40">{isDeleting ? t('common.deleting') : t('common.delete')}</button>}</div>}</div>
    {isEditing ? <div className="mt-3 space-y-2"><textarea value={editingContent} onChange={(event) => onEditingContentChange?.(event.target.value)} rows={3} maxLength={2000} className="w-full resize-none rounded-xl border border-foreground/10 bg-surface px-3 py-2.5 text-sm text-foreground outline-none focus:border-sky-300/40" /><div className="flex justify-end gap-2"><button type="button" disabled={isUpdating} onClick={onCancelEdit} className="rounded-md px-3 py-1.5 text-xs text-foreground/45 hover:bg-foreground/5 hover:text-foreground disabled:opacity-40">{t('common.cancel')}</button><button type="button" disabled={!editingContent.trim() || isUpdating} onClick={onSave} className="rounded-md bg-sky-400 px-3 py-1.5 text-xs font-semibold text-inverse hover:bg-sky-300 disabled:cursor-not-allowed disabled:opacity-40">{isUpdating ? t('common.saving') : t('common.save')}</button></div></div> : <p className={`mt-3 whitespace-pre-wrap break-words text-sm leading-6 ${item.deleted ? 'text-foreground/30' : 'text-foreground/75'}`}>{item.deleted ? t('taskComments.deleted') : item.content}</p>}
  </div>;
}
