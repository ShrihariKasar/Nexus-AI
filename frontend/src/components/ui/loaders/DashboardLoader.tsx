import { useReducedMotion } from '@/components/ui/motion';

interface DashboardLoaderProps {
  message?: string;
  className?: string;
}

/**
 * DashboardLoader: Compact connected-node animation
 * Designed for workspace metrics, charts, and analytics panels.
 */
export function DashboardLoader({
  message = 'Aggregating workspace intelligence…',
  className = '',
}: DashboardLoaderProps) {
  const prefersReduced = useReducedMotion();

  return (
    <div
      role="status"
      aria-live="polite"
      className={`flex flex-col items-center justify-center p-8 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card text-light-text dark:text-dark-text min-h-[260px] ${className}`}
    >
      <div className="relative w-24 h-24 mb-4">
        <svg viewBox="0 0 100 100" className="w-full h-full overflow-visible" fill="none">
          {/* Diamond connecting lines */}
          <polygon
            points="50,15 85,50 50,85 15,50"
            stroke="#29344B"
            strokeWidth="1.5"
            strokeDasharray="2 2"
          />

          {/* Cross connections */}
          <line x1="50" y1="15" x2="50" y2="85" stroke="#29344B" strokeWidth="1" />
          <line x1="15" y1="50" x2="85" y2="50" stroke="#29344B" strokeWidth="1" />

          {/* Traveling pulses */}
          {!prefersReduced && (
            <>
              <line
                x1="50" y1="50" x2="50" y2="15"
                stroke="#818CF8"
                strokeWidth="2"
                strokeDasharray="4 8"
                className="nexus-pulse-line"
              />
              <line
                x1="50" y1="50" x2="85" y2="50"
                stroke="#A78BFA"
                strokeWidth="2"
                strokeDasharray="4 8"
                className="nexus-pulse-line"
                style={{ animationDelay: '0.4s' }}
              />
              <line
                x1="50" y1="50" x2="50" y2="85"
                stroke="#818CF8"
                strokeWidth="2"
                strokeDasharray="4 8"
                className="nexus-pulse-line"
                style={{ animationDelay: '0.8s' }}
              />
              <line
                x1="50" y1="50" x2="15" y2="50"
                stroke="#A78BFA"
                strokeWidth="2"
                strokeDasharray="4 8"
                className="nexus-pulse-line"
                style={{ animationDelay: '1.2s' }}
              />
            </>
          )}

          {/* 4 Connected Nodes */}
          <circle cx="50" cy="15" r="4.5" fill="#818CF8" className={prefersReduced ? '' : 'nexus-node-0'} />
          <circle cx="85" cy="50" r="4.5" fill="#A78BFA" className={prefersReduced ? '' : 'nexus-node-2'} />
          <circle cx="50" cy="85" r="4.5" fill="#818CF8" className={prefersReduced ? '' : 'nexus-node-4'} />
          <circle cx="15" cy="50" r="4.5" fill="#A78BFA" className={prefersReduced ? '' : 'nexus-node-1'} />

          {/* Central Kernel */}
          <circle cx="50" cy="50" r="10" fill="#151E32" stroke="#635BDB" strokeWidth="1.5" />
          <circle cx="50" cy="50" r="4" fill="#818CF8" />
        </svg>
      </div>

      <p className="text-xs font-medium text-light-muted dark:text-dark-muted animate-pulse text-center">
        {message}
      </p>
    </div>
  );
}
