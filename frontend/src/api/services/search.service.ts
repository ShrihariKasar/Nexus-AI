import apiClient from '@/api/client';

export interface SearchResult {
  documentId: string;
  documentName: string;
  chunkId: string;
  excerpt: string;
  pageNumber?: number | null;
  similarityScore: number;
  knowledgeBaseId: string;
}

export const searchService = {
  search: (
    query: string,
    knowledgeBaseId?: string,
    topK = 5,
    similarityThreshold?: number
  ) =>
    apiClient.post<{ data: SearchResult[] }>('/search/semantic', {
      query,
      knowledgeBaseId,
      topK,
      similarityThreshold,
    }),
};
