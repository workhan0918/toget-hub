import { FormEvent, useEffect, useState } from 'react';
import axios from 'axios';
import axiosInstance from '@/api/axiosInstance';
import type { ProjectMember, ProjectStatus, ProjectTask } from '@/types/project';

interface TaskCreatePanelProps {
  projectId: number;
  statuses: ProjectStatus[];
  members: ProjectMember[];
  onCreated: (task: ProjectTask) => void;
  onClose: () => void;
}

export default function TaskCreatePanel({ projectId, statuses, members, onCreated, onClose }: TaskCreatePanelProps) {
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
      setError(axios.isAxiosError<{ message?: string }>(requestError) ? requestError.response?.data?.message ?? '태스크를 만들지 못했습니다.' : '태스크를 만들지 못했습니다.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="seed-page-enter rounded-2xl border border-sky-300/25 bg-[#1b1e3a] p-5 shadow-xl shadow-black/15">
      <div className="flex items-center justify-between gap-4">
        <div><p className="text-xs font-semibold tracking-wide text-sky-300">NEW TASK</p><h2 className="mt-1 font-semibold">새 태스크 만들기</h2></div>
        <button type="button" onClick={onClose} className="rounded-lg px-2.5 py-1.5 text-sm text-white/50 hover:bg-white/5 hover:text-white">닫기</button>
      </div>
      <div className="mt-5 grid gap-4 lg:grid-cols-2">
        <label className="lg:col-span-2"><span className="mb-1.5 block text-xs text-white/50">제목</span><input value={title} onChange={(event) => setTitle(event.target.value)} maxLength={300} required className="h-11 w-full rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" placeholder="할 일을 입력하세요" /></label>
        <label><span className="mb-1.5 block text-xs text-white/50">담당자</span><select value={assigneeId} onChange={(event) => setAssigneeId(event.target.value)} className="h-11 w-full rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60"><option value="">미배정</option>{members.map((member) => <option key={member.userId} value={member.userId}>{member.name}</option>)}</select></label>
        <label><span className="mb-1.5 block text-xs text-white/50">상태</span><select value={statusId} onChange={(event) => setStatusId(event.target.value)} className="h-11 w-full rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60">{statuses.map((status) => <option key={status.id} value={status.id}>{status.name}</option>)}</select></label>
        <label><span className="mb-1.5 block text-xs text-white/50">마감일</span><input type="date" value={dueDate} onChange={(event) => setDueDate(event.target.value)} className="h-11 w-full rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label>
        <label className="lg:col-span-2"><span className="mb-1.5 block text-xs text-white/50">설명</span><textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={4} className="w-full resize-none rounded-xl border border-white/10 bg-[#15172d] px-3 py-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" placeholder="태스크의 배경과 완료 조건을 적어주세요" /></label>
      </div>
      {error && <p className="mt-3 text-sm text-red-300">{error}</p>}
      <div className="mt-5 flex justify-end gap-2"><button type="button" onClick={onClose} className="h-10 rounded-xl px-4 text-sm text-white/60 hover:bg-white/5">취소</button><button type="submit" disabled={isSubmitting} className="h-10 rounded-xl bg-sky-400 px-5 text-sm font-semibold text-[#10132b] hover:bg-sky-300 disabled:opacity-50">{isSubmitting ? '생성 중...' : '태스크 생성'}</button></div>
    </form>
  );
}
