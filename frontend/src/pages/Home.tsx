import type { FC } from 'react';
import { Link } from 'react-router-dom';
import { Briefcase, ArrowRight, ShieldCheck } from 'lucide-react';
import { Button } from '../components/common/Button';

export const Home: FC = () => {
  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20 text-center">
      <div className="inline-flex items-center justify-center w-16 h-16 rounded-2xl bg-primary-100 text-primary-600 mb-6">
        <Briefcase className="w-8 h-8" />
      </div>
      <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight sm:text-5xl">
        Welcome to <span className="text-primary-600">HireSync</span>
      </h1>
      <p className="mt-4 text-lg text-slate-600 max-w-2xl mx-auto">
        Intelligent Applicant Tracking System and recruitment automation platform.
      </p>
      <div className="mt-8 flex justify-center gap-4">
        <Link to="/login">
          <Button size="lg" variant="outline">
            Sign In
          </Button>
        </Link>
        <Link to="/register">
          <Button size="lg" rightIcon={<ArrowRight className="w-4 h-4" />}>
            Sign Up
          </Button>
        </Link>
      </div>

      {/* Recruiter CTA */}
      <div className="mt-12 inline-flex items-center gap-3 px-5 py-3 rounded-xl bg-slate-100 border border-slate-200">
        <ShieldCheck className="w-5 h-5 text-primary-600 shrink-0" />
        <p className="text-sm text-slate-600">
          Are you a recruiter?{' '}
          <Link to="/login" className="font-semibold text-primary-600 hover:text-primary-700">
            Sign in
          </Link>
          {' '}or{' '}
          <Link to="/register" className="font-semibold text-primary-600 hover:text-primary-700">
            create an account
          </Link>
          {' '}to manage job postings.
        </p>
      </div>
    </div>
  );
};
