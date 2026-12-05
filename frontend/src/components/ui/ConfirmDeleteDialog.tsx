import { useEffect, useState } from 'react';
import { AlertTriangle } from 'lucide-react';
import { Modal } from './Modal';
import { Button } from './Button';
import { Input } from './Input';

interface ConfirmDeleteDialogProps {
  open: boolean;
  onClose: () => void;
  onConfirm: () => void | Promise<void>;
  title: string;
  description?: string;
  impacts: string[];
  acknowledgeLabel?: string;
  confirmText?: string;
  confirmButtonLabel?: string;
  isLoading?: boolean;
}

export function ConfirmDeleteDialog({
  open,
  onClose,
  onConfirm,
  title,
  description = 'This is a permanent, destructive action.',
  impacts,
  acknowledgeLabel = 'I understand this action is permanent and cannot be undone.',
  confirmText,
  confirmButtonLabel = 'Delete Forever',
  isLoading = false,
}: ConfirmDeleteDialogProps) {
  const [acknowledged, setAcknowledged] = useState(false);
  const [typedValue, setTypedValue] = useState('');

  useEffect(() => {
    if (!open) {
      setAcknowledged(false);
      setTypedValue('');
    }
  }, [open]);

  const requiresTyping = Boolean(confirmText && confirmText.trim().length > 0);
  const isTypingValid = !requiresTyping || typedValue.trim() === confirmText?.trim();
  const canConfirm = acknowledged && isTypingValid && !isLoading;

  return (
    <Modal
      open={open}
      onClose={() => {
        if (!isLoading) onClose();
      }}
      size="md"
      className="overflow-hidden"
      footer={
        <>
          <Button variant="ghost" size="sm" disabled={isLoading} onClick={onClose}>
            Cancel
          </Button>
          <Button
            variant="danger"
            size="sm"
            isLoading={isLoading}
            disabled={!canConfirm}
            onClick={() => void onConfirm()}
          >
            {confirmButtonLabel}
          </Button>
        </>
      }
    >
      <div className="-m-5 mb-4 h-1 bg-gradient-to-r from-red-500 to-rose-600" />
      <div className="space-y-4 pt-1">
        <div className="flex items-start gap-3">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-red-500/15 text-red-500">
            <AlertTriangle className="h-5 w-5" />
          </div>
          <div>
            <h3 className="text-base font-bold text-light-text dark:text-dark-text">{title}</h3>
            <p className="text-xs text-light-muted dark:text-dark-muted mt-0.5">{description}</p>
          </div>
        </div>

        {/* #4 Impact Summary */}
        {impacts.length > 0 && (
          <div className="rounded-xl bg-red-500/10 border border-red-500/20 p-3 text-xs text-red-400 space-y-1">
            <div className="font-semibold text-red-500 dark:text-red-400">
              What will be permanently deleted:
            </div>
            {impacts.map((item) => (
              <div key={item}>• {item}</div>
            ))}
          </div>
        )}

        {/* #10 Checkbox Acknowledgment */}
        <label className="flex items-start gap-2.5 text-xs text-light-muted dark:text-dark-muted cursor-pointer select-none">
          <input
            type="checkbox"
            checked={acknowledged}
            onChange={(e) => setAcknowledged(e.target.checked)}
            className="mt-0.5 accent-red-600 rounded"
          />
          <span>{acknowledgeLabel}</span>
        </label>

        {/* #3 Type-to-Confirm Guard */}
        {requiresTyping && confirmText && (
          <div className="space-y-1.5">
            <label className="block text-xs text-light-muted dark:text-dark-muted">
              Type{' '}
              <code className="px-1.5 py-0.5 rounded bg-red-500/10 text-red-500 font-semibold">
                {confirmText}
              </code>{' '}
              to confirm:
            </label>
            <Input
              value={typedValue}
              onChange={(e) => setTypedValue(e.target.value)}
              placeholder={confirmText}
              autoFocus
            />
          </div>
        )}
      </div>
    </Modal>
  );
}
