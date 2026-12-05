import apiClient from '@/api/client';

export interface BillingPlan {
  planName: 'FREE' | 'PRO' | 'ENTERPRISE';
  documentsUsed: number;
  documentsLimit: number;
  storageUsedBytes: number;
  storageLimitBytes: number;
  queriesUsed: number;
  queriesLimit: number;
}

export interface BillingHistoryItem {
  id: string;
  date: string;
  description: string;
  amount: number;
  status: 'PAID' | 'PENDING' | 'FAILED';
}

export const billingService = {
  getPlan: () => apiClient.get<{ data: BillingPlan }>('/billing/plan'),
  getHistory: () => apiClient.get<{ data: BillingHistoryItem[] }>('/billing/history'),
};
