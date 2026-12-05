import { useReducedMotion } from '@/components/ui/motion';
import { CheckCircle2, AlertCircle } from 'lucide-react';

export type DocumentProcessingState =
  | 'UPLOADING'
  | 'EXTRACTING'
  | 'CHUNKING'
  | 'INDEXING'
  | 'COMPLETED'
  | 'FAILED';

interface DocumentLoaderProps {
  state?: DocumentProcessingState;
  fileName?: string;
  progressPercent?: number;
  className?: string;
}

const stateLabels: Record<DocumentProcessingState, { label: string; sub: string }> = {
  UPLOADING: {
    label: 'Uploading Document',
    sub: 'Transferring file to secure workspace storage',
  },
  EXTRACTING: {
    label: 'Extracting Content',
    sub: 'Parsing headings, tables, and structured text',
  },
  CHUNKING: {
    label: 'Decomposing Chunks',
    sub: 'Transforming document structure into semantic vector nodes',
  },
  INDEXING: {
    label: 'Indexing Vectors',
    sub: 'Calculating dense embeddings and writing to index',
  },
  COMPLETED: {
    label: 'Processing Complete',
    sub: 'Document is indexed and ready for retrieval',
  },
  FAILED: {
    label: 'Processing Failed',
    sub: 'An error occurred during extraction or embedding',
  },
};

/**
 * DocumentLoader: Document transforming into knowledge nodes
 * Features a document silhouette with an extraction wave that releases
 * illuminated vector knowledge nodes.
 */
export function DocumentLoader({
  state = 'EXTRACTING',
  fileName,
  progressPercent,
  className = '',
}: DocumentLoaderProps) {
  const prefersReduced = useReducedMotion();
  const info = stateLabels[state] || stateLabels.EXTRACTING;
  const isFailed = state === 'FAILED';
  const isCompleted = state === 'COMPLETED';

  return (
    <div
      role="status"
      aria-live="polite"
      className={`rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-5 shadow-card ${className}`}
    >
      <div className="flex items-start gap-4">
        {/* Horizon Scanner Document Card */}
        <div className="relative h-14 w-11 rounded-lg bg-[#151E32] border border-[#818CF8]/40 flex flex-col items-center justify-center shrink-0 overflow-hidden p-1.5">
          {isCompleted ? (
            <CheckCircle2 className="h-6 w-6 text-success" />
          ) : isFailed ? (
            <AlertCircle className="h-6 w-6 text-error" />
          ) : (
            <>
              <div className="w-full space-y-1.5" aria-hidden="true">
                <div className="h-1 w-5 rounded-full bg-white/25" />
                <div className="h-1 w-full rounded-full bg-white/15" />
                <div className="h-1 w-6 rounded-full bg-white/15" />
                <div className="h-1 w-7 rounded-full bg-white/15" />
              </div>
              {!prefersReduced && (
                <div
                  aria-hidden="true"
                  className="absolute inset-x-0 h-0.5 bg-gradient-to-r from-transparent via-[#38BDF8] to-transparent shadow-[0_0_10px_#38BDF8] nexus-horizon-scan pointer-events-none"
                />
              )}
            </>
          )}
        </div>

        {/* Content Info */}
        <div className="flex-1 min-w-0">
          <div className="flex items-center justify-between gap-2 mb-1">
            <h4 className="text-sm font-semibold text-light-text dark:text-dark-text truncate">
              {fileName || info.label}
            </h4>
            <span
              className={`text-[10px] font-mono uppercase font-bold px-2 py-0.5 rounded-full ${
                isCompleted
                  ? 'bg-success/10 text-success'
                  : isFailed
                  ? 'bg-error/10 text-error'
                  : 'bg-primary/10 text-primary'
              }`}
            >
              {state}
            </span>
          </div>

          <p className="text-xs text-light-muted dark:text-dark-muted mb-3">
            {info.sub}
          </p>

          {/* Progress bar if percent is specified */}
          {typeof progressPercent === 'number' && !isCompleted && !isFailed && (
            <div className="w-full bg-light-elevated dark:bg-dark-elevated h-1.5 rounded-full overflow-hidden">
              <div
                className="bg-primary h-full rounded-full transition-all duration-300"
                style={{ width: `${Math.min(100, Math.max(0, progressPercent))}%` }}
              />
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export const NexusDocumentLoader = DocumentLoader;
