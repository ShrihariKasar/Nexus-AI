import type { ReactNode } from 'react';
import { NexusBrandPanel } from './NexusBrandPanel';

interface AuthLayoutProps {
  children: ReactNode;
}

/**
 * Split-screen authentication container matching the Nexus design system.
 * Desktop: 52% branding panel / 48% form panel inside a centered rounded card.
 * Supports both light and dark themes automatically.
 */
export function AuthLayout({ children }: AuthLayoutProps) {
  return (
    <main className="relative min-h-screen w-full flex items-center justify-center px-3 py-5 sm:px-6 sm:py-8 lg:px-10 bg-[#F4F2FB] dark:bg-[#0B1020] transition-colors duration-200">
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0"
        style={{
          background:
            'radial-gradient(circle at 12% 20%, rgba(139, 69, 255, 0.14) 0%, transparent 45%), radial-gradient(circle at 88% 82%, rgba(59, 130, 246, 0.12) 0%, transparent 45%)',
        }}
      />
      <div className="relative w-full max-w-[1100px] overflow-hidden rounded-[22px] bg-white dark:bg-[#10172A] shadow-[0_24px_70px_-15px_rgba(16,31,128,0.22)] dark:shadow-[0_24px_70px_-15px_rgba(0,0,0,0.65)] ring-1 ring-slate-900/5 dark:ring-[#29344B] flex flex-col lg:flex-row lg:min-h-[640px]">
        <NexusBrandPanel />

        {/* Right Panel: Form Surface */}
        <section className="flex flex-1 flex-col justify-center bg-white dark:bg-[#10172A] px-6 py-8 sm:px-10 sm:py-10 lg:w-[48%] lg:px-12 lg:py-11">
          <div className="mx-auto w-full max-w-[390px]">{children}</div>
        </section>
      </div>
    </main>
  );
}
