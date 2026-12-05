import apiClient from '@/api/client';
import type { Workspace } from '@/api/types/workspace';

export const workspaceService = {
  list: () => apiClient.get<{ data: Workspace[] }>('/workspaces'),
  create: (name: string, description?: string) =>
    apiClient.post<{ data: Workspace }>('/workspaces', { name, description }),
  update: (id: string, data: Partial<Workspace>) =>
    apiClient.put<{ data: Workspace }>(`/workspaces/${id}`, data),
  getById: (id: string) => apiClient.get<{ data: Workspace }>(`/workspaces/${id}`),
  delete: (id: string) => apiClient.delete(`/workspaces/${id}`),
};
