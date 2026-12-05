import React, { createContext, useContext, useEffect, useState } from 'react';
import type { Workspace } from '@/api/types/workspace';
import apiClient, { getAccessToken } from '@/api/client';

interface WorkspaceCtx {
  workspaces: Workspace[];
  activeWorkspace: Workspace | null;
  setActiveWorkspace: (ws: Workspace) => void;
  isLoading: boolean;
  refresh: () => void;
}

const WorkspaceContext = createContext<WorkspaceCtx | null>(null);

export function WorkspaceProvider({ children }: { children: React.ReactNode }) {
  const [workspaces, setWorkspaces] = useState<Workspace[]>([]);
  const [activeWorkspace, setActive] = useState<Workspace | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const load = () => {
    if (!getAccessToken()) return;
    setIsLoading(true);
    apiClient
      .get('/workspaces')
      .then(res => {
        const ws: Workspace[] = res.data.data?.content ?? res.data.data ?? [];
        setWorkspaces(ws);
        const savedId = localStorage.getItem('nexus_active_workspace');
        const found = ws.find(w => w.id === savedId) ?? ws[0] ?? null;
        setActive(found);
        if (found) localStorage.setItem('nexus_active_workspace', found.id);
      })
      .catch(() => {})
      .finally(() => setIsLoading(false));
  };

  useEffect(() => {
    if (getAccessToken()) {
      load();
    }
  }, []);

  const setActiveWorkspace = (ws: Workspace) => {
    setActive(ws);
    localStorage.setItem('nexus_active_workspace', ws.id);
  };

  return (
    <WorkspaceContext.Provider
      value={{ workspaces, activeWorkspace, setActiveWorkspace, isLoading, refresh: load }}
    >
      {children}
    </WorkspaceContext.Provider>
  );
}

export const useWorkspace = () => {
  const ctx = useContext(WorkspaceContext);
  if (!ctx) throw new Error('useWorkspace must be used within WorkspaceProvider');
  return ctx;
};
