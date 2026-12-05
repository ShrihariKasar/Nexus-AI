import { Check, Circle } from 'lucide-react';
import { cn } from '@/utils/cn';

export interface PasswordChecks {
  minLength: boolean;
  hasUppercase: boolean;
  hasLowercase: boolean;
  hasNumber: boolean;
}

export function evaluatePassword(password: string): PasswordChecks {
  return {
    minLength: password.length >= 8,
    hasUppercase: /[A-Z]/.test(password),
    hasLowercase: /[a-z]/.test(password),
    hasNumber: /[0-9]/.test(password),
  };
}

export function isPasswordStrong(password: string): boolean {
  const checks = evaluatePassword(password);
  return checks.minLength && checks.hasUppercase && checks.hasLowercase && checks.hasNumber;
}

interface PasswordStrengthIndicatorProps {
  password: string;
}

const REQUIREMENTS: Array<{ key: keyof PasswordChecks; label: string }> = [
  { key: 'minLength', label: 'Minimum 8 characters' },
  { key: 'hasUppercase', label: 'One uppercase letter' },
  { key: 'hasLowercase', label: 'One lowercase letter' },
  { key: 'hasNumber', label: 'One number' },
];

export function PasswordStrengthIndicator({ password }: PasswordStrengthIndicatorProps) {
  if (!password) return null;

  const checks = evaluatePassword(password);
  const score = Object.values(checks).filter(Boolean).length;

  const strengthMeta =
    score <= 1
      ? { label: 'Weak', barClass: 'bg-red-500', textClass: 'text-red-600' }
      : score === 2
        ? { label: 'Fair', barClass: 'bg-amber-500', textClass: 'text-amber-600' }
        : score === 3
          ? { label: 'Good', barClass: 'bg-blue-500', textClass: 'text-blue-600' }
          : { label: 'Strong', barClass: 'bg-emerald-500', textClass: 'text-emerald-600' };

  return (
    <div className="mt-2.5 rounded-xl border border-slate-200/80 dark:border-[#29344B] bg-slate-50/70 dark:bg-[#151E32] p-3">
      <div className="mb-2 flex items-center justify-between text-xs">
        <span className="font-medium text-slate-600 dark:text-[#94A3B8]">Password strength</span>
        <span className={cn('font-semibold', strengthMeta.textClass)}>{strengthMeta.label}</span>
      </div>

      <div className="mb-2.5 grid grid-cols-4 gap-1.5" aria-hidden="true">
        {[1, 2, 3, 4].map((segment) => (
          <span
            key={segment}
            className={cn(
              'h-1.5 rounded-full transition-colors duration-200',
              score >= segment ? strengthMeta.barClass : 'bg-slate-200 dark:bg-[#29344B]'
            )}
          />
        ))}
      </div>

      <ul className="grid grid-cols-1 gap-1 sm:grid-cols-2">
        {REQUIREMENTS.map(({ key, label }) => {
          const met = checks[key];
          return (
            <li
              key={key}
              className={cn(
                'flex items-center gap-1.5 text-[11.5px] transition-colors',
                met ? 'text-emerald-700 dark:text-emerald-400 font-medium' : 'text-slate-500 dark:text-[#94A3B8]'
              )}
            >
              {met ? (
                <Check className="h-3.5 w-3.5 shrink-0 text-emerald-600" aria-hidden="true" />
              ) : (
                <Circle className="h-3 w-3 shrink-0 text-slate-300" aria-hidden="true" />
              )}
              <span>{label}</span>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
