import { Navigate, Outlet } from 'react-router-dom';
import { useAppSelector } from '@/app/hooks';

// 로그인하지 않은 사용자를 /login으로 리다이렉트
export default function ProtectedRoute() {
  const accessToken = useAppSelector((state) => state.auth.accessToken);

  if (!accessToken) {
    return <Navigate to="/login" replace />;
  }

  return <Outlet />;
}
