import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import ProjectShell from '@/components/project/ProjectShell';
import type { User } from '@/types';
import type { ProjectDetail, ProjectMember, WorkspaceDetailPayload } from '@/types/project';

function messageOf(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error) ? error.response?.data?.message ?? fallback : fallback;
}

export default function ProjectPage() {
  const { projectId } = useParams();
  const navigate = useNavigate();
  const id = Number(projectId);
  const [project, setProject] = useState<ProjectDetail | null>(null);
  const [members, setMembers] = useState<ProjectMember[]>([]);
  const [workspace, setWorkspace] = useState<WorkspaceDetailPayload | null>(null);
  const [user, setUser] = useState<User | null>(null);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [selectedUserId, setSelectedUserId] = useState('');
  const [isEditing, setIsEditing] = useState(false);
  const [isMemberFormOpen, setIsMemberFormOpen] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const loadProject = useCallback(async () => {
    if (!Number.isFinite(id)) return;
    setIsLoading(true);
    setError(null);
    setWorkspace(null);
    try {
      const [projectResponse, memberResponse, userResponse] = await Promise.all([
        cachedGet<ProjectDetail>(`/projects/${id}`),
        cachedGet<ProjectMember[]>(`/projects/${id}/members`),
        cachedGet<User>('/users/me'),
      ]);
      const nextProject = projectResponse.data;
      setProject(nextProject);
      setMembers(memberResponse.data);
      setUser(userResponse.data);
      setName(nextProject.name);
      setDescription(nextProject.description ?? '');
      setIsLoading(false);
      const workspaceResponse = await cachedGet<WorkspaceDetailPayload>(`/workspaces/${nextProject.workspaceId}`);
      setWorkspace(workspaceResponse.data);
    } catch (requestError) {
      setError(messageOf(requestError, '프로젝트 정보를 불러오지 못했습니다.'));
    } finally {
      setIsLoading(false);
    }
  }, [id]);

  useEffect(() => { void loadProject(); }, [loadProject]);

  const isOwner = project?.ownerId === user?.id;
  const availableMembers = useMemo(() => {
    const projectMemberIds = new Set(members.map((member) => member.userId));
    return (workspace?.members ?? []).filter((member) => !projectMemberIds.has(member.userId));
  }, [members, workspace]);

  const handleUpdate = async (event: FormEvent) => {
    event.preventDefault();
    if (!project || !name.trim() || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try {
      const { data } = await axiosInstance.put<ProjectDetail>(`/projects/${project.id}`, { name: name.trim(), description: description.trim() });
      setProject((current) => current ? { ...current, ...data } : data);
      setIsEditing(false); setNotice('프로젝트 정보를 수정했습니다.');
    } catch (requestError) { setError(messageOf(requestError, '프로젝트를 수정하지 못했습니다.')); }
    finally { setIsSubmitting(false); }
  };

  const handleAddMember = async (event: FormEvent) => {
    event.preventDefault();
    if (!project || !selectedUserId || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try {
      const { data } = await axiosInstance.post<ProjectMember>(`/projects/${project.id}/members`, { userId: Number(selectedUserId) });
      setMembers((current) => [...current, data]);
      setSelectedUserId(''); setIsMemberFormOpen(false); setNotice('프로젝트 멤버를 추가했습니다.');
    } catch (requestError) { setError(messageOf(requestError, '멤버를 추가하지 못했습니다.')); }
    finally { setIsSubmitting(false); }
  };

  const handleRemoveMember = async (member: ProjectMember) => {
    if (!project || member.role === 'OWNER' || !window.confirm(`${member.name}님을 프로젝트에서 제외할까요?`)) return;
    try {
      await axiosInstance.delete(`/projects/${project.id}/members/${member.userId}`);
      setMembers((current) => current.filter((item) => item.userId !== member.userId));
      setNotice('프로젝트 멤버를 제외했습니다.');
    } catch (requestError) { setError(messageOf(requestError, '멤버를 제외하지 못했습니다.')); }
  };

  const handleDelete = async () => {
    if (!project || !window.confirm(`“${project.name}” 프로젝트를 삭제할까요?`)) return;
    try {
      await axiosInstance.delete(`/projects/${project.id}`);
      navigate(`/workspaces/${project.workspaceId}`);
    } catch (requestError) { setError(messageOf(requestError, '프로젝트를 삭제하지 못했습니다.')); }
  };

  if (isLoading) return <main className="min-h-screen bg-[#181b34] p-10 text-center text-white/55">프로젝트를 불러오는 중...</main>;
  if (!project) return <main className="min-h-screen bg-[#181b34] p-10 text-center text-red-300">{error ?? '프로젝트를 찾을 수 없습니다.'}</main>;

  return (
    <ProjectShell project={project} active="overview">
      {error && <p role="alert" className="mb-5 rounded-xl border border-red-300/25 bg-red-400/10 px-4 py-3 text-sm text-red-200">{error}</p>}
      {notice && <p role="status" className="mb-5 rounded-xl border border-sky-300/25 bg-sky-400/10 px-4 py-3 text-sm text-sky-100">{notice}</p>}
      <section className="rounded-2xl border border-white/10 bg-[#15172d]/70 p-7 shadow-xl shadow-black/10 lg:p-9">
        <div className="flex flex-wrap items-start justify-between gap-5">
          <div><p className="text-xs font-semibold tracking-wide text-sky-300">PROJECT OVERVIEW</p><h1 className="mt-2 text-3xl font-semibold">{project.name}</h1><p className="mt-3 max-w-3xl text-sm leading-6 text-white/50">{project.description || '설명이 없는 프로젝트입니다.'}</p></div>
          <div className="flex gap-2"><Link to={`/projects/${project.id}/tableview`} className="rounded-xl bg-sky-400 px-4 py-2.5 text-sm font-semibold text-[#10132b] hover:bg-sky-300">작업 열기</Link>{isOwner && <button type="button" onClick={() => setIsEditing((open) => !open)} className="rounded-xl border border-white/15 px-4 py-2.5 text-sm text-white/70 hover:bg-white/5 hover:text-white">정보 수정</button>}</div>
        </div>
        <dl className="mt-8 grid gap-4 border-t border-white/10 pt-6 sm:grid-cols-3"><div><dt className="text-xs text-white/35">소유자</dt><dd className="mt-1 font-medium">{project.ownerName}</dd></div><div><dt className="text-xs text-white/35">멤버</dt><dd className="mt-1 font-medium">{members.length}명</dd></div><div><dt className="text-xs text-white/35">생성일</dt><dd className="mt-1 font-medium">{new Date(project.createdAt).toLocaleDateString('ko-KR')}</dd></div></dl>
      </section>
      {isEditing && <form onSubmit={handleUpdate} className="seed-page-enter mt-6 rounded-2xl border border-sky-300/25 bg-[#1b1e3a] p-6"><h2 className="font-semibold">프로젝트 정보 수정</h2><div className="mt-4 grid gap-4"><label><span className="mb-1.5 block text-xs text-white/50">프로젝트 이름</span><input value={name} onChange={(event) => setName(event.target.value)} maxLength={100} required className="h-11 w-full rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label><label><span className="mb-1.5 block text-xs text-white/50">설명</span><textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={4} className="w-full resize-none rounded-xl border border-white/10 bg-[#15172d] px-3 py-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label></div><div className="mt-4 flex justify-end gap-2"><button type="button" onClick={() => setIsEditing(false)} className="rounded-xl px-4 py-2 text-sm text-white/60 hover:bg-white/5">취소</button><button type="submit" disabled={isSubmitting} className="rounded-xl bg-white px-5 py-2 text-sm font-semibold text-[#181b34] disabled:opacity-50">저장</button></div></form>}
      <section className="mt-6 rounded-2xl border border-white/10 bg-[#15172d]/70 p-6 lg:p-8">
        <div className="flex flex-wrap items-center justify-between gap-4"><div><p className="text-xs font-semibold tracking-wide text-sky-300">MEMBERS</p><h2 className="mt-1 text-xl font-semibold">프로젝트 멤버 {members.length}</h2></div>{isOwner && <button type="button" onClick={() => setIsMemberFormOpen((open) => !open)} className="rounded-xl bg-white/5 px-4 py-2.5 text-sm font-semibold text-sky-300 hover:bg-sky-400/10">+ 멤버 추가</button>}</div>
        {isMemberFormOpen && <form onSubmit={handleAddMember} className="mt-5 flex flex-col gap-3 rounded-xl border border-white/10 bg-[#1b1e3a] p-4 sm:flex-row"><select value={selectedUserId} onChange={(event) => setSelectedUserId(event.target.value)} required className="h-10 min-w-0 flex-1 rounded-xl border border-white/10 bg-[#15172d] px-3 text-sm"><option value="">워크스페이스 멤버 선택</option>{availableMembers.map((member) => <option key={member.userId} value={member.userId}>{member.name} · {member.email}</option>)}</select><button type="submit" disabled={isSubmitting || availableMembers.length === 0} className="h-10 rounded-xl bg-sky-400 px-4 text-sm font-semibold text-[#10132b] disabled:opacity-40">추가하기</button></form>}
        <ul className="mt-5 space-y-3">{members.map((member) => <li key={member.userId} className="flex items-center justify-between gap-4 rounded-xl border border-white/10 bg-white/[0.02] px-4 py-4"><div className="flex min-w-0 items-center gap-3"><span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-sky-400/10 font-semibold text-sky-300">{member.name.slice(0, 1)}</span><div className="min-w-0"><p className="truncate font-semibold">{member.name}</p><p className="mt-0.5 text-xs text-white/40">{member.role}</p></div></div>{isOwner && member.role !== 'OWNER' && <button type="button" onClick={() => void handleRemoveMember(member)} className="rounded-lg px-3 py-2 text-xs text-red-200/70 hover:bg-red-400/10 hover:text-red-200">제외</button>}</li>)}</ul>
      </section>
      {isOwner && <section className="mt-6 rounded-2xl border border-red-300/20 bg-red-400/5 p-6"><h2 className="font-semibold text-red-100">위험 영역</h2><p className="mt-2 text-sm text-red-100/55">프로젝트 삭제 시 태스크와 댓글 데이터에 영향을 줄 수 있습니다.</p><button type="button" onClick={() => void handleDelete()} className="mt-4 rounded-xl border border-red-300/25 px-4 py-2 text-sm font-semibold text-red-200 hover:bg-red-400/10">프로젝트 삭제</button></section>}
    </ProjectShell>
  );
}
