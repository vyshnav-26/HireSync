import { useAuthStore } from '../store/authStore';

export const useAuth = () => {
  const {
    user,
    accessToken,
    refreshToken,
    isAuthenticated,
    isLoading,
    login,
    setTokens,
    loadSession,
    logout,
    updateUser,
  } = useAuthStore();

  const normalizedRole = user?.role?.replace(/^ROLE_/, '');
  const isRecruiter = normalizedRole === 'RECRUITER' || normalizedRole === 'ADMIN';
  const isAdmin = normalizedRole === 'ADMIN';
  const isCandidate = normalizedRole === 'CANDIDATE';

  return {
    user,
    accessToken,
    token: accessToken,
    refreshToken,
    isAuthenticated,
    isLoading,
    isRecruiter,
    isAdmin,
    isCandidate,
    login,
    setTokens,
    loadSession,
    logout,
    updateUser,
  };
};
