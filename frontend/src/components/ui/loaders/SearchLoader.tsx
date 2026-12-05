import { useReducedMotion } from '@/components/ui/motion';
import { Search } from 'lucide-react';

interface SearchLoaderProps {
  message?: string;
  className?: string;
}

/**
 * SearchLoader: Small flowing data particles
 * Visualizes cosine similarity vector projection with flowing data particles
 * moving along high-dimensional vector coordinates.
 */
export function SearchLoader({
  message = 'Scanning vector embedding space…',
  className = '',
}: SearchLoaderProps) {
  const prefersReduced = useReducedMotion();

  return (
    <div
      role="status"
      aria-live="polite"
      className={`p-8 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card flex flex-col items-center justify-center text-center ${className}`}
    >
      <div className="relative w-48 h-16 flex items-center justify-center mb-2 overflow-hidden">
        <svg viewBox="0 0 160 50" className="w-full h-full overflow-visible" fill="none">
          {/* Vector Coordinate Guideline */}
          <line x1="10" y1="25" x2="150" y2="25" stroke="#29344B" strokeWidth="1.2" strokeDasharray="3 3" />

          {/* Reference vector ticks */}
          <line x1="40" y1="20" x2="40" y2="30" stroke="#29344B" strokeWidth="1" />
          <line x1="80" y1="18" x2="80" y2="32" stroke="#29344B" strokeWidth="1.2" />
          <line x1="120" y1="20" x2="120" y2="30" stroke="#29344B" strokeWidth="1" />

          {/* Center search radar node */}
          <circle cx="80" cy="25" r="8" fill="#151E32" stroke="#818CF8" strokeWidth="1.5" />
          <circle cx="80" cy="25" r="3" fill="#818CF8" />

          {/* Flowing Data Particles */}
          {!prefersReduced && (
            <>
              <g className="nexus-search-particle">
                <circle cx="10" cy="25" r="2.5" fill="#A78BFA" />
              </g>
              <g className="nexus-search-particle" style={{ animationDelay: '0.7s' }}>
                <circle cx="10" cy="25" r="3" fill="#818CF8" />
              </g>
              <g className="nexus-search-particle" style={{ animationDelay: '1.4s' }}>
                <circle cx="10" cy="25" r="2" fill="#38BDF8" />
              </g>
            </>
          )}
        </svg>
      </div>

      <div className="flex items-center gap-2 text-xs font-medium text-light-muted dark:text-dark-muted">
        <Search className="h-3.5 w-3.5 text-primary animate-pulse" />
        <span>{message}</span>
      </div>
    </div>
  );
}
