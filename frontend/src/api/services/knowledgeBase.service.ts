import apiClient from '@/api/client';

export interface KnowledgeBase {
  id: string;
  name: string;
  description?: string;
  documentCount: number;
  createdAt: string;
  updatedAt: string;
}

export const knowledgeBaseService = {
  list: () => apiClient.get<{ data: KnowledgeBase[] }>('/knowledge-bases'),
  create: (name: string, description?: string) =>
    apiClient.post<{ data: KnowledgeBase }>('/knowledge-bases', { name, description }),
  update: (id: string, data: { name?: string; description?: string }) =>
    apiClient.put<{ data: KnowledgeBase }>(`/knowledge-bases/${id}`, data),
  delete: (id: string) => apiClient.delete(`/knowledge-bases/${id}`),
  getById: (id: string) => apiClient.get<{ data: KnowledgeBase }>(`/knowledge-bases/${id}`),
};
