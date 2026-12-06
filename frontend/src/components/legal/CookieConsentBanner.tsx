import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ROUTES } from '@/utils/constants';
import { Shield } from 'lucide-react';

const CONSENT_STORAGE_KEY = 'nexus_cookie_consent';

type ConsentChoice = 'accepted' | 'rejected';

export function CookieConsentBanner() {
  const [choice, setChoice] = useState<ConsentChoice | null>(() => {
    const saved = localStorage.getItem(CONSENT_STORAGE_KEY);
    return saved === 'accepted' || saved === 'rejected' ? saved : null;
  });

  if (choice !== null) {
    return null;
  }

  const handleDecision = (decision: ConsentChoice) => {
    localStorage.setItem(CONSENT_STORAGE_KEY, decision);
    setChoice(decision);
  };

  return (
    <div
      role="dialog"
      aria-label="Cookie and storage consent"
      className="fixed bottom-4 left-4 right-4 sm:left-auto sm:right-6 sm:max-w-md z-50 rounded-2xl border border-light-border dark:border-dark-border bg-white dark:bg-[#0F172A] shadow-2xl p-4 sm:p-5"
    >
      <div className="flex items-start gap-3">
        <div className="p-2 rounded-lg bg-primary/10 text-primary shrink-0">
          <Shield className="w-4 h-4" />
        </div>
        <div className="space-y-3 text-xs text-light-muted dark:text-dark-muted">
          <p className="text-light-text dark:text-dark-text font-medium text-sm">
            Privacy &amp; Storage Preferences
          </p>
          <p className="leading-relaxed">
            Nexus AI uses essential browser storage for authentication and workspace state. See our{' '}
            <Link to={ROUTES.COOKIES} className="text-primary hover:underline font-medium">
              Cookie Policy
            </Link>{' '}
            and{' '}
            <Link to={ROUTES.PRIVACY} className="text-primary hover:underline font-medium">
              Privacy Policy
            </Link>
            .
          </p>
          <div className="flex items-center gap-2 pt-1">
            <button
              type="button"
              onClick={() => handleDecision('rejected')}
              className="flex-1 px-3 py-2 rounded-lg border border-light-border dark:border-dark-border text-light-text dark:text-dark-text font-medium hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
            >
              Reject Non-Essential
            </button>
            <button
              type="button"
              onClick={() => handleDecision('accepted')}
              className="flex-1 px-3 py-2 rounded-lg bg-primary text-white font-medium hover:bg-primary/90 transition-colors"
            >
              Accept All
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
