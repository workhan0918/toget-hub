import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute from '@/routes/ProtectedRoute';
import LoginPage from '@/pages/LoginPage';
import SignupPage from '@/pages/SignupPage';
import DashboardPage from '@/pages/DashboardPage';
import ProjectPage from '@/pages/ProjectPage';
import TaskBoardPage from '@/pages/TaskBoardPage';
import NotFoundPage from '@/pages/NotFoundPage';
import ErrorPage from '@/pages/ErrorPage';
import AppErrorBoundary from '@/routes/AppErrorBoundary';
import WorkspaceDetailPage from '@/pages/WorkspaceDetailPage';

// 화면목록 문서 기준 라우트. 실제 경로명은 문서와 대조해 확정 필요.
export default function AppRouter() {
  return (
    <BrowserRouter>
      <AppErrorBoundary>
      <Routes>
        <Route path="/" element={<Navigate to="/dashboard" replace />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />
        <Route path="/forbidden" element={<ErrorPage code={403} />} />
        <Route path="/server-error" element={<ErrorPage code={500} />} />

        <Route element={<ProtectedRoute />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/workspaces/:workspaceId" element={<WorkspaceDetailPage />} />
          <Route path="/projects/:projectId" element={<ProjectPage />} />
          <Route path="/projects/:projectId/board" element={<TaskBoardPage />} />
        </Route>

        <Route path="*" element={<NotFoundPage />} />
      </Routes>
      </AppErrorBoundary>
    </BrowserRouter>
  );
}
