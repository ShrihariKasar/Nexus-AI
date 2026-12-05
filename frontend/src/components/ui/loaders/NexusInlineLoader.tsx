import { useReducedMotion } from '@/components/ui/motion';

type InlineSize = 'xs' | 'sm' | 'md' | 'lg';

interface NexusInlineLoaderProps {
  size?: InlineSize;
  className?: string;
  label?: string;
}

const sizeMap: Record<InlineSize, { svg: string; radius: number }> = {
  xs: { svg: 'h-3.5 w-3.5', radius: 1.5 },
  sm: { svg: 'h-4 w-4', radius: 2.0 },
  md: { svg: 'h-6 w-6', radius: 2.8 },
  lg: { svg: 'h-8 w-8', radius: 3.5 },
};

/**
 * Compact branded loading indicator (NexusInlineLoader)
 * Replaces generic circular spinners with the distinctive Nexus Knowledge Triad emblem.
 */
export function NexusInlineLoader({
  size = 'md',
  className = '',
  label,
}: NexusInlineLoaderProps) {
  const prefersReduced = useReducedMotion();
  const { svg, radius } = sizeMap[size] || sizeMap.md;

  return (
    <span className={`inline-flex items-center gap-2 ${className}`} role="status">
      <svg
        viewBox="0 0 24 24"
        className={`${svg} shrink-0 text-primary ${prefersReduced ? '' : 'animate-spin'}`}
        style={{ animationDuration: '3s' }}
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
      >
        {/* Connecting Triangular Edges */}
        <polygon
          points="12,3 21,19 3,19"
          stroke="currentColor"
          strokeWidth="1.5"
          strokeOpacity="0.4"
          fill="none"
        />

        {/* Outer orbital nodes */}
        <circle cx="12" cy="3" r={radius} fill="#818CF8" />
        <circle cx="21" cy="19" r={radius} fill="#A78BFA" />
        <circle cx="3" cy="19" r={radius} fill="#635BDB" />

        {/* Center Kernel */}
        <circle cx="12" cy="13.5" r={radius * 0.9} fill="currentColor" />
      </svg>
      {label && <span className="text-xs font-medium">{label}</span>}
    </span>
  );
}
