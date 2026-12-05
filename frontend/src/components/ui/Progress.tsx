import { cn } from '@/utils/cn';

interface ProgressProps {
  value: number; // 0-100
  showLabel?: boolean;
  size?: 'sm' | 'md';
  className?: string;
}

function getColor(value: number) {
  if (value >= 90) return 'bg-error';
  if (value >= 70) return 'bg-warning';
  return 'bg-primary';
}

export function Progress({ value, showLabel = false, size = 'md', className }: ProgressProps) {
  const clamped = Math.min(100, Math.max(0, value));
  return (
    <div className={cn('flex items-center gap-3', className)}>
      <div
        className={cn(
          'flex-1 overflow-hidden rounded-full bg-dark-elevated dark:bg-dark-elevated bg-light-elevated',
          size === 'sm' ? 'h-1.5' : 'h-2.5'
        )}
      >
        <div
          className={cn('h-full rounded-full transition-all duration-300', getColor(clamped))}
          style={{ width: `${clamped}%` }}
        />
      </div>
      {showLabel && (
        <span className="shrink-0 text-xs text-light-muted dark:text-dark-muted w-10 text-right">
          {clamped.toFixed(0)}%
        </span>
      )}
    </div>
  );
}
