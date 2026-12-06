import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Mail, User } from 'lucide-react';
import { ROUTES } from '@/utils/constants';
import { cn } from '@/utils/cn';
import { AuthButton } from './AuthButton';
import { PasswordInput } from './PasswordInput';
import {
  isPasswordStrong,
  PasswordStrengthIndicator,
} from './PasswordStrengthIndicator';

interface RegisterFormProps {
  onSubmit: (
    email: string,
    password: string,
    fullName: string,
    legal: { ageConfirmed: boolean; termsAccepted: boolean; privacyAccepted: boolean; termsVersion: string }
  ) => Promise<void>;
  isLoading: boolean;
  error: string | null;
  successMessage: string | null;
}

interface RegisterFieldErrors {
  fullName?: string;
  email?: string;
  password?: string;
  confirmPassword?: string;
  ageConfirmed?: string;
  termsAccepted?: string;
}

export function RegisterForm({
  onSubmit,
  isLoading,
  error,
  successMessage,
}: RegisterFormProps) {
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [ageConfirmed, setAgeConfirmed] = useState(false);
  const [termsAccepted, setTermsAccepted] = useState(false);
  const [fieldErrors, setFieldErrors] = useState<RegisterFieldErrors>({});

  const validate = (): boolean => {
    const next: RegisterFieldErrors = {};
    if (fullName.trim().length < 2) {
      next.fullName = 'Please enter your full name.';
    }
    const trimmedEmail = email.trim();
    if (!trimmedEmail) {
      next.email = 'Work email is required.';
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedEmail)) {
      next.email = 'Enter a valid work email address.';
    }
    if (!isPasswordStrong(password)) {
      next.password = 'Password must meet all security requirements below.';
    }
    if (!confirmPassword) {
      next.confirmPassword = 'Please confirm your password.';
    } else if (password !== confirmPassword) {
      next.confirmPassword = 'Passwords do not match.';
    }
    if (!ageConfirmed) {
      next.ageConfirmed = 'You must confirm that you meet the minimum legal age requirement.';
    }
    if (!termsAccepted) {
      next.termsAccepted = 'You must accept the Terms of Service and Privacy Policy.';
    }
    setFieldErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!validate()) return;
    await onSubmit(email.trim(), password, fullName.trim(), {
      ageConfirmed,
      termsAccepted,
      privacyAccepted: termsAccepted,
      termsVersion: '2026-12',
    });
  };

  const confirmMismatch =
    confirmPassword.length > 0 && password !== confirmPassword
      ? 'Passwords do not match.'
      : fieldErrors.confirmPassword;

  return (
    <div>
      <header className="mb-6">
        <h2 className="text-[28px] font-bold tracking-tight text-slate-900 dark:text-[#F1F5F9]">
          Create Your Account
        </h2>
        <p className="mt-1.5 text-[14.5px] text-slate-500 dark:text-[#94A3B8]">
          Join Nexus today
        </p>
      </header>

      {error && (
        <div
          role="alert"
          className="mb-5 flex items-start gap-2.5 rounded-xl border border-red-200 dark:border-red-500/30 bg-red-50 dark:bg-red-500/10 px-3.5 py-3 text-xs font-medium text-red-700 dark:text-red-300"
        >
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-500 dark:text-red-400" />
          <span>{error}</span>
        </div>
      )}

      {successMessage && (
        <div
          role="status"
          className="mb-5 flex items-start gap-2.5 rounded-xl border border-emerald-200 dark:border-emerald-500/30 bg-emerald-50 dark:bg-emerald-500/10 px-3.5 py-3 text-xs font-medium text-emerald-800 dark:text-emerald-300"
        >
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600 dark:text-emerald-400" />
          <span>{successMessage}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="space-y-3.5">
        <div>
          <label htmlFor="register-fullname" className="sr-only">
            Full Name
          </label>
          <div className="relative">
            <User
              className="pointer-events-none absolute left-3.5 top-1/2 h-[18px] w-[18px] -translate-y-1/2 text-slate-400 dark:text-[#94A3B8]"
              aria-hidden="true"
            />
            <input
              id="register-fullname"
              type="text"
              autoComplete="name"
              placeholder="Full Name"
              value={fullName}
              onChange={(e) => {
                setFullName(e.target.value);
                if (fieldErrors.fullName) setFieldErrors((p) => ({ ...p, fullName: undefined }));
              }}
              className={cn(
                'w-full rounded-xl border bg-white dark:bg-[#151E32] py-3 pl-11 pr-4 text-[14.5px] text-slate-900 dark:text-[#F1F5F9] placeholder:text-slate-400 dark:placeholder:text-[#64748B] transition-all duration-200 focus:outline-none focus:ring-4',
                fieldErrors.fullName
                  ? 'border-red-400 dark:border-red-500/70 focus:border-red-500 focus:ring-red-500/15'
                  : 'border-[#E2E0EC] dark:border-[#29344B] hover:border-[#C7C2DC] dark:hover:border-[#3B4A6B] focus:border-[#6738F5] dark:focus:border-[#818CF8] focus:ring-[#6738F5]/12 dark:focus:ring-[#818CF8]/20'
              )}
              required
            />
          </div>
          {fieldErrors.fullName && (
            <p className="mt-1.5 text-xs font-medium text-red-600" role="alert">
              {fieldErrors.fullName}
            </p>
          )}
        </div>

        <div>
          <label htmlFor="register-email" className="sr-only">
            Work Email
          </label>
          <div className="relative">
            <Mail
              className="pointer-events-none absolute left-3.5 top-1/2 h-[18px] w-[18px] -translate-y-1/2 text-slate-400 dark:text-[#94A3B8]"
              aria-hidden="true"
            />
            <input
              id="register-email"
              type="email"
              autoComplete="email"
              placeholder="Work Email"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value);
                if (fieldErrors.email) setFieldErrors((p) => ({ ...p, email: undefined }));
              }}
              className={cn(
                'w-full rounded-xl border bg-white dark:bg-[#151E32] py-3 pl-11 pr-4 text-[14.5px] text-slate-900 dark:text-[#F1F5F9] placeholder:text-slate-400 dark:placeholder:text-[#64748B] transition-all duration-200 focus:outline-none focus:ring-4',
                fieldErrors.email
                  ? 'border-red-400 dark:border-red-500/70 focus:border-red-500 focus:ring-red-500/15'
                  : 'border-[#E2E0EC] dark:border-[#29344B] hover:border-[#C7C2DC] dark:hover:border-[#3B4A6B] focus:border-[#6738F5] dark:focus:border-[#818CF8] focus:ring-[#6738F5]/12 dark:focus:ring-[#818CF8]/20'
              )}
              required
            />
          </div>
          {fieldErrors.email && (
            <p className="mt-1.5 text-xs font-medium text-red-600" role="alert">
              {fieldErrors.email}
            </p>
          )}
        </div>

        <div>
          <label htmlFor="register-password" className="sr-only">
            Password
          </label>
          <PasswordInput
            id="register-password"
            autoComplete="new-password"
            placeholder="Password"
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              if (fieldErrors.password) setFieldErrors((p) => ({ ...p, password: undefined }));
            }}
            error={fieldErrors.password}
            required
          />
          <PasswordStrengthIndicator password={password} />
        </div>

        <div>
          <label htmlFor="register-confirm-password" className="sr-only">
            Confirm Password
          </label>
          <PasswordInput
            id="register-confirm-password"
            autoComplete="new-password"
            placeholder="Confirm Password"
            value={confirmPassword}
            onChange={(e) => {
              setConfirmPassword(e.target.value);
              if (fieldErrors.confirmPassword) {
                setFieldErrors((p) => ({ ...p, confirmPassword: undefined }));
              }
            }}
            error={confirmMismatch}
            required
          />
        </div>

        <div className="space-y-2.5 pt-1">
          <label className="flex items-start gap-2.5 text-xs text-slate-600 dark:text-[#94A3B8] cursor-pointer">
            <input
              type="checkbox"
              checked={ageConfirmed}
              onChange={(e) => {
                setAgeConfirmed(e.target.checked);
                if (fieldErrors.ageConfirmed) setFieldErrors((p) => ({ ...p, ageConfirmed: undefined }));
              }}
              className="mt-0.5 h-4 w-4 rounded border-slate-300 text-[#6738F5] focus:ring-[#6738F5]"
            />
            <span>
              I confirm that I am at least <strong>18 years old</strong> (or the minimum legal age in my jurisdiction).
            </span>
          </label>
          {fieldErrors.ageConfirmed && (
            <p className="text-xs font-medium text-red-600 dark:text-red-400">{fieldErrors.ageConfirmed}</p>
          )}

          <label className="flex items-start gap-2.5 text-xs text-slate-600 dark:text-[#94A3B8] cursor-pointer">
            <input
              type="checkbox"
              checked={termsAccepted}
              onChange={(e) => {
                setTermsAccepted(e.target.checked);
                if (fieldErrors.termsAccepted) setFieldErrors((p) => ({ ...p, termsAccepted: undefined }));
              }}
              className="mt-0.5 h-4 w-4 rounded border-slate-300 text-[#6738F5] focus:ring-[#6738F5]"
            />
            <span>
              I agree to the{' '}
              <Link to={ROUTES.TERMS} className="text-[#6738F5] dark:text-[#818CF8] hover:underline font-medium">
                Terms of Service
              </Link>
              ,{' '}
              <Link to={ROUTES.PRIVACY} className="text-[#6738F5] dark:text-[#818CF8] hover:underline font-medium">
                Privacy Policy
              </Link>
              , and{' '}
              <Link to={ROUTES.AUP} className="text-[#6738F5] dark:text-[#818CF8] hover:underline font-medium">
                Acceptable Use Policy
              </Link>
              .
            </span>
          </label>
          {fieldErrors.termsAccepted && (
            <p className="text-xs font-medium text-red-600 dark:text-red-400">{fieldErrors.termsAccepted}</p>
          )}
        </div>

        <div className="pt-2">
          <AuthButton isLoading={isLoading}>Create Account</AuthButton>
        </div>
      </form>

      <p className="mt-6 text-center text-[13.5px] text-slate-500 dark:text-[#94A3B8]">
        Already have an account?{' '}
        <Link
          to={ROUTES.LOGIN}
          className="font-semibold text-[#6738F5] dark:text-[#818CF8] transition-colors hover:text-[#5224DC] dark:hover:text-[#A78BFA] hover:underline"
        >
          Sign In
        </Link>
      </p>
    </div>
  );
}
