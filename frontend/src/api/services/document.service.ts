import apiClient from '@/api/client';

export type DocumentStatus =
  | 'UPLOADING'
  | 'UPLOADED'
  | 'PROCESSING'
  | 'PROCESSED'
  | 'INDEXED'
  | 'FAILED'
  | 'PENDING';

export interface Document {
  id: string;
  fileName: string;
  originalFilename?: string;
  fileType: string;
  fileExtension?: string;
  fileSize: number;
  status: DocumentStatus;
  chunkCount: number;
  totalChunks?: number;
  totalPages?: number;
  errorMessage?: string;
  knowledgeBaseId: string;
  createdAt: string;
  updatedAt: string;
  processedAt?: string;
}

export interface DocumentStatusResponse {
  documentId: string;
  status: DocumentStatus;
  chunkCount: number;
  retryCount: number;
  failureReason?: string;
  createdAt: string;
  updatedAt: string;
  processedAt?: string;
}

export interface PagedDocuments {
  items: Document[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
}

export const documentService = {
  list: (params?: { knowledgeBaseId?: string; status?: string; search?: string; page?: number; size?: number }) =>
    apiClient.get<{ data: PagedDocuments | Document[] }>('/documents', { params }),
  upload: (file: File, knowledgeBaseId: string, onProgress?: (p: number) => void) => {
    const form = new FormData();
    form.append('file', file);
    form.append('knowledgeBaseId', knowledgeBaseId);
    return apiClient.post<{ data: Document }>('/documents/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: e => {
        if (onProgress && e.total) onProgress(Math.round((e.loaded * 100) / e.total));
      },
    });
  },
  getStatus: (id: string) => apiClient.get<{ data: DocumentStatusResponse }>(`/documents/${id}/status`),
  retry: (id: string) => apiClient.post<{ data: Document }>(`/documents/${id}/retry`),
  download: (id: string) => apiClient.get<Blob>(`/documents/${id}/download`, { responseType: 'blob' }),
  delete: (id: string) => apiClient.delete(`/documents/${id}`),
  getById: (id: string) => apiClient.get<{ data: Document }>(`/documents/${id}`),
};
