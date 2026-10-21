import { lazy, Suspense } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute from '@/routes/ProtectedRoute';
import AppErrorBoundary from '@/routes/AppErrorBoundary';
import ErrorPage from '@/pages/ErrorPage';
import { useTranslation } from 'react-i18next';

const LoginPage = lazy(() => import('@/pages/LoginPage'));
const SignupPage = lazy(() => import('@/pages/SignupPage'));
const DashboardPage = lazy(() => import('@/pages/DashboardPage'));
const ProjectPage = lazy(() => import('@/pages/ProjectPage'));
const TaskBoardPage = lazy(() => import('@/pages/TaskBoardPage'));
const NotFoundPage = lazy(() => import('@/pages/NotFoundPage'));
const WorkspaceDetailPage = lazy(() => import('@/pages/WorkspaceDetailPage'));
const TaskTablePage = lazy(() => import('@/pages/TaskTablePage'));
const TaskDetailPage = lazy(() => import('@/pages/TaskDetailPage'));
const ProjectDashboardPage = lazy(() => import('@/pages/ProjectDashboardPage'));
const ProfilePage = lazy(() => import('@/pages/ProfilePage'));
const InviteAcceptPage = lazy(() => import('@/pages/InviteAcceptPage'));

// 화면목록 문서 기준 라우트. 실제 경로명은 문서와 대조해 확정 필요.
export default function AppRouter() {
  const { t } = useTranslation();
  return (
    <BrowserRouter>
      <AppErrorBoundary>
      <Suspense fallback={<main className="min-h-screen bg-canvas p-10 text-center text-sm text-foreground/55">{t('common.loadingScreen')}</main>}>
      <Routes>
        <Route path="/" element={<Navigate to="/dashboard" replace />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />
        <Route path="/invitations/:token" element={<InviteAcceptPage />} />
        <Route path="/forbidden" element={<ErrorPage code={403} />} />
        <Route path="/server-error" element={<ErrorPage code={500} />} />

        <Route element={<ProtectedRoute />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/workspaces/:workspaceId" element={<WorkspaceDetailPage />} />
          <Route path="/workspace/:workspaceId/settings" element={<WorkspaceDetailPage />} />
          <Route path="/projects/:projectId" element={<ProjectPage />} />
          <Route path="/projects/:projectId/settings" element={<ProjectPage />} />
          <Route path="/projects/:projectId/tableview" element={<TaskTablePage />} />
          <Route path="/projects/:projectId/board" element={<TaskBoardPage />} />
          <Route path="/projects/:projectId/tasks/:taskId" element={<TaskDetailPage />} />
          <Route path="/projects/:projectId/tasks/:taskId/edit" element={<TaskDetailPage />} />
          <Route path="/projects/:projectId/dashboard" element={<ProjectDashboardPage />} />
          <Route path="/profile" element={<ProfilePage />} />
        </Route>

        <Route path="*" element={<NotFoundPage />} />
      </Routes>
      </Suspense>
      </AppErrorBoundary>
    </BrowserRouter>
  );
}
