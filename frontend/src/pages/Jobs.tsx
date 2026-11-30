import type { FC } from 'react';
import { Briefcase } from 'lucide-react';

export const Jobs: FC = () => {
  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 text-center">
      <div className="inline-flex items-center justify-center w-12 h-12 rounded-xl bg-slate-100 text-slate-500 mb-4">
        <Briefcase className="w-6 h-6" />
      </div>
      <h1 className="text-3xl font-bold text-slate-900">Career Portal</h1>
      <p className="mt-2 text-slate-500 max-w-md mx-auto">
        Public job search and application ingestion will be available here (Milestone 2.2).
      </p>
    </div>
  );
};
