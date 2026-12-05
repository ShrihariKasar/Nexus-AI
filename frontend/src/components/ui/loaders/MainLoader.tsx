import { useState, useEffect } from 'react';
import { useReducedMotion } from '@/components/ui/motion';
import { AlertCircle, RotateCcw } from 'lucide-react';

interface MainLoaderProps {
  fullScreen?: boolean;
  message?: string;
  showTagline?: boolean;
  timeoutMs?: number;
  className?: string;
  onRetry?: () => void;
}

/**
 * MainLoader: Signature Animated Knowledge Network N
 * 1. Clean dark navy background
 * 2. Central N symbol revealed via SVG stroke line-drawing animation
 * 3. 6 illuminated orbital knowledge nodes
 * 4. Connecting neural vector paths with traveling violet pulses
 * 5. Gentle central breathing and glow effect
 * 6. Tagline: "Connect Knowledge. Know Better."
 */
export function MainLoader({
  fullScreen = true,
  message = 'Initializing Knowledge Engine...',
  showTagline = true,
  timeoutMs = 12000,
  className = '',
  onRetry,
}: MainLoaderProps) {
  const prefersReduced = useReducedMotion();
  const [isTimedOut, setIsTimedOut] = useState(false);

  useEffect(() => {
    if (timeoutMs <= 0) return;
    const timer = setTimeout(() => {
      setIsTimedOut(true);
    }, timeoutMs);
    return () => clearTimeout(timer);
  }, [timeoutMs]);

  const containerClasses = fullScreen
    ? 'fixed inset-0 z-50 flex flex-col items-center justify-center bg-dark-bg text-dark-text p-6 select-none transition-opacity duration-500'
    : `flex flex-col items-center justify-center p-8 bg-light-card dark:bg-dark-card rounded-2xl border border-light-border dark:border-dark-border text-light-text dark:text-dark-text select-none ${className}`;

  return (
    <div
      role="status"
      aria-live="polite"
      aria-label="Loading application"
      className={containerClasses}
    >
      <div className="relative flex flex-col items-center max-w-sm w-full">
        {/* Soft centered ambient radial glow */}
        <div
          aria-hidden="true"
          className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-56 h-56 rounded-full bg-primary/20 blur-3xl pointer-events-none"
        />

        {/* SVG Animated Knowledge Network N */}
        <div className="relative w-48 h-48 sm:w-56 sm:h-56">
          <svg
            viewBox="0 0 200 200"
            className="w-full h-full overflow-visible"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
          >
            <defs>
              <linearGradient id="main-line-grad" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" stopColor="#818CF8" stopOpacity="0.9" />
                <stop offset="100%" stopColor="#A78BFA" stopOpacity="0.3" />
              </linearGradient>
              <radialGradient id="main-node-glow" cx="50%" cy="50%" r="50%">
                <stop offset="0%" stopColor="#818CF8" stopOpacity="1" />
                <stop offset="70%" stopColor="#635BDB" stopOpacity="0.6" />
                <stop offset="100%" stopColor="#635BDB" stopOpacity="0" />
              </radialGradient>
            </defs>

            {/* Outer Constellation Polygon */}
            <polygon
              points="100,30 160,65 160,135 100,170 40,135 40,65"
              stroke="#29344B"
              strokeWidth="1.2"
              strokeDasharray="3 3"
              fill="none"
            />

            {/* Connecting Radial Spokes */}
            <line x1="100" y1="100" x2="100" y2="30" stroke="#29344B" strokeWidth="1" />
            <line x1="100" y1="100" x2="160" y2="65" stroke="#29344B" strokeWidth="1" />
            <line x1="100" y1="100" x2="160" y2="135" stroke="#29344B" strokeWidth="1" />
            <line x1="100" y1="100" x2="100" y2="170" stroke="#29344B" strokeWidth="1" />
            <line x1="100" y1="100" x2="40" y2="135" stroke="#29344B" strokeWidth="1" />
            <line x1="100" y1="100" x2="40" y2="65" stroke="#29344B" strokeWidth="1" />

            {/* Traveling Light Pulses along vector paths */}
            {!prefersReduced && (
              <>
                <line
                  x1="100" y1="100" x2="100" y2="30"
                  stroke="url(#main-line-grad)"
                  strokeWidth="1.8"
                  className="nexus-pulse-line"
                />
                <line
                  x1="100" y1="100" x2="160" y2="65"
                  stroke="url(#main-line-grad)"
                  strokeWidth="1.8"
                  className="nexus-pulse-line"
                  style={{ animationDelay: '0.4s' }}
                />
                <line
                  x1="100" y1="100" x2="160" y2="135"
                  stroke="url(#main-line-grad)"
                  strokeWidth="1.8"
                  className="nexus-pulse-line"
                  style={{ animationDelay: '0.8s' }}
                />
                <line
                  x1="100" y1="100" x2="100" y2="170"
                  stroke="url(#main-line-grad)"
                  strokeWidth="1.8"
                  className="nexus-pulse-line"
                  style={{ animationDelay: '1.2s' }}
                />
                <line
                  x1="100" y1="100" x2="40" y2="135"
                  stroke="url(#main-line-grad)"
                  strokeWidth="1.8"
                  className="nexus-pulse-line"
                  style={{ animationDelay: '1.6s' }}
                />
                <line
                  x1="100" y1="100" x2="40" y2="65"
                  stroke="url(#main-line-grad)"
                  strokeWidth="1.8"
                  className="nexus-pulse-line"
                  style={{ animationDelay: '2.0s' }}
                />
              </>
            )}

            {/* 6 Sequentially Illuminating Knowledge Nodes */}
            <g className={prefersReduced ? '' : 'nexus-node-0'} transform-origin="100 30">
              <circle cx="100" cy="30" r="7" fill="url(#main-node-glow)" />
              <circle cx="100" cy="30" r="4" fill="#818CF8" />
              <circle cx="100" cy="30" r="1.5" fill="#FFFFFF" />
            </g>
            <g className={prefersReduced ? '' : 'nexus-node-1'} transform-origin="160 65">
              <circle cx="160" cy="65" r="7" fill="url(#main-node-glow)" />
              <circle cx="160" cy="65" r="4" fill="#818CF8" />
              <circle cx="160" cy="65" r="1.5" fill="#FFFFFF" />
            </g>
            <g className={prefersReduced ? '' : 'nexus-node-2'} transform-origin="160 135">
              <circle cx="160" cy="135" r="7" fill="url(#main-node-glow)" />
              <circle cx="160" cy="135" r="4" fill="#818CF8" />
              <circle cx="160" cy="135" r="1.5" fill="#FFFFFF" />
            </g>
            <g className={prefersReduced ? '' : 'nexus-node-3'} transform-origin="100 170">
              <circle cx="100" cy="170" r="7" fill="url(#main-node-glow)" />
              <circle cx="100" cy="170" r="4" fill="#818CF8" />
              <circle cx="100" cy="170" r="1.5" fill="#FFFFFF" />
            </g>
            <g className={prefersReduced ? '' : 'nexus-node-4'} transform-origin="40 135">
              <circle cx="40" cy="135" r="7" fill="url(#main-node-glow)" />
              <circle cx="40" cy="135" r="4" fill="#818CF8" />
              <circle cx="40" cy="135" r="1.5" fill="#FFFFFF" />
            </g>
            <g className={prefersReduced ? '' : 'nexus-node-5'} transform-origin="40 65">
              <circle cx="40" cy="65" r="7" fill="url(#main-node-glow)" />
              <circle cx="40" cy="65" r="4" fill="#818CF8" />
              <circle cx="40" cy="65" r="1.5" fill="#FFFFFF" />
            </g>

            {/* Central Animated N Symbol */}
            <g className={prefersReduced ? '' : 'nexus-center-symbol'}>
              {/* Outer Circular Shield */}
              <circle
                cx="100"
                cy="100"
                r="28"
                fill="#151E32"
                stroke="#818CF8"
                strokeWidth="1.5"
                strokeOpacity="0.8"
              />

              {/* Animated Line-Drawing N Path */}
              <path
                d="M88 116 V84 L112 116 V84"
                stroke="#F1F5F9"
                strokeWidth="3.2"
                strokeLinecap="round"
                strokeLinejoin="round"
                className={prefersReduced ? '' : 'nexus-path-draw'}
              />

              {/* Apex node dots */}
              <circle cx="88" cy="84" r="2" fill="#818CF8" />
              <circle cx="112" cy="116" r="2" fill="#A78BFA" />
            </g>
          </svg>
        </div>

        {/* Status Message & Tagline */}
        <div className="mt-6 text-center space-y-2">
          <p className="text-sm font-medium tracking-wide text-light-text dark:text-dark-text animate-pulse">
            {message}
          </p>

          {showTagline && (
            <p className="text-xs font-semibold uppercase tracking-widest text-primary">
              Connect Knowledge. Know Better.
            </p>
          )}
        </div>

        {/* Timeout Graceful Fallback */}
        {isTimedOut && (
          <div className="mt-6 p-3 rounded-xl border border-warning/30 bg-warning/10 text-xs text-light-muted dark:text-dark-muted flex items-center gap-2 max-w-sm text-center">
            <AlertCircle className="h-4 w-4 text-warning shrink-0" />
            <span>Connection taking longer than usual.</span>
            <button
              type="button"
              onClick={() => {
                if (onRetry) onRetry();
                else window.location.reload();
              }}
              className="ml-auto inline-flex items-center gap-1 font-semibold text-primary hover:underline"
            >
              <RotateCcw className="h-3 w-3" />
              Retry
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

export const NexusKnowledgeLoader = MainLoader;
