import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, Bell, Sun, Moon, Monitor, ChevronDown, User, Settings, LogOut, Check, AlertCircle, CheckCheck, Trash2 } from 'lucide-react';
import { useAuth } from '@/hooks/useAuth';
import { useTheme } from '@/hooks/useTheme';
import { useWorkspace } from '@/hooks/useWorkspace';
import { useToast } from '@/contexts/ToastContext';
import { Avatar } from '@/components/ui/Avatar';
import { Dropdown } from '@/components/ui/Dropdown';
import { ROUTES } from '@/utils/constants';
import { cn } from '@/utils/cn';
import type { Theme } from '@/contexts/ThemeContext';

const themeIcons: Record<Theme, React.ReactNode> = {
  light:  <Sun className="h-4 w-4" />,
  dark:   <Moon className="h-4 w-4" />,
  system: <Monitor className="h-4 w-4" />,
};

const themeOrder: Theme[] = ['light', 'dark', 'system'];

function formatRelativeTime(iso: string): string {
  const diffSec = Math.max(0, Math.floor((Date.now() - new Date(iso).getTime()) / 1000));
  if (diffSec < 60) return 'Just now';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  return `${Math.floor(diffHr / 24)}d ago`;
}

export function TopNav() {
  const navigate = useNavigate();
  const { user, logout } = useAuth();
  const { theme, setTheme } = useTheme();
  const { workspaces, activeWorkspace, setActiveWorkspace } = useWorkspace();
  const { notifications, unreadCount, markAllRead, clearNotifications } = useToast();
  const [searchValue, setSearchValue] = useState('');
  const [notifOpen, setNotifOpen] = useState(false);
  const notifRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!notifOpen) return;
    const handleClickOutside = (e: MouseEvent) => {
      if (notifRef.current && !notifRef.current.contains(e.target as Node)) {
        setNotifOpen(false);
      }
    };
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setNotifOpen(false);
    };
    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [notifOpen]);

  const cycleTheme = () => {
    const idx = themeOrder.indexOf(theme);
    setTheme(themeOrder[(idx + 1) % themeOrder.length]);
  };

  const userMenuItems = [
    { label: 'Profile',  icon: <User className="h-4 w-4" />,     onClick: () => navigate(ROUTES.SETTINGS) },
    { label: 'Settings', icon: <Settings className="h-4 w-4" />, onClick: () => navigate(ROUTES.SETTINGS) },
    { label: '', divider: true },
    { label: 'Logout',   icon: <LogOut className="h-4 w-4" />,   onClick: logout, danger: true },
  ];

  const workspaceItems = workspaces.map(ws => ({
    label: ws.name,
    onClick: () => setActiveWorkspace(ws),
  }));

  return (
    <header className="flex items-center h-16 px-6 border-b border-light-border dark:border-dark-border bg-light-sidebar dark:bg-dark-sidebar shrink-0 gap-4">
      {/* Search */}
      <div className="flex-1 max-w-sm relative">
        <Search className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-light-muted dark:text-dark-muted" />
        <input
          type="text"
          placeholder="Search..."
          value={searchValue}
          onChange={e => setSearchValue(e.target.value)}
          onKeyDown={e => {
            if (e.key === 'Enter' && searchValue.trim()) {
              navigate(`${ROUTES.SEARCH}?q=${encodeURIComponent(searchValue.trim())}`);
              setSearchValue('');
            }
          }}
          className={cn(
            'w-full h-9 rounded-lg border border-light-border dark:border-dark-border',
            'bg-light-elevated dark:bg-dark-elevated text-light-text dark:text-dark-text',
            'placeholder:text-light-muted dark:placeholder:text-dark-muted text-sm pl-9 pr-3',
            'focus:outline-none focus:ring-2 focus:ring-primary focus:border-transparent'
          )}
        />
      </div>

      <div className="flex items-center gap-2 ml-auto">
        {/* Workspace switcher */}
        {workspaces.length > 0 && (
          <Dropdown
            trigger={
              <button className={cn(
                'flex items-center gap-2 rounded-lg px-3 h-9 text-sm font-medium',
                'border border-light-border dark:border-dark-border',
                'bg-light-elevated dark:bg-dark-elevated text-light-text dark:text-dark-text',
                'hover:bg-light-card dark:hover:bg-dark-card transition-colors'
              )}>
                <span className="max-w-[120px] truncate">{activeWorkspace?.name ?? 'Workspace'}</span>
                <ChevronDown className="h-3.5 w-3.5 shrink-0 text-light-muted dark:text-dark-muted" />
              </button>
            }
            items={workspaceItems}
            align="right"
          />
        )}

        {/* Notification bell */}
        <div className="relative" ref={notifRef}>
          <button
            type="button"
            onClick={() => setNotifOpen((prev) => !prev)}
            aria-label="Notifications"
            aria-expanded={notifOpen}
            className={cn(
              'relative flex h-9 w-9 items-center justify-center rounded-lg',
              'text-light-muted dark:text-dark-muted hover:bg-light-elevated dark:hover:bg-dark-elevated',
              'hover:text-light-text dark:hover:text-dark-text transition-colors',
              notifOpen && 'bg-light-elevated dark:bg-dark-elevated text-light-text dark:text-dark-text'
            )}
          >
            <Bell className="h-4 w-4" />
            {unreadCount > 0 && (
              <span className="absolute top-1 right-1 min-w-[16px] h-4 px-1 rounded-full bg-primary text-[10px] font-bold text-white flex items-center justify-center leading-none">
                {unreadCount > 9 ? '9+' : unreadCount}
              </span>
            )}
          </button>

          {notifOpen && (
            <div className="absolute right-0 mt-2 w-80 sm:w-96 rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-xl z-50 overflow-hidden">
              <div className="flex items-center justify-between px-4 py-3 border-b border-light-border dark:border-dark-border">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-light-text dark:text-dark-text">
                    Notifications
                  </span>
                  {unreadCount > 0 && (
                    <span className="text-[11px] font-semibold px-1.5 py-0.5 rounded-full bg-primary/15 text-primary">
                      {unreadCount} new
                    </span>
                  )}
                </div>
                <div className="flex items-center gap-2">
                  {unreadCount > 0 && (
                    <button
                      type="button"
                      onClick={markAllRead}
                      className="inline-flex items-center gap-1 text-xs text-primary hover:underline"
                    >
                      <CheckCheck className="h-3.5 w-3.5" />
                      Mark read
                    </button>
                  )}
                  {notifications.length > 0 && (
                    <button
                      type="button"
                      onClick={clearNotifications}
                      className="inline-flex items-center gap-1 text-xs text-light-muted dark:text-dark-muted hover:text-error"
                      title="Clear all notifications"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                      Clear
                    </button>
                  )}
                </div>
              </div>

              <div className="max-h-80 overflow-y-auto divide-y divide-light-border dark:divide-dark-border">
                {notifications.length === 0 ? (
                  <div className="py-10 px-4 text-center">
                    <Bell className="h-7 w-7 mx-auto mb-2 text-light-muted/60 dark:text-dark-muted/60" />
                    <p className="text-xs font-medium text-light-text dark:text-dark-text">
                      You're all caught up
                    </p>
                    <p className="text-[11px] text-light-muted dark:text-dark-muted mt-0.5">
                      Recent uploads, team invites, and system alerts appear here.
                    </p>
                  </div>
                ) : (
                  notifications.map((n) => {
                    const isSuccess = n.variant === 'success';
                    return (
                      <div
                        key={n.id}
                        className={cn(
                          'px-4 py-3 flex items-start gap-3 transition-colors',
                          !n.read && 'bg-primary/[0.04] dark:bg-primary/[0.07]'
                        )}
                      >
                        <span
                          className={cn(
                            'mt-0.5 h-6 w-6 rounded-full flex items-center justify-center shrink-0',
                            isSuccess
                              ? 'bg-emerald-500/15 text-emerald-500'
                              : 'bg-red-500/15 text-red-500'
                          )}
                        >
                          {isSuccess ? (
                            <Check className="h-3.5 w-3.5" />
                          ) : (
                            <AlertCircle className="h-3.5 w-3.5" />
                          )}
                        </span>
                        <div className="flex-1 min-w-0">
                          <div className="flex items-center justify-between gap-2">
                            <p className="text-xs font-semibold text-light-text dark:text-dark-text truncate">
                              {n.title}
                            </p>
                            <span className="text-[10px] text-light-muted dark:text-dark-muted shrink-0">
                              {formatRelativeTime(n.createdAt)}
                            </span>
                          </div>
                          {n.description && (
                            <p className="text-[11px] text-light-muted dark:text-dark-muted mt-0.5 leading-snug">
                              {n.description}
                            </p>
                          )}
                        </div>
                        {!n.read && (
                          <span className="mt-2 h-2 w-2 rounded-full bg-primary shrink-0" />
                        )}
                      </div>
                    );
                  })
                )}
              </div>
            </div>
          )}
        </div>

        {/* Theme toggle */}
        <button
          onClick={cycleTheme}
          title={`Theme: ${theme}`}
          className={cn(
            'flex h-9 w-9 items-center justify-center rounded-lg',
            'text-light-muted dark:text-dark-muted hover:bg-light-elevated dark:hover:bg-dark-elevated',
            'hover:text-light-text dark:hover:text-dark-text transition-colors'
          )}
        >
          {themeIcons[theme]}
        </button>

        {/* User avatar + dropdown */}
        <Dropdown
          trigger={
            <button className="flex items-center gap-2 rounded-lg p-1 hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors">
              <Avatar name={user?.fullName} size="sm" />
            </button>
          }
          items={userMenuItems}
          align="right"
        />
      </div>
    </header>
  );
}
