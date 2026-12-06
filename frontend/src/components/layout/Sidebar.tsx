import { NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard, MessageSquare, Database, FileText, Search,
  BarChart2, Users, Settings, CreditCard, LogOut,
  ChevronLeft, ChevronRight,
} from 'lucide-react';
import { cn } from '@/utils/cn';
import { useAuth } from '@/hooks/useAuth';
import { useWorkspace } from '@/hooks/useWorkspace';
import { Avatar } from '@/components/ui/Avatar';
import { Tooltip } from '@/components/ui/Tooltip';
import { ROUTES } from '@/utils/constants';

interface SidebarProps {
  collapsed: boolean;
  onCollapse: () => void;
}

const navItems = [
  { label: 'Overview',        icon: LayoutDashboard, to: ROUTES.DASHBOARD,       adminOnly: false },
  { label: 'AI Chat',         icon: MessageSquare,   to: ROUTES.CHAT,            adminOnly: false },
  { label: 'Knowledge Bases', icon: Database,        to: ROUTES.KNOWLEDGE_BASES, adminOnly: false },
  { label: 'Documents',       icon: FileText,        to: ROUTES.DOCUMENTS,       adminOnly: false },
  { label: 'Search',          icon: Search,          to: ROUTES.SEARCH,          adminOnly: false },
  { label: 'Analytics',       icon: BarChart2,       to: ROUTES.ANALYTICS,       adminOnly: false },
  { label: 'Team',            icon: Users,           to: ROUTES.TEAM,            adminOnly: true },
  { label: 'Settings',        icon: Settings,        to: ROUTES.SETTINGS,        adminOnly: false },
  { label: 'Billing',         icon: CreditCard,      to: ROUTES.BILLING,         adminOnly: true },
];

export function Sidebar({ collapsed, onCollapse }: SidebarProps) {
  const { user, logout } = useAuth();
  const { activeWorkspace } = useWorkspace();
  const navigate = useNavigate();
  const isMemberOnly = activeWorkspace?.currentUserRole === 'MEMBER';
  const visibleNavItems = navItems.filter((item) => !item.adminOnly || !isMemberOnly);

  return (
    <aside
      className={cn(
        'flex flex-col h-full bg-light-sidebar dark:bg-dark-sidebar border-r border-light-border dark:border-dark-border transition-all duration-300 shrink-0',
        collapsed ? 'w-16' : 'w-60'
      )}
    >
      {/* Logo */}
      <div className={cn('flex items-center h-16 px-4 border-b border-light-border dark:border-dark-border', collapsed ? 'justify-center' : 'gap-3')}>
        <img
          src="/logo.png"
          alt="Nexus Logo"
          className="h-8 w-8 object-contain rounded-lg shadow-glow shrink-0"
        />
        {!collapsed && (
          <span className="text-base font-bold text-light-text dark:text-dark-text tracking-tight">
            Nexus
          </span>
        )}
      </div>

      {/* Nav items */}
      <nav className="flex-1 py-4 px-2 flex flex-col gap-1 overflow-y-auto scrollbar-thin">
        {visibleNavItems.map(({ label, icon: Icon, to }) => {
          const item = (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors',
                  collapsed ? 'justify-center' : '',
                  isActive
                    ? 'bg-primary/15 text-primary'
                    : 'text-light-muted dark:text-dark-muted hover:bg-light-elevated dark:hover:bg-dark-elevated hover:text-light-text dark:hover:text-dark-text'
                )
              }
            >
              <Icon className="h-4 w-4 shrink-0" />
              {!collapsed && <span>{label}</span>}
            </NavLink>
          );
          return collapsed ? (
            <Tooltip key={to} content={label} placement="right">{item}</Tooltip>
          ) : item;
        })}
      </nav>

      {/* Bottom: user + collapse */}
      <div className="border-t border-light-border dark:border-dark-border p-3 flex flex-col gap-2">
        {/* User row */}
        <div
          className={cn(
            'flex items-center gap-2.5 rounded-lg px-2 py-2 cursor-pointer hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors',
            collapsed ? 'justify-center' : ''
          )}
          onClick={() => navigate(ROUTES.SETTINGS)}
        >
          <Avatar name={user?.fullName} size="sm" />
          {!collapsed && (
            <div className="flex-1 min-w-0">
              <p className="text-xs font-medium text-light-text dark:text-dark-text truncate">{user?.fullName}</p>
              <p className="text-xs text-light-muted dark:text-dark-muted truncate">{user?.email}</p>
            </div>
          )}
          {!collapsed && (
            <button
              onClick={e => { e.stopPropagation(); logout(); }}
              className="text-light-muted dark:text-dark-muted hover:text-error transition-colors"
              title="Logout"
            >
              <LogOut className="h-4 w-4" />
            </button>
          )}
        </div>

        {/* Collapse toggle */}
        <button
          onClick={onCollapse}
          className={cn(
            'flex items-center justify-center rounded-lg p-2 text-light-muted dark:text-dark-muted hover:bg-light-elevated dark:hover:bg-dark-elevated hover:text-light-text dark:hover:text-dark-text transition-colors',
            collapsed ? 'w-full' : 'w-full'
          )}
        >
          {collapsed ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
        </button>
      </div>
    </aside>
  );
}
