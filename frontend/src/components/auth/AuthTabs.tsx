import { Link } from 'react-router-dom';
import { ROUTES } from '@/utils/constants';
import { cn } from '@/utils/cn';

interface AuthTabsProps {
  activeTab: 'login' | 'register';
}

export function AuthTabs({ activeTab }: AuthTabsProps) {
  return (
    <nav
      aria-label="Authentication mode"
      className="mb-8 grid grid-cols-2 border-b border-slate-200/90 dark:border-[#29344B]"
    >
      <Link
        to={ROUTES.LOGIN}
        aria-current={activeTab === 'login' ? 'page' : undefined}
        className={cn(
          'relative pb-3.5 text-center text-[15px] font-semibold transition-colors duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#6738F5]/40 rounded-t-md',
          activeTab === 'login'
            ? 'text-[#6738F5] dark:text-[#818CF8]'
            : 'text-slate-500 hover:text-slate-800 dark:text-[#94A3B8] dark:hover:text-[#F1F5F9]'
        )}
      >
        Sign In
        <span
          className={cn(
            'absolute inset-x-0 -bottom-px h-[2.5px] rounded-full bg-[#6738F5] dark:bg-[#818CF8] transition-all duration-200',
            activeTab === 'login' ? 'opacity-100 scale-x-100' : 'opacity-0 scale-x-0'
          )}
        />
      </Link>

      <Link
        to={ROUTES.REGISTER}
        aria-current={activeTab === 'register' ? 'page' : undefined}
        className={cn(
          'relative pb-3.5 text-center text-[15px] font-semibold transition-colors duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#6738F5]/40 rounded-t-md',
          activeTab === 'register'
            ? 'text-[#6738F5] dark:text-[#818CF8]'
            : 'text-slate-500 hover:text-slate-800 dark:text-[#94A3B8] dark:hover:text-[#F1F5F9]'
        )}
      >
        Create Account
        <span
          className={cn(
            'absolute inset-x-0 -bottom-px h-[2.5px] rounded-full bg-[#6738F5] dark:bg-[#818CF8] transition-all duration-200',
            activeTab === 'register' ? 'opacity-100 scale-x-100' : 'opacity-0 scale-x-0'
          )}
        />
      </Link>
    </nav>
  );
}
