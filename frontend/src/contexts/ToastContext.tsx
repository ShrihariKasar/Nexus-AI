import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { Check, AlertCircle, X } from 'lucide-react';

type ToastVariant = 'success' | 'error';

export interface NotificationItem {
  id: string;
  title: string;
  description?: string;
  variant: ToastVariant;
  createdAt: string;
  read: boolean;
}

interface ToastItem {
  id: string;
  title: string;
  description?: string;
  variant: ToastVariant;
  durationMs: number;
}

interface ToastContextValue {
  showToast: (opts: {
    title: string;
    description?: string;
    variant?: ToastVariant;
    durationMs?: number;
  }) => void;
  success: (title: string, description?: string) => void;
  error: (title: string, description?: string) => void;
  notifications: NotificationItem[];
  unreadCount: number;
  markAllRead: () => void;
  clearNotifications: () => void;
}

const STORAGE_KEY = 'nexus_notifications';
const ToastContext = createContext<ToastContextValue | null>(null);

export function ToastProvider({ children }: { children: React.ReactNode }) {
  const [toasts, setToasts] = useState<ToastItem[]>([]);
  const [notifications, setNotifications] = useState<NotificationItem[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as NotificationItem[]) : [];
    } catch {
      return [];
    }
  });

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(notifications));
    } catch {
      // Ignore storage quota errors
    }
  }, [notifications]);

  const dismiss = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const markAllRead = useCallback(() => {
    setNotifications((prev) => prev.map((n) => (n.read ? n : { ...n, read: true })));
  }, []);

  const clearNotifications = useCallback(() => {
    setNotifications([]);
  }, []);

  const showToast = useCallback(
    ({
      title,
      description,
      variant = 'success',
      durationMs = 4000,
    }: {
      title: string;
      description?: string;
      variant?: ToastVariant;
      durationMs?: number;
    }) => {
      const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
      setToasts((prev) => [...prev.slice(-3), { id, title, description, variant, durationMs }]);
      setNotifications((prev) => [
        {
          id,
          title,
          description,
          variant,
          createdAt: new Date().toISOString(),
          read: false,
        },
        ...prev.slice(0, 24),
      ]);
      window.setTimeout(() => {
        dismiss(id);
      }, durationMs);
    },
    [dismiss]
  );

  const unreadCount = notifications.filter((n) => !n.read).length;

  const success = useCallback(
    (title: string, description?: string) => showToast({ title, description, variant: 'success' }),
    [showToast]
  );

  const error = useCallback(
    (title: string, description?: string) => showToast({ title, description, variant: 'error' }),
    [showToast]
  );

  return (
    <ToastContext.Provider
      value={{
        showToast,
        success,
        error,
        notifications,
        unreadCount,
        markAllRead,
        clearNotifications,
      }}
    >
      {children}

      {/* Bottom-right toast stack (1 + 2: Icon + Left Accent Strip + Auto-timer bar) */}
      <div
        aria-live="polite"
        className="fixed bottom-5 right-5 z-[100] flex flex-col gap-2.5 w-full max-w-sm pointer-events-none px-4 sm:px-0"
      >
        {toasts.map((t) => {
          const isSuccess = t.variant === 'success';
          return (
            <div
              key={t.id}
              className="pointer-events-auto rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-lg overflow-hidden animate-in slide-in-from-right-5 fade-in duration-200"
            >
              <div
                className={`p-3.5 flex items-start justify-between gap-3 border-l-4 ${
                  isSuccess ? 'border-emerald-500' : 'border-red-500'
                }`}
              >
                <div className="flex items-start gap-2.5 min-w-0">
                  <span
                    className={`mt-0.5 w-6 h-6 rounded-full flex items-center justify-center shrink-0 ${
                      isSuccess
                        ? 'bg-emerald-500/15 text-emerald-500'
                        : 'bg-red-500/15 text-red-500'
                    }`}
                  >
                    {isSuccess ? <Check className="h-3.5 w-3.5" /> : <AlertCircle className="h-3.5 w-3.5" />}
                  </span>
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-light-text dark:text-dark-text truncate">
                      {t.title}
                    </p>
                    {t.description && (
                      <p className="text-[11px] text-light-muted dark:text-dark-muted mt-0.5 leading-snug">
                        {t.description}
                      </p>
                    )}
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => dismiss(t.id)}
                  className="text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text shrink-0 p-0.5"
                  aria-label="Dismiss notification"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              </div>
              <div
                className={`h-0.5 ${isSuccess ? 'bg-emerald-500' : 'bg-red-500'}`}
                style={{
                  animation: `nexusToastTimer ${t.durationMs}ms linear forwards`,
                }}
              />
            </div>
          );
        })}
      </div>
      <style>{`
        @keyframes nexusToastTimer {
          from { width: 100%; }
          to { width: 0%; }
        }
      `}</style>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const ctx = useContext(ToastContext);
  if (!ctx) {
    throw new Error('useToast must be used within a ToastProvider');
  }
  return ctx;
}
