import { useAuthStore } from '../store/authStore';

export const useAuth = () => {
  const { user, token, refreshToken, isAuthenticated, isLoading, login, logout, updateUser } =
    useAuthStore();

  const normalizedRole = user?.role?.replace(/^ROLE_/, '');
  const isRecruiter = normalizedRole === 'RECRUITER' || normalizedRole === 'ADMIN';
  const isAdmin = normalizedRole === 'ADMIN';
  const isCandidate = normalizedRole === 'CANDIDATE';

  return {
    user,
    token,
    refreshToken,
    isAuthenticated,
    isLoading,
    isRecruiter,
    isAdmin,
    isCandidate,
    login,
    logout,
    updateUser,
  };
};
