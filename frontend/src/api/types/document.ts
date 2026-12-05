export type DocumentStatus = 'PENDING' | 'PROCESSING' | 'INDEXED' | 'FAILED';

export interface Document {
  id: string;
  workspaceId: string;
  knowledgeBaseId: string;
  fileName: string;
  fileType: string;
  fileSizeBytes: number;
  status: DocumentStatus;
  chunkCount: number;
  errorMessage?: string;
  createdAt: string;
  updatedAt: string;
}

export interface KnowledgeBase {
  id: string;
  workspaceId: string;
  name: string;
  description?: string;
  documentCount: number;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}
