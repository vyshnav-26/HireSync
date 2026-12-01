import type { FC } from 'react';
import { LayoutDashboard } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

export const Dashboard: FC = () => {
  const { user, isAdmin, isRecruiter } = useAuth();
  const dashboardTitle = isAdmin
    ? 'Admin Dashboard'
    : isRecruiter
      ? 'Recruiter Dashboard'
      : 'Candidate Dashboard';

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 text-center">
      <div className="inline-flex items-center justify-center w-12 h-12 rounded-xl bg-primary-100 text-primary-600 mb-4">
        <LayoutDashboard className="w-6 h-6" />
      </div>
      <h1 className="text-3xl font-bold text-slate-900">{dashboardTitle}</h1>
      <p className="mt-2 text-slate-500 max-w-md mx-auto">
        Welcome {user?.name || user?.email || 'User'}. The pipeline and candidate management dashboard will be integrated here (Milestone 2.2).
      </p>
    </div>
  );
};
