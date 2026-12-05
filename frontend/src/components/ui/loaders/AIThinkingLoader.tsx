import { Square } from 'lucide-react';
import { useReducedMotion } from '@/components/ui/motion';

export type ChatLoaderStage = 'retrieving' | 'analyzing' | 'generating' | 'finalizing';

interface AIThinkingLoaderProps {
  stage?: ChatLoaderStage;
  label?: string;
  sublabel?: string;
  onCancel?: () => void;
  className?: string;
}

const STAGE_COPY: Record<ChatLoaderStage, { label: string; sublabel: string }> = {
  retrieving: {
    label: 'Retrieving relevant knowledge…',
    sublabel: 'Searching authorized vector indices',
  },
  analyzing: {
    label: 'Analyzing document context…',
    sublabel: 'Grounding prompt in retrieved chunks',
  },
  generating: {
    label: 'Generating response…',
    sublabel: 'Streaming grounded answer',
  },
  finalizing: {
    label: 'Finalizing citations…',
    sublabel: 'Verifying source references',
  },
};

const STAGE_ORDER: ChatLoaderStage[] = ['retrieving', 'analyzing', 'generating', 'finalizing'];

/**
 * AIThinkingLoader (NexusChatLoader):
 * Enterprise knowledge-network loader displaying real backend RAG stage transitions
 * with blue-violet gradient accents, dark/light theme support, and prefers-reduced-motion.
 */
export function AIThinkingLoader({
  stage = 'retrieving',
  label,
  sublabel,
  onCancel,
  className = '',
}: AIThinkingLoaderProps) {
  const prefersReduced = useReducedMotion();
  const stageMeta = STAGE_COPY[stage];
  const displayLabel = label ?? stageMeta.label;
  const displaySublabel = sublabel ?? stageMeta.sublabel;
  const activeIdx = STAGE_ORDER.indexOf(stage);

  return (
    <div
      role="status"
      aria-live="polite"
      className={`rounded-2xl border border-indigo-500/25 dark:border-indigo-400/25 bg-gradient-to-r from-indigo-500/[0.06] via-violet-500/[0.05] to-transparent bg-light-card dark:bg-dark-card px-4 py-3 shadow-sm max-w-md ${className}`}
    >
      <div className="flex items-center justify-between gap-3">
        <div className="flex items-center gap-3 min-w-0">
          {/* Knowledge-network animated SVG */}
          <div className="relative w-12 h-6 shrink-0">
            <svg viewBox="0 0 54 24" className="w-full h-full" fill="none" aria-hidden="true">
              <defs>
                <linearGradient id="nexusLoaderGrad" x1="0%" y1="0%" x2="100%" y2="0%">
                  <stop offset="0%" stopColor="#6366F1" />
                  <stop offset="100%" stopColor="#8B5CF6" />
                </linearGradient>
              </defs>
              <line x1="8" y1="12" x2="27" y2="5" stroke="currentColor" strokeOpacity="0.2" strokeWidth="1.5" />
              <line x1="8" y1="12" x2="27" y2="19" stroke="currentColor" strokeOpacity="0.2" strokeWidth="1.5" />
              <line x1="27" y1="5" x2="46" y2="12" stroke="currentColor" strokeOpacity="0.2" strokeWidth="1.5" />
              <line x1="27" y1="19" x2="46" y2="12" stroke="currentColor" strokeOpacity="0.2" strokeWidth="1.5" />

              {!prefersReduced && (
                <>
                  <line
                    x1="8"
                    y1="12"
                    x2="27"
                    y2="5"
                    stroke="url(#nexusLoaderGrad)"
                    strokeWidth="2"
                    strokeDasharray="4 8"
                    className="nexus-pulse-line"
                  />
                  <line
                    x1="27"
                    y1="19"
                    x2="46"
                    y2="12"
                    stroke="url(#nexusLoaderGrad)"
                    strokeWidth="2"
                    strokeDasharray="4 8"
                    className="nexus-pulse-line"
                    style={{ animationDelay: '0.35s' }}
                  />
                </>
              )}

              <circle cx="8" cy="12" r="3.2" fill="#6366F1" className={prefersReduced ? '' : 'nexus-node-0'} />
              <circle cx="27" cy="5" r="2.8" fill="#818CF8" className={prefersReduced ? '' : 'nexus-node-2'} />
              <circle cx="27" cy="19" r="2.8" fill="#8B5CF6" className={prefersReduced ? '' : 'nexus-node-2'} />
              <circle cx="46" cy="12" r="3.5" fill="#A78BFA" className={prefersReduced ? '' : 'nexus-node-4'} />
            </svg>
          </div>

          {/* Stage label & sublabel */}
          <div className="min-w-0">
            <p className="text-xs font-semibold text-light-text dark:text-dark-text tracking-tight truncate">
              {displayLabel}
            </p>
            {displaySublabel && (
              <p className="text-[11px] text-light-muted dark:text-dark-muted truncate">
                {displaySublabel}
              </p>
            )}
          </div>
        </div>

        {onCancel && (
          <button
            type="button"
            onClick={onCancel}
            className="inline-flex items-center gap-1 rounded-lg border border-light-border dark:border-dark-border px-2 py-1 text-[11px] font-medium text-light-muted dark:text-dark-muted hover:text-red-500 hover:border-red-500/30 transition-colors shrink-0"
            title="Stop generating"
          >
            <Square className="h-2.5 w-2.5 fill-current" />
            Stop
          </button>
        )}
      </div>

      {/* Real 4-stage step indicator */}
      <div className="mt-2.5 flex items-center gap-1.5" aria-hidden="true">
        {STAGE_ORDER.map((s, idx) => (
          <span
            key={s}
            className={`h-1 flex-1 rounded-full transition-colors ${
              idx < activeIdx
                ? 'bg-indigo-500'
                : idx === activeIdx
                  ? prefersReduced
                    ? 'bg-violet-500'
                    : 'bg-gradient-to-r from-indigo-500 to-violet-500 animate-pulse'
                  : 'bg-light-border dark:bg-dark-border'
            }`}
          />
        ))}
      </div>
    </div>
  );
}

export const NexusChatLoader = AIThinkingLoader;
