import type { FC, ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import type { Role } from '../../types';

interface ProtectedRouteProps {
  children: ReactNode;
  allowedRoles?: Role[];
}

export const ProtectedRoute: FC<ProtectedRouteProps> = ({ children, allowedRoles }) => {
  const { isAuthenticated, isLoading, user } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return null;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (allowedRoles) {
    const normalizedRole = user?.role?.replace(/^ROLE_/, '') as Role | undefined;
    if (!normalizedRole || !allowedRoles.includes(normalizedRole)) {
      const fallbackPath = location.pathname === '/dashboard' ? '/' : '/dashboard';
      return <Navigate to={fallbackPath} replace />;
    }
  }

  return <>{children}</>;
};
