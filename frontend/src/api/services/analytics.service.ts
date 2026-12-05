import apiClient from '@/api/client';

export interface RecentDocument {
  id: string;
  fileName: string;
  status: string;
  createdAt: string;
}

export interface RecentConversation {
  id: string;
  title: string;
  updatedAt: string;
}

export interface DashboardStats {
  totalDocuments: number;
  totalKnowledgeBases: number;
  totalQueries: number;
  storageUsedBytes: number;
  recentDocuments: RecentDocument[];
  recentConversations: RecentConversation[];
}

export interface OverviewStats {
  totalDocuments: number;
  indexedDocuments: number;
  processingDocuments: number;
  failedDocuments: number;
  totalKnowledgeBases: number;
  totalConversations: number;
  totalChatMessages: number;
  totalSearches: number;
  totalStorageUsedBytes: number;
  activeMembers: number;
  recentDocuments: RecentDocument[];
  recentConversations: RecentConversation[];
}

export interface AnalyticsData {
  queryVolume: Array<{ date: string; count: number }>;
  documentProcessing: Array<{ date: string; indexed: number; failed: number }>;
  storageGrowth: Array<{ date: string; bytes: number }>;
}

export interface NamedCount {
  name: string;
  count: number;
}

export interface TimeSeriesPoint {
  date: string;
  count: number;
}

export interface PagedResult<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
}

export interface DocumentAnalytics {
  totalUploaded: number;
  failedCount: number;
  statusDistribution: NamedCount[];
  typeDistribution: NamedCount[];
  uploadsOverTime: TimeSeriesPoint[];
  storageOverTime: Array<{ date: string; bytes: number }>;
  recentDocuments: PagedResult<{
    id: string;
    fileName: string;
    fileType: string;
    fileSize: number;
    status: string;
    knowledgeBaseName: string;
    createdAt: string;
  }>;
}

export interface AiUsageAnalytics {
  totalChatRequests: number;
  totalSearchRequests: number;
  successfulRequests: number;
  failedRequests: number;
  quotaExceededRequests: number;
  averageLatencyMs: number | null;
  requestsOverTime: Array<{
    date: string;
    chatCount: number;
    searchCount: number;
    failedCount: number;
  }>;
}

export interface ConversationAnalytics {
  totalConversations: number;
  totalMessages: number;
  averageMessagesPerConversation: number;
  conversationsOverTime: TimeSeriesPoint[];
  mostActiveKnowledgeBases: Array<{
    knowledgeBaseId: string;
    knowledgeBaseName: string;
    conversationCount: number;
    messageCount: number;
  }>;
  recentConversations: PagedResult<RecentConversation>;
}

export interface SearchAnalytics {
  totalSearches: number;
  noResultSearches: number;
  averageResultCount: number | null;
  averageLatencyMs: number | null;
  searchesOverTime: TimeSeriesPoint[];
  topKnowledgeBases: Array<{
    knowledgeBaseId: string;
    knowledgeBaseName: string;
    searchCount: number;
  }>;
}

export interface TeamAnalytics {
  totalMembers: number;
  activeMembers: number;
  pendingInvitations: number;
  roleDistribution: NamedCount[];
  memberActivity: PagedResult<{
    userId: string;
    fullName: string;
    email: string;
    roleName: string;
    status: string;
    lastLoginAt: string | null;
    actionCount: number;
  }>;
}

export interface AnalyticsFilterParams {
  period?: string;
  workspaceId?: string;
  knowledgeBaseId?: string;
  page?: number;
  size?: number;
}

export const analyticsService = {
  getDashboardStats: () => apiClient.get<{ data: DashboardStats }>('/analytics/dashboard'),
  getAnalytics: (period?: string) =>
    apiClient.get<{ data: AnalyticsData }>('/analytics', { params: { period } }),
  getOverview: (params?: { workspaceId?: string; knowledgeBaseId?: string }) =>
    apiClient.get<{ data: OverviewStats }>('/analytics/overview', { params }),
  getDocuments: (params?: AnalyticsFilterParams) =>
    apiClient.get<{ data: DocumentAnalytics }>('/analytics/documents', { params }),
  getAiUsage: (params?: AnalyticsFilterParams) =>
    apiClient.get<{ data: AiUsageAnalytics }>('/analytics/ai-usage', { params }),
  getConversations: (params?: AnalyticsFilterParams) =>
    apiClient.get<{ data: ConversationAnalytics }>('/analytics/conversations', { params }),
  getSearch: (params?: AnalyticsFilterParams) =>
    apiClient.get<{ data: SearchAnalytics }>('/analytics/search', { params }),
  getTeam: (params?: { page?: number; size?: number }) =>
    apiClient.get<{ data: TeamAnalytics }>('/analytics/team', { params }),
};
