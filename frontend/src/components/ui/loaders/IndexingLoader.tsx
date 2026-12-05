import { useReducedMotion } from '@/components/ui/motion';

interface IndexingLoaderProps {
  progressPercent?: number;
  label?: string;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

const sizeClasses = {
  sm: { box: 'w-10 h-10', text: 'text-[10px]' },
  md: { box: 'w-16 h-16', text: 'text-xs' },
  lg: { box: 'w-24 h-24', text: 'text-sm' },
};

/**
 * IndexingLoader: Segmented ring with actual processing progress
 * Features 12 radial tick segments that illuminate according to actual
 * vector chunk indexing progress or indeterminate rotation.
 */
export function IndexingLoader({
  progressPercent,
  label = 'Indexing Vectors…',
  size = 'md',
  className = '',
}: IndexingLoaderProps) {
  const prefersReduced = useReducedMotion();
  const { box, text } = sizeClasses[size];
  const hasProgress = typeof progressPercent === 'number';
  const clampedProgress = hasProgress ? Math.min(100, Math.max(0, progressPercent)) : null;

  // 12 segments: compute how many segments should be lit
  const activeSegments = clampedProgress !== null ? Math.round((clampedProgress / 100) * 12) : 12;

  return (
    <div
      role="progressbar"
      aria-valuenow={clampedProgress ?? undefined}
      aria-valuemin={0}
      aria-valuemax={100}
      className={`flex flex-col items-center justify-center gap-2 ${className}`}
    >
      <div className={`relative ${box}`}>
        <svg
          viewBox="0 0 100 100"
          className={`w-full h-full overflow-visible ${
            !hasProgress && !prefersReduced ? 'nexus-segmented-ring' : ''
          }`}
          fill="none"
        >
          {/* Outer circle reference */}
          <circle cx="50" cy="50" r="42" stroke="#29344B" strokeWidth="1" strokeDasharray="2 3" />

          {/* 12 Segmented radial ticks */}
          {Array.from({ length: 12 }).map((_, i) => {
            const angle = (i * 30 * Math.PI) / 180;
            const x1 = 50 + 34 * Math.cos(angle);
            const y1 = 50 + 34 * Math.sin(angle);
            const x2 = 50 + 44 * Math.cos(angle);
            const y2 = 50 + 44 * Math.sin(angle);
            const isLit = clampedProgress === null ? true : i < activeSegments;

            return (
              <line
                key={i}
                x1={x1}
                y1={y1}
                x2={x2}
                y2={y2}
                stroke={isLit ? '#818CF8' : '#29344B'}
                strokeWidth="3.2"
                strokeLinecap="round"
                className="transition-colors duration-200"
              />
            );
          })}

          {/* Central Percentage or Node */}
          {clampedProgress !== null ? (
            <text
              x="50"
              y="55"
              textAnchor="middle"
              className="fill-current text-[14px] font-mono font-bold text-light-text dark:text-dark-text"
            >
              {clampedProgress}%
            </text>
          ) : (
            <circle cx="50" cy="50" r="5" fill="#635BDB" className="animate-pulse" />
          )}
        </svg>
      </div>

      {label && (
        <span className={`${text} font-medium text-light-muted dark:text-dark-muted text-center`}>
          {label}
        </span>
      )}
    </div>
  );
}
