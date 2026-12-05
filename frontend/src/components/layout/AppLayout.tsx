import { useState, useEffect } from 'react';
import { Outlet, Navigate } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import { RadarPulseLoader } from '@/components/ui/loaders';
import { Sidebar } from './Sidebar';
import { TopNav } from './TopNav';

export default function AppLayout() {
  const { isAuthenticated, isLoading } = useAuth();
  const [collapsed, setCollapsed] = useState(() => {
    return localStorage.getItem('nexus_sidebar_collapsed') === 'true';
  });

  useEffect(() => {
    localStorage.setItem('nexus_sidebar_collapsed', String(collapsed));
  }, [collapsed]);

  if (isLoading) {
    return (
      <RadarPulseLoader
        fullScreen
        message="Connecting Nexus..."
        subMessage="Preparing your workspace"
      />
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return (
    <div className="flex h-screen overflow-hidden bg-light-bg dark:bg-dark-bg">
      <Sidebar collapsed={collapsed} onCollapse={() => setCollapsed(v => !v)} />
      <div className="flex flex-col flex-1 min-w-0">
        <TopNav />
        <main className="flex-1 overflow-y-auto scrollbar-thin p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
