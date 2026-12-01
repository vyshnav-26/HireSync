import { useState } from 'react';
import type { FC, FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import axios from 'axios';
import {
  AlertCircle,
  Briefcase,
  Eye,
  EyeOff,
  Lock,
  Mail,
  User,
  UserCheck,
  UserPlus,
} from 'lucide-react';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/common/Card';
import { Input } from '../components/common/Input';
import { Button } from '../components/common/Button';
import { authService } from '../services/authService';
import type { RegisterRole } from '../types';

interface FieldErrors {
  firstName?: string;
  lastName?: string;
  email?: string;
  password?: string;
  confirmPassword?: string;
}

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const MIN_PASSWORD_LENGTH = 8;

const ROLE_OPTIONS: ReadonlyArray<{
  value: RegisterRole;
  label: string;
  description: string;
  icon: typeof UserCheck;
}> = [
  {
    value: 'CANDIDATE',
    label: 'Candidate',
    description: 'Browse jobs and track applications',
    icon: UserCheck,
  },
  {
    value: 'RECRUITER',
    label: 'Recruiter',
    description: 'Post roles and review applicants',
    icon: Briefcase,
  },
];

const getRegisterErrorMessage = (error: unknown): string => {
  if (axios.isAxiosError(error)) {
    if (!error.response) {
      return 'Network error: Unable to connect to the server. Please check your connection and try again.';
    }
    if (error.response.status === 409) {
      return 'An account with this email already exists. Please sign in or use a different email.';
    }
    const data = error.response.data as
      | { message?: string; errors?: Record<string, string> | string[] }
      | undefined;
    if (data?.errors && !Array.isArray(data.errors)) {
      const firstFieldError = Object.values(data.errors)[0];
      if (firstFieldError) return firstFieldError;
    }
    if (Array.isArray(data?.errors) && data.errors.length > 0) {
      return data.errors[0];
    }
    return data?.message || 'Registration failed. Please check your details and try again.';
  }

  if (error instanceof Error && error.message) {
    return error.message;
  }

  return 'An unexpected error occurred. Please try again.';
};

export const Register: FC = () => {
  const navigate = useNavigate();

  const [role, setRole] = useState<RegisterRole>('CANDIDATE');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const validateForm = (): boolean => {
    const errors: FieldErrors = {};

    if (!firstName.trim()) {
      errors.firstName = 'First name is required';
    }
    if (!lastName.trim()) {
      errors.lastName = 'Last name is required';
    }

    const trimmedEmail = email.trim();
    if (!trimmedEmail) {
      errors.email = 'Email is required';
    } else if (!EMAIL_REGEX.test(trimmedEmail)) {
      errors.email = 'Please enter a valid email address';
    }

    if (!password) {
      errors.password = 'Password is required';
    } else if (password.length < MIN_PASSWORD_LENGTH) {
      errors.password = `Password must be at least ${MIN_PASSWORD_LENGTH} characters`;
    }

    if (!confirmPassword) {
      errors.confirmPassword = 'Please confirm your password';
    } else if (confirmPassword !== password) {
      errors.confirmPassword = 'Passwords do not match';
    }

    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handlePasswordChange = (nextPassword: string) => {
    setPassword(nextPassword);
    setFieldErrors((prev) => ({
      ...prev,
      password:
        prev.password && nextPassword.length >= MIN_PASSWORD_LENGTH ? undefined : prev.password,
      confirmPassword:
        confirmPassword && nextPassword !== confirmPassword
          ? 'Passwords do not match'
          : confirmPassword && nextPassword === confirmPassword
            ? undefined
            : prev.confirmPassword,
    }));
    if (submitError) setSubmitError(null);
  };

  const handleConfirmPasswordChange = (nextConfirm: string) => {
    setConfirmPassword(nextConfirm);
    setFieldErrors((prev) => ({
      ...prev,
      confirmPassword:
        nextConfirm && nextConfirm !== password ? 'Passwords do not match' : undefined,
    }));
    if (submitError) setSubmitError(null);
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSubmitError(null);

    if (!validateForm()) {
      return;
    }

    setIsSubmitting(true);
    try {
      const trimmedEmail = email.trim();
      await authService.register({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        email: trimmedEmail,
        password,
        role,
      });

      navigate('/login', {
        replace: true,
        state: {
          registrationSuccess: true,
          registeredEmail: trimmedEmail,
        },
      });
    } catch (error) {
      setSubmitError(getRegisterErrorMessage(error));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="min-h-[calc(100vh-16rem)] flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8">
      <Card className="w-full max-w-md">
        <CardHeader className="text-center">
          <div className="mx-auto w-12 h-12 rounded-xl bg-primary-100 text-primary-600 flex items-center justify-center mb-2">
            <UserPlus className="w-6 h-6" />
          </div>
          <CardTitle>Create Account</CardTitle>
          <CardDescription>
            Sign up as a candidate or recruiter to get started with HireSync.
          </CardDescription>
        </CardHeader>
        <CardContent>
          {submitError && (
            <div
              role="alert"
              className="mb-4 flex items-start gap-2.5 rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700"
            >
              <AlertCircle className="w-4 h-4 mt-0.5 shrink-0" />
              <span>{submitError}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate className="space-y-4">
            <div>
              <span className="block text-sm font-medium text-slate-700 mb-1.5">
                I am signing up as a
              </span>
              <div className="grid grid-cols-2 gap-2.5">
                {ROLE_OPTIONS.map((option) => {
                  const Icon = option.icon;
                  const isSelected = role === option.value;
                  return (
                    <button
                      key={option.value}
                      type="button"
                      disabled={isSubmitting}
                      onClick={() => setRole(option.value)}
                      className={`flex flex-col items-start rounded-lg border p-3 text-left transition-colors focus:outline-none focus:ring-2 focus:ring-primary-500 ${
                        isSelected
                          ? 'border-primary-600 bg-primary-50 text-primary-900'
                          : 'border-slate-200 bg-white text-slate-700 hover:border-slate-300 hover:bg-slate-50'
                      }`}
                    >
                      <div className="flex items-center gap-1.5 font-medium text-sm">
                        <Icon
                          className={`w-4 h-4 ${
                            isSelected ? 'text-primary-600' : 'text-slate-400'
                          }`}
                        />
                        <span>{option.label}</span>
                      </div>
                      <span className="mt-0.5 text-xs text-slate-500">{option.description}</span>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <Input
                label="First Name"
                type="text"
                name="firstName"
                autoComplete="given-name"
                placeholder="John"
                value={firstName}
                onChange={(e) => {
                  setFirstName(e.target.value);
                  if (fieldErrors.firstName) {
                    setFieldErrors((prev) => ({ ...prev, firstName: undefined }));
                  }
                  if (submitError) setSubmitError(null);
                }}
                error={fieldErrors.firstName}
                leftIcon={<User className="w-4 h-4" />}
                disabled={isSubmitting}
                required
              />

              <Input
                label="Last Name"
                type="text"
                name="lastName"
                autoComplete="family-name"
                placeholder="Doe"
                value={lastName}
                onChange={(e) => {
                  setLastName(e.target.value);
                  if (fieldErrors.lastName) {
                    setFieldErrors((prev) => ({ ...prev, lastName: undefined }));
                  }
                  if (submitError) setSubmitError(null);
                }}
                error={fieldErrors.lastName}
                leftIcon={<User className="w-4 h-4" />}
                disabled={isSubmitting}
                required
              />
            </div>

            <Input
              label="Email"
              type="email"
              name="email"
              autoComplete="email"
              placeholder="you@example.com"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value);
                if (fieldErrors.email) {
                  setFieldErrors((prev) => ({ ...prev, email: undefined }));
                }
                if (submitError) setSubmitError(null);
              }}
              error={fieldErrors.email}
              leftIcon={<Mail className="w-4 h-4" />}
              disabled={isSubmitting}
              required
            />

            <div className="relative">
              <Input
                label="Password"
                type={showPassword ? 'text' : 'password'}
                name="password"
                autoComplete="new-password"
                placeholder="Minimum 8 characters"
                value={password}
                onChange={(e) => handlePasswordChange(e.target.value)}
                error={fieldErrors.password}
                helperText="Must be at least 8 characters long"
                leftIcon={<Lock className="w-4 h-4" />}
                className="pr-10"
                disabled={isSubmitting}
                required
              />
              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                aria-label={showPassword ? 'Hide password' : 'Show password'}
                className="absolute right-3 top-[34px] text-slate-400 hover:text-slate-600 focus:outline-none"
                tabIndex={-1}
              >
                {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>

            <div className="relative">
              <Input
                label="Confirm Password"
                type={showConfirmPassword ? 'text' : 'password'}
                name="confirmPassword"
                autoComplete="new-password"
                placeholder="Re-enter your password"
                value={confirmPassword}
                onChange={(e) => handleConfirmPasswordChange(e.target.value)}
                error={fieldErrors.confirmPassword}
                leftIcon={<Lock className="w-4 h-4" />}
                className="pr-10"
                disabled={isSubmitting}
                required
              />
              <button
                type="button"
                onClick={() => setShowConfirmPassword((prev) => !prev)}
                aria-label={showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'}
                className="absolute right-3 top-[34px] text-slate-400 hover:text-slate-600 focus:outline-none"
                tabIndex={-1}
              >
                {showConfirmPassword ? (
                  <EyeOff className="w-4 h-4" />
                ) : (
                  <Eye className="w-4 h-4" />
                )}
              </button>
            </div>

            <Button type="submit" className="w-full" isLoading={isSubmitting}>
              {isSubmitting ? 'Creating account...' : 'Create Account'}
            </Button>
          </form>

          <p className="mt-5 text-sm text-slate-600 text-center">
            Already have an account?{' '}
            <Link to="/login" className="font-semibold text-primary-600 hover:text-primary-700">
              Sign In
            </Link>
          </p>
        </CardContent>
      </Card>
    </div>
  );
};
