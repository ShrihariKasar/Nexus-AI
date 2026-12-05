import { useReducedMotion } from '@/components/ui/motion';

type ButtonLoaderSize = 'xs' | 'sm' | 'md' | 'lg';

interface ButtonLoaderProps {
  size?: ButtonLoaderSize;
  className?: string;
  label?: string;
}

const sizeMap: Record<ButtonLoaderSize, { box: string; stroke: number }> = {
  xs: { box: 'h-3.5 w-3.5', stroke: 2.2 },
  sm: { box: 'h-4 w-4', stroke: 2.5 },
  md: { box: 'h-5 w-5', stroke: 2.8 },
  lg: { box: 'h-6 w-6', stroke: 3.2 },
};

/**
 * ButtonLoader: Compact animated N symbol
 * Distinctive button loading indicator featuring the Nexus geometric N symbol
 * with line pulse and glowing nodes.
 */
export function ButtonLoader({
  size = 'sm',
  className = '',
  label,
}: ButtonLoaderProps) {
  const prefersReduced = useReducedMotion();
  const { box, stroke } = sizeMap[size] || sizeMap.sm;

  return (
    <span className={`inline-flex items-center gap-2 ${className}`} role="status">
      <svg
        viewBox="0 0 24 24"
        className={`${box} shrink-0 text-current overflow-visible`}
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
      >
        {/* Subtle background guide */}
        <circle cx="12" cy="12" r="10" stroke="currentColor" strokeOpacity="0.25" strokeWidth="1" />

        {/* Geometric N with pulse/draw */}
        <path
          d="M7 17 V7 L17 17 V7"
          stroke="currentColor"
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeLinejoin="round"
          className={prefersReduced ? '' : 'nexus-path-draw'}
        />

        {/* Apex glowing nodes */}
        <circle cx="7" cy="7" r="1.5" fill="currentColor" />
        <circle cx="17" cy="17" r="1.5" fill="currentColor" />
      </svg>
      {label && <span className="text-xs font-medium">{label}</span>}
    </span>
  );
}
