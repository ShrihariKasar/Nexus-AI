import { useReducedMotion } from '@/components/ui/motion';

interface RadarPulseLoaderProps {
  fullScreen?: boolean;
  message?: string;
  subMessage?: string;
  className?: string;
}

/**
 * RadarPulseLoader: Sonar wave pulse around the Nexus N emblem.
 * Shown after sign-in while restoring/initializing the workspace session.
 */
export function RadarPulseLoader({
  fullScreen = false,
  message = 'Connecting Nexus...',
  subMessage = 'Preparing your workspace',
  className = '',
}: RadarPulseLoaderProps) {
  const prefersReduced = useReducedMotion();

  const containerClasses = fullScreen
    ? 'fixed inset-0 z-50 flex flex-col items-center justify-center bg-light-bg/95 dark:bg-dark-bg/95 backdrop-blur-sm p-6 select-none'
    : `flex flex-col items-center justify-center p-6 select-none ${className}`;

  return (
    <div
      role="status"
      aria-live="polite"
      aria-label={message}
      className={containerClasses}
    >
      <div className="relative flex flex-col items-center">
        <div
          aria-hidden="true"
          className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-36 h-36 rounded-full bg-primary/20 blur-2xl pointer-events-none"
        />
        <svg
          viewBox="0 0 100 100"
          className="w-28 h-28 overflow-visible"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
        >
          {!prefersReduced && (
            <>
              <circle cx="50" cy="50" r="26" stroke="#818CF8" strokeWidth="1.8" className="nexus-sonar-1" />
              <circle cx="50" cy="50" r="26" stroke="#A78BFA" strokeWidth="1.8" className="nexus-sonar-2" />
              <circle cx="50" cy="50" r="26" stroke="#38BDF8" strokeWidth="1.8" className="nexus-sonar-3" />
            </>
          )}
          <circle
            cx="50"
            cy="50"
            r="19"
            className="fill-dark-card stroke-[#818CF8]"
            strokeWidth="1.8"
          />
          <path
            d="M44 57 V43 L56 57 V43"
            stroke="#F1F5F9"
            strokeWidth="2.6"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>

        {message && (
          <p className="mt-3 text-sm font-semibold text-light-text dark:text-dark-text">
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
