import { useReducedMotion } from '@/components/ui/motion';

interface DualOrbitalLoaderProps {
  message?: string;
  subMessage?: string;
  className?: string;
}

/**
 * DualOrbitalLoader: Counter-rotating orbital rings around the Nexus N symbol.
 * Shown while creating a new Knowledge Base repository.
 */
export function DualOrbitalLoader({
  message = 'Creating Knowledge Base...',
  subMessage = 'Initializing vector repository',
  className = '',
}: DualOrbitalLoaderProps) {
  const prefersReduced = useReducedMotion();

  return (
    <div
      role="status"
      aria-live="polite"
      aria-label={message}
      className={`flex flex-col items-center justify-center p-6 select-none ${className}`}
    >
      <div className="relative flex flex-col items-center">
        <div
          aria-hidden="true"
          className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-28 h-28 rounded-full bg-primary/20 blur-2xl pointer-events-none"
        />
        <svg
          viewBox="0 0 100 100"
          className="w-24 h-24"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
        >
          <circle
            cx="50"
            cy="50"
            r="40"
            stroke="#818CF8"
            strokeWidth="2"
            strokeOpacity="0.2"
          />
          <circle
            cx="50"
            cy="50"
            r="40"
            stroke="#818CF8"
            strokeWidth="2.5"
            strokeLinecap="round"
            strokeDasharray="65 185"
            className={prefersReduced ? '' : 'nexus-ring-cw'}
          />
          <circle
            cx="50"
            cy="50"
            r="30"
            stroke="#38BDF8"
            strokeWidth="2"
            strokeLinecap="round"
            strokeDasharray="40 150"
            className={prefersReduced ? '' : 'nexus-ring-ccw'}
          />
          <path
            d="M42 60 V40 L58 60 V40"
            className="stroke-light-text dark:stroke-[#F1F5F9]"
            strokeWidth="3"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>

        {message && (
          <p className="mt-2 text-sm font-semibold text-light-text dark:text-dark-text">
            {message}
          </p>
        )}
        {subMessage && (
          <p className="mt-0.5 text-xs text-light-muted dark:text-dark-muted">
            {subMessage}
          </p>
        )}
      </div>
    </div>
  );
}
