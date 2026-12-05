import { useState, type InputHTMLAttributes } from 'react';
import { Eye, EyeOff, Lock } from 'lucide-react';
import { cn } from '@/utils/cn';

interface PasswordInputProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'type'> {
  error?: string;
}

export function PasswordInput({ className, error, ...props }: PasswordInputProps) {
  const [visible, setVisible] = useState(false);

  return (
    <div>
      <div className="relative">
        <Lock
          className="pointer-events-none absolute left-3.5 top-1/2 h-[18px] w-[18px] -translate-y-1/2 text-slate-400 dark:text-[#94A3B8]"
          aria-hidden="true"
        />
        <input
          type={visible ? 'text' : 'password'}
          className={cn(
            'w-full rounded-xl border bg-white dark:bg-[#151E32] py-3 pl-11 pr-11 text-[14.5px] text-slate-900 dark:text-[#F1F5F9] placeholder:text-slate-400 dark:placeholder:text-[#64748B] transition-all duration-200 focus:outline-none focus:ring-4',
            error
              ? 'border-red-400 dark:border-red-500/70 focus:border-red-500 focus:ring-red-500/15'
              : 'border-[#E2E0EC] dark:border-[#29344B] hover:border-[#C7C2DC] dark:hover:border-[#3B4A6B] focus:border-[#6738F5] dark:focus:border-[#818CF8] focus:ring-[#6738F5]/12 dark:focus:ring-[#818CF8]/20',
            className
          )}
          {...props}
        />
        <button
          type="button"
          onClick={() => setVisible((prev) => !prev)}
          aria-label={visible ? 'Hide password' : 'Show password'}
          className="absolute right-3 top-1/2 -translate-y-1/2 rounded-lg p-1.5 text-slate-400 dark:text-[#94A3B8] transition-colors hover:text-slate-700 dark:hover:text-[#F1F5F9] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#6738F5]/40"
        >
          {visible ? <EyeOff className="h-[18px] w-[18px]" /> : <Eye className="h-[18px] w-[18px]" />}
        </button>
      </div>
      {error && (
        <p className="mt-1.5 text-xs font-medium text-red-600" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
