import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import axiosInstance, { cachedGet } from '@/api/axiosInstance';
import ProjectShell from '@/components/project/ProjectShell';
import type { User } from '@/types';
import type { ProjectDetail, ProjectMember, WorkspaceDetailPayload } from '@/types/project';
import { useTranslation } from 'react-i18next';
import { dateLocale } from '@/i18n';

function messageOf(error: unknown, fallback: string) {
  return axios.isAxiosError<{ message?: string }>(error) ? error.response?.data?.message ?? fallback : fallback;
}

export default function ProjectPage() {
  const { t } = useTranslation();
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
      setError(messageOf(requestError, t('project.loadFailed')));
    } finally {
      setIsLoading(false);
    }
  }, [id, t]);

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
      setIsEditing(false); setNotice(t('project.updated'));
    } catch (requestError) { setError(messageOf(requestError, t('project.updateFailed'))); }
    finally { setIsSubmitting(false); }
  };

  const handleAddMember = async (event: FormEvent) => {
    event.preventDefault();
    if (!project || !selectedUserId || isSubmitting) return;
    setIsSubmitting(true); setError(null);
    try {
      const { data } = await axiosInstance.post<ProjectMember>(`/projects/${project.id}/members`, { userId: Number(selectedUserId) });
      setMembers((current) => [...current, data]);
      setSelectedUserId(''); setIsMemberFormOpen(false); setNotice(t('project.memberAdded'));
    } catch (requestError) { setError(messageOf(requestError, t('project.memberAddFailed'))); }
    finally { setIsSubmitting(false); }
  };

  const handleRemoveMember = async (member: ProjectMember) => {
    if (!project || member.role === 'OWNER' || !window.confirm(t('project.removeConfirm', { name: member.name }))) return;
    try {
      await axiosInstance.delete(`/projects/${project.id}/members/${member.userId}`);
      setMembers((current) => current.filter((item) => item.userId !== member.userId));
      setNotice(t('project.memberRemoved'));
    } catch (requestError) { setError(messageOf(requestError, t('project.memberRemoveFailed'))); }
  };

  const handleDelete = async () => {
    if (!project || !window.confirm(t('project.deleteConfirm', { name: project.name }))) return;
    try {
      await axiosInstance.delete(`/projects/${project.id}`);
      navigate(`/workspaces/${project.workspaceId}`);
    } catch (requestError) { setError(messageOf(requestError, t('project.deleteFailed'))); }
  };

  if (isLoading) return <main className="min-h-screen bg-canvas p-10 text-center text-foreground/55">{t('project.loading')}</main>;
  if (!project) return <main className="min-h-screen bg-canvas p-10 text-center text-red-300">{error ?? t('project.notFound')}</main>;

  return (
    <ProjectShell project={project} active="overview">
      {error && <p role="alert" className="mb-5 rounded-xl border border-red-300/25 bg-red-400/10 px-4 py-3 text-sm text-red-200">{error}</p>}
      {notice && <p role="status" className="mb-5 rounded-xl border border-sky-300/25 bg-sky-400/10 px-4 py-3 text-sm text-sky-100">{notice}</p>}
      <section className="rounded-2xl border border-foreground/10 bg-surface/70 p-7 shadow-xl shadow-black/10 lg:p-9">
        <div className="flex flex-wrap items-start justify-between gap-5">
          <div><p className="text-xs font-semibold tracking-wide text-sky-300">PROJECT OVERVIEW</p><h1 className="mt-2 text-3xl font-semibold">{project.name}</h1><p className="mt-3 max-w-3xl text-sm leading-6 text-foreground/50">{project.description || t('project.noDescription')}</p></div>
          <div className="flex gap-2"><Link to={`/projects/${project.id}/tableview`} className="rounded-xl bg-sky-400 px-4 py-2.5 text-sm font-semibold text-inverse hover:bg-sky-300">{t('project.openTasks')}</Link>{isOwner && <button type="button" onClick={() => setIsEditing((open) => !open)} className="rounded-xl border border-foreground/15 px-4 py-2.5 text-sm text-foreground/70 hover:bg-foreground/5 hover:text-foreground">{t('project.editInfo')}</button>}</div>
        </div>
        <dl className="mt-8 grid gap-4 border-t border-foreground/10 pt-6 sm:grid-cols-3"><div><dt className="text-xs text-foreground/35">{t('common.owner')}</dt><dd className="mt-1 font-medium">{project.ownerName}</dd></div><div><dt className="text-xs text-foreground/35">{t('common.members')}</dt><dd className="mt-1 font-medium">{t('project.memberCount', { count: members.length })}</dd></div><div><dt className="text-xs text-foreground/35">{t('common.createdAt')}</dt><dd className="mt-1 font-medium">{new Date(project.createdAt).toLocaleDateString(dateLocale())}</dd></div></dl>
      </section>
      {isEditing && <form onSubmit={handleUpdate} className="seed-page-enter mt-6 rounded-2xl border border-sky-300/25 bg-raised p-6"><h2 className="font-semibold">{t('project.editTitle')}</h2><div className="mt-4 grid gap-4"><label><span className="mb-1.5 block text-xs text-foreground/50">{t('project.nameLabel')}</span><input value={name} onChange={(event) => setName(event.target.value)} maxLength={100} required className="h-11 w-full rounded-xl border border-foreground/10 bg-surface px-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label><label><span className="mb-1.5 block text-xs text-foreground/50">{t('common.description')}</span><textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={4} className="w-full resize-none rounded-xl border border-foreground/10 bg-surface px-3 py-3 text-sm outline-none focus:ring-2 focus:ring-sky-300/60" /></label></div><div className="mt-4 flex justify-end gap-2"><button type="button" onClick={() => setIsEditing(false)} className="rounded-xl px-4 py-2 text-sm text-foreground/60 hover:bg-foreground/5">{t('common.cancel')}</button><button type="submit" disabled={isSubmitting} className="rounded-xl bg-foreground px-5 py-2 text-sm font-semibold text-inverse-canvas disabled:opacity-50">{t('common.save')}</button></div></form>}
      <section className="mt-6 rounded-2xl border border-foreground/10 bg-surface/70 p-6 lg:p-8">
        <div className="flex flex-wrap items-center justify-between gap-4"><div><p className="text-xs font-semibold tracking-wide text-sky-300">MEMBERS</p><h2 className="mt-1 text-xl font-semibold">{t('project.projectMembers', { count: members.length })}</h2></div>{isOwner && <button type="button" onClick={() => setIsMemberFormOpen((open) => !open)} className="rounded-xl bg-foreground/5 px-4 py-2.5 text-sm font-semibold text-sky-300 hover:bg-sky-400/10">{t('project.addMember')}</button>}</div>
        {isMemberFormOpen && <form onSubmit={handleAddMember} className="mt-5 flex flex-col gap-3 rounded-xl border border-foreground/10 bg-raised p-4 sm:flex-row"><select value={selectedUserId} onChange={(event) => setSelectedUserId(event.target.value)} required className="h-10 min-w-0 flex-1 rounded-xl border border-foreground/10 bg-surface px-3 text-sm"><option value="">{t('project.selectMember')}</option>{availableMembers.map((member) => <option key={member.userId} value={member.userId}>{member.name} · {member.email}</option>)}</select><button type="submit" disabled={isSubmitting || availableMembers.length === 0} className="h-10 rounded-xl bg-sky-400 px-4 text-sm font-semibold text-inverse disabled:opacity-40">{t('project.add')}</button></form>}
        <ul className="mt-5 space-y-3">{members.map((member) => <li key={member.userId} className="flex items-center justify-between gap-4 rounded-xl border border-foreground/10 bg-foreground/[0.02] px-4 py-4"><div className="flex min-w-0 items-center gap-3"><span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-sky-400/10 font-semibold text-sky-300">{member.name.slice(0, 1)}</span><div className="min-w-0"><p className="truncate font-semibold">{member.name}</p><p className="mt-0.5 text-xs text-foreground/40">{member.role}</p></div></div>{isOwner && member.role !== 'OWNER' && <button type="button" onClick={() => void handleRemoveMember(member)} className="rounded-lg px-3 py-2 text-xs text-red-200/70 hover:bg-red-400/10 hover:text-red-200">{t('project.remove')}</button>}</li>)}</ul>
      </section>
      {isOwner && <section className="mt-6 rounded-2xl border border-red-300/20 bg-red-400/5 p-6"><h2 className="font-semibold text-red-100">{t('common.dangerZone')}</h2><p className="mt-2 text-sm text-red-100/55">{t('project.dangerDesc')}</p><button type="button" onClick={() => void handleDelete()} className="mt-4 rounded-xl border border-red-300/25 px-4 py-2 text-sm font-semibold text-red-200 hover:bg-red-400/10">{t('project.deleteProject')}</button></section>}
    </ProjectShell>
  );
}
