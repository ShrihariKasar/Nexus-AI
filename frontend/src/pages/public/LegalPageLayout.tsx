import { Link } from 'react-router-dom';
import { ROUTES } from '@/utils/constants';
import { ShieldCheck } from 'lucide-react';

interface LegalPageLayoutProps {
  title: string;
  lastUpdated: string;
  summary: string;
  children: React.ReactNode;
}

export function LegalPageLayout({ title, lastUpdated, summary, children }: LegalPageLayoutProps) {
  return (
    <div className="min-h-screen bg-light-bg dark:bg-dark-bg py-16 px-4 sm:px-6 lg:px-8">
      <div className="max-w-4xl mx-auto">
        <div className="mb-8 border-b border-light-border dark:border-dark-border pb-6">
          <div className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-primary mb-3">
            <ShieldCheck className="w-4 h-4" />
            <span>Legal &amp; Compliance</span>
          </div>
          <h1 className="text-3xl sm:text-4xl font-bold text-light-text dark:text-dark-text tracking-tight">
            {title}
          </h1>
          <p className="mt-2 text-sm text-light-muted dark:text-dark-muted">
            Last updated: {lastUpdated} · Version 2026-12
          </p>
          <p className="mt-4 text-base text-light-text/90 dark:text-dark-text/90 leading-relaxed">
            {summary}
          </p>
        </div>

        <div className="space-y-8 text-sm sm:text-base text-light-text/90 dark:text-dark-text/90 leading-relaxed">
          {children}
        </div>

        <div className="mt-12 pt-6 border-t border-light-border dark:border-dark-border flex flex-wrap gap-4 text-xs text-light-muted dark:text-dark-muted">
          <Link to={ROUTES.PRIVACY} className="hover:text-primary transition-colors">Privacy Policy</Link>
          <Link to={ROUTES.TERMS} className="hover:text-primary transition-colors">Terms of Service</Link>
          <Link to={ROUTES.COOKIES} className="hover:text-primary transition-colors">Cookie Policy</Link>
          <Link to={ROUTES.AUP} className="hover:text-primary transition-colors">Acceptable Use Policy</Link>
        </div>
      </div>
    </div>
  );
}
