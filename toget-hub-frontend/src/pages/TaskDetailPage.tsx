import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import ProjectShell from '@/components/project/ProjectShell';
import type { User } from '@/types';
import type { ProjectDetail, ProjectMember, ProjectStatus, TaskComment, TaskDetail } from '@/types/project';

function errorText(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error) ? error.response?.data?.message ?? fallback : fallback;
}

export default function TaskDetailPage() {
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
    } catch (requestError) { setError(errorText(requestError, '태스크 상세 정보를 불러오지 못했습니다.')); }
    finally { setIsLoading(false); }
  }, [pid, tid]);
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
    } catch (requestError) { setError(errorText(requestError, '태스크를 수정하지 못했습니다.')); }
    finally { setIsSubmitting(false); }
  };
  const handleDeleteTask = async () => {
    if (!task || !window.confirm(`“${task.title}” 태스크를 삭제할까요?`)) return;
    try { await axiosInstance.delete(`/projects/${pid}/tasks/${tid}`); navigate(`/projects/${pid}/tableview`); }
    catch (requestError) { setError(errorText(requestError, '태스크를 삭제하지 못했습니다.')); }
  };
  const handleCreateComment = async (event: FormEvent) => {
    event.preventDefault(); if (!comment.trim() || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try { await axiosInstance.post(`/projects/${pid}/tasks/${tid}/comments`, { content: comment.trim(), parentId: replyTo }); setComment(''); setReplyTo(null); await load(); }
    catch (requestError) { setError(errorText(requestError, '댓글을 등록하지 못했습니다.')); }
    finally { setIsSubmitting(false); }
  };
  const handleUpdateComment = async (commentId: number) => {
    if (!editingContent.trim()) return;
    try { await axiosInstance.put(`/projects/${pid}/tasks/${tid}/comments/${commentId}`, { content: editingContent.trim() }); setEditingCommentId(null); setEditingContent(''); await load(); }
    catch (requestError) { setError(errorText(requestError, '댓글을 수정하지 못했습니다.')); }
  };
  const handleDeleteComment = async (commentId: number) => {
    if (!window.confirm('댓글을 삭제할까요?')) return;
    try { await axiosInstance.delete(`/projects/${pid}/tasks/${tid}/comments/${commentId}`); await load(); }
    catch (requestError) { setError(errorText(requestError, '댓글을 삭제하지 못했습니다.')); }
  };

  if (isLoading) return <main className="min-h-screen bg-[#181b34] p-10 text-center text-white/55">태스크를 불러오는 중...</main>;
  if (!project || !task) return <main className="min-h-screen bg-[#181b34] p-10 text-center text-red-300">{error ?? '태스크를 찾을 수 없습니다.'}</main>;

  const CommentCard = ({ item, reply = false }: { item: TaskComment; reply?: boolean }) => <article className={`${reply ? 'ml-8 border-l-2 border-white/10 pl-4' : ''}`}><div className="rounded-xl border border-white/10 bg-white/[0.025] p-4"><div className="flex items-start justify-between gap-3"><div className="flex min-w-0 items-center gap-3"><span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-sky-400/10 text-sm font-semibold text-sky-300">{item.author.slice(0, 1)}</span><div><p className="text-sm font-semibold">{item.author}</p><p className="text-[11px] text-white/30">{new Date(item.createdAt).toLocaleString('ko-KR')}{!item.deleted && new Date(item.updatedAt).getTime() > new Date(item.createdAt).getTime() && <span className="ml-1 text-[10px] text-white/25">(수정됨)</span>}</p></div></div>{!item.deleted && <div className="flex gap-1">{!reply && <button type="button" onClick={() => { setReplyTo(item.id); setComment(''); }} className="rounded-lg px-2 py-1 text-xs text-white/45 hover:bg-white/5 hover:text-white">답글</button>}{user?.id === item.authorId && <button type="button" onClick={() => { setEditingCommentId(item.id); setEditingContent(item.content); }} className="rounded-lg px-2 py-1 text-xs text-white/45 hover:bg-white/5 hover:text-white">수정</button>}{(user?.id === item.authorId || user?.id === project.ownerId) && <button type="button" onClick={() => void handleDeleteComment(item.id)} className="rounded-lg px-2 py-1 text-xs text-red-200/60 hover:bg-red-400/10 hover:text-red-200">삭제</button>}</div>}</div>{editingCommentId === item.id ? <div className="mt-3 flex gap-2"><input value={editingContent} onChange={(event) => setEditingContent(event.target.value)} className="h-10 min-w-0 flex-1 rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm" /><button type="button" onClick={() => void handleUpdateComment(item.id)} className="rounded-xl bg-white px-3 text-xs font-semibold text-[#181b34]">저장</button></div> : <p className={`mt-3 text-sm leading-6 ${item.deleted ? 'text-white/30' : 'text-white/75'}`}>{item.content}</p>}</div></article>;

  return <ProjectShell project={project} active="table">
    {error && <p className="mb-5 rounded-xl border border-red-300/25 bg-red-400/10 px-4 py-3 text-sm text-red-200">{error}</p>}
    <div className="grid gap-6 xl:grid-cols-[minmax(0,0.9fr)_minmax(420px,1.1fr)]">
      <section className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6 shadow-xl shadow-black/10 lg:p-8">
        <div className="flex items-start justify-between gap-4"><div><p className="text-xs font-semibold tracking-wide text-sky-300">TASK DETAIL</p><h1 className="mt-2 text-3xl font-semibold">{task.title}</h1></div><div className="flex gap-2"><button type="button" onClick={() => setIsEditing((open) => !open)} className="rounded-xl border border-white/15 px-3 py-2 text-sm text-white/65 hover:bg-white/5 hover:text-white">수정</button>{canDeleteTask && <button type="button" onClick={() => void handleDeleteTask()} className="rounded-xl px-3 py-2 text-sm text-red-200/70 hover:bg-red-400/10 hover:text-red-200">삭제</button>}</div></div>
        {isEditing ? <form onSubmit={handleUpdate} className="mt-6 space-y-4"><label><span className="mb-1 block text-xs text-white/45">제목</span><input value={title} onChange={(event) => setTitle(event.target.value)} maxLength={300} required className="h-11 w-full rounded-xl border border-white/10 bg-[#1b1e3a] px-3 text-sm" /></label><label><span className="mb-1 block text-xs text-white/45">설명</span><textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={5} className="w-full resize-none rounded-xl border border-white/10 bg-[#1b1e3a] px-3 py-3 text-sm" /></label><div className="grid gap-3 sm:grid-cols-2"><label><span className="mb-1 block text-xs text-white/45">담당자</span><select value={assigneeId} onChange={(event) => setAssigneeId(event.target.value)} className="h-11 w-full rounded-xl border border-white/10 bg-[#1b1e3a] px-3 text-sm"><option value="">미배정</option>{members.map((member) => <option key={member.userId} value={member.userId}>{member.name}</option>)}</select></label><label><span className="mb-1 block text-xs text-white/45">상태</span><select value={statusId} onChange={(event) => setStatusId(event.target.value)} className="h-11 w-full rounded-xl border border-white/10 bg-[#1b1e3a] px-3 text-sm">{statuses.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label><label><span className="mb-1 block text-xs text-white/45">마감일</span><input type="date" value={dueDate} onChange={(event) => setDueDate(event.target.value)} className="h-11 w-full rounded-xl border border-white/10 bg-[#1b1e3a] px-3 text-sm" /></label></div><div className="flex justify-end gap-2"><button type="button" onClick={() => setIsEditing(false)} className="rounded-xl px-4 py-2 text-sm text-white/55">취소</button><button type="submit" disabled={isSubmitting} className="rounded-xl bg-sky-400 px-5 py-2 text-sm font-semibold text-[#10132b] disabled:opacity-50">저장</button></div></form> : <><dl className="mt-7 space-y-3"><div className="grid grid-cols-[90px_1fr] items-center gap-3"><dt className="text-sm text-white/40">상태</dt><dd><span className="inline-flex rounded-lg px-2.5 py-1 text-xs font-semibold" style={{ backgroundColor: `${status?.colorCode ?? '#7dd3fc'}22`, color: status?.colorCode ?? '#7dd3fc' }}>{status?.name ?? '상태 없음'}</span></dd></div><div className="grid grid-cols-[90px_1fr] items-center gap-3"><dt className="text-sm text-white/40">담당자</dt><dd className="text-sm">{assignee?.name ?? '미배정'}</dd></div><div className="grid grid-cols-[90px_1fr] items-center gap-3"><dt className="text-sm text-white/40">마감일</dt><dd className="text-sm">{task.dueDate ? new Date(`${task.dueDate}T00:00:00`).toLocaleDateString('ko-KR') : '설정 안 함'}</dd></div></dl><div className="mt-7 border-t border-white/10 pt-6"><h2 className="text-sm font-semibold text-white/55">설명</h2><p className="mt-3 whitespace-pre-wrap text-sm leading-7 text-white/70">{task.description || '등록된 설명이 없습니다.'}</p></div></>}
      </section>
      <section className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-6 shadow-xl shadow-black/10 lg:p-8"><div><p className="text-xs font-semibold tracking-wide text-sky-300">UPDATES</p><h2 className="mt-1 text-xl font-semibold">댓글 {task.comments.length}</h2></div><form onSubmit={handleCreateComment} className="mt-5 rounded-xl border border-white/10 bg-[#1b1e3a] p-3">{replyTo && <div className="mb-2 flex items-center justify-between rounded-lg bg-sky-400/10 px-3 py-2 text-xs text-sky-200"><span>댓글에 답글 작성 중</span><button type="button" onClick={() => setReplyTo(null)}>취소</button></div>}<textarea value={comment} onChange={(event) => setComment(event.target.value)} rows={3} placeholder={replyTo ? '답글을 작성하세요' : '업데이트 내용을 작성하세요'} className="w-full resize-none bg-transparent px-1 py-1 text-sm outline-none placeholder:text-white/30" /><div className="mt-2 flex justify-end"><button type="submit" disabled={!comment.trim() || isSubmitting} className="rounded-xl bg-sky-400 px-4 py-2 text-xs font-semibold text-[#10132b] disabled:opacity-40">등록</button></div></form><div className="mt-5 space-y-4">{topComments.map((item) => <div key={item.id} className="space-y-3"><CommentCard item={item} />{(repliesByParent.get(item.id) ?? []).map((reply) => <CommentCard key={reply.id} item={reply} reply />)}</div>)}{topComments.length === 0 && <p className="py-12 text-center text-sm text-white/35">첫 댓글을 남겨 진행 상황을 공유해보세요.</p>}</div></section>
    </div>
  </ProjectShell>;
}
