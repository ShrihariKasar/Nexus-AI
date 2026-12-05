import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Info, Mail } from 'lucide-react';
import { ROUTES } from '@/utils/constants';
import { cn } from '@/utils/cn';
import { AuthButton } from './AuthButton';
import { PasswordInput } from './PasswordInput';

interface LoginFormProps {
  onSubmit: (email: string, password: string) => Promise<void>;
  isLoading: boolean;
  error: string | null;
}

export function LoginForm({ onSubmit, isLoading, error }: LoginFormProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<{ email?: string; password?: string }>({});
  const [forgotNotice, setForgotNotice] = useState(false);

  const validate = (): boolean => {
    const next: { email?: string; password?: string } = {};
    const trimmed = email.trim();
    if (!trimmed) {
      next.email = 'Email address is required.';
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
      next.email = 'Enter a valid email address.';
    }
    if (!password) {
      next.password = 'Password is required.';
    }
    setFieldErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setForgotNotice(false);
    if (!validate()) return;
    await onSubmit(email.trim(), password);
  };

  return (
    <div>
      <header className="mb-7">
        <h2 className="text-[28px] font-bold tracking-tight text-slate-900 dark:text-[#F1F5F9]">
          Welcome Back
        </h2>
        <p className="mt-1.5 text-[14.5px] text-slate-500 dark:text-[#94A3B8]">
          Sign in to your Nexus account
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

      {forgotNotice && (
        <div
          role="status"
          className="mb-5 flex items-start gap-2.5 rounded-xl border border-violet-200 dark:border-[#818CF8]/30 bg-violet-50 dark:bg-[#818CF8]/10 px-3.5 py-3 text-xs text-slate-700 dark:text-[#F1F5F9]"
        >
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-[#6738F5] dark:text-[#818CF8]" />
          <span>
            Self-service password reset is not yet configured. Please contact your organization administrator for assistance.
          </span>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        <div>
          <label htmlFor="login-email" className="sr-only">
            Email Address
          </label>
          <div className="relative">
            <Mail
              className="pointer-events-none absolute left-3.5 top-1/2 h-[18px] w-[18px] -translate-y-1/2 text-slate-400 dark:text-[#94A3B8]"
              aria-hidden="true"
            />
            <input
              id="login-email"
              type="email"
              autoComplete="email"
              placeholder="Email Address"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value);
                if (fieldErrors.email) setFieldErrors((prev) => ({ ...prev, email: undefined }));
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
          <label htmlFor="login-password" className="sr-only">
            Password
          </label>
          <PasswordInput
            id="login-password"
            autoComplete="current-password"
            placeholder="Password"
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              if (fieldErrors.password) setFieldErrors((prev) => ({ ...prev, password: undefined }));
            }}
            error={fieldErrors.password}
            required
          />
        </div>

        <div className="flex items-center justify-end pt-0.5">
          <button
            type="button"
            onClick={() => setForgotNotice((prev) => !prev)}
            className="text-[13px] font-medium text-[#6738F5] dark:text-[#818CF8] transition-colors hover:text-[#5224DC] dark:hover:text-[#A78BFA] hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#6738F5]/40 rounded cursor-pointer"
          >
            Forgot password?
          </button>
        </div>

        <div className="pt-1">
          <AuthButton isLoading={isLoading}>Sign In</AuthButton>
        </div>
      </form>

      <p className="mt-7 text-center text-[13.5px] text-slate-500 dark:text-[#94A3B8]">
        Don&apos;t have an account?{' '}
        <Link
          to={ROUTES.REGISTER}
          className="font-semibold text-[#6738F5] dark:text-[#818CF8] transition-colors hover:text-[#5224DC] dark:hover:text-[#A78BFA] hover:underline"
        >
          Create account
        </Link>
      </p>
    </div>
  );
}
