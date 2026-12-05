import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { ArrowRight } from 'lucide-react';
import { ButtonLoader } from '@/components/ui/loaders';
import { cn } from '@/utils/cn';

interface AuthButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  isLoading?: boolean;
  children: ReactNode;
}

export function AuthButton({
  isLoading = false,
  disabled,
  children,
  className,
  ...props
}: AuthButtonProps) {
  return (
    <button
      type="submit"
      disabled={disabled || isLoading}
      className={cn(
        'group relative flex w-full items-center justify-center gap-2 rounded-xl py-3.5 px-5 text-[15px] font-semibold text-white transition-all duration-200 focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-[#6738F5]/30 disabled:cursor-not-allowed disabled:opacity-65 cursor-pointer',
        'shadow-[0_10px_24px_-6px_rgba(103,56,245,0.5)] hover:shadow-[0_14px_28px_-6px_rgba(103,56,245,0.6)] hover:-translate-y-[1px] active:translate-y-0',
        className
      )}
      style={{
        background: 'linear-gradient(90deg, #6738F5 0%, #8B45FF 100%)',
      }}
      {...props}
    >
      {isLoading ? (
        <>
          <ButtonLoader className="h-4 w-4 text-white" />
          <span>Please wait…</span>
        </>
      ) : (
        <>
          <span>{children}</span>
          <ArrowRight className="h-4 w-4 transition-transform duration-200 group-hover:translate-x-0.5" />
        </>
      )}
    </button>
  );
}
