export interface DashboardStats {
  totalDocuments: number;
  totalKnowledgeBases: number;
  totalAiQueries: number;
  storageUsedBytes: number;
  storageMaxBytes: number;
  queriesUsed: number;
  queriesMax: number;
}

export interface TimeSeriesPoint { label: string; value: number; }

export interface AnalyticsData {
  queryVolume: TimeSeriesPoint[];
  documentProcessing: TimeSeriesPoint[];
  storageGrowth: TimeSeriesPoint[];
}
