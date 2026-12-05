import { useState, useEffect, useCallback } from 'react';
import {
  ResponsiveContainer,
  LineChart,
  Line,
  BarChart,
  Bar,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip as RechartsTooltip,
} from 'recharts';
import {
  BarChart2,
  TrendingUp,
  HardDrive,
  FileCheck2,
  RefreshCw,
  MessageSquare,
  Search,
  Users,
  AlertTriangle,
} from 'lucide-react';
import {
  analyticsService,
  type DocumentAnalytics,
  type AiUsageAnalytics,
  type ConversationAnalytics,
  type SearchAnalytics,
  type TeamAnalytics,
} from '@/api/services/analytics.service';
import { knowledgeBaseService, type KnowledgeBase } from '@/api/services/knowledgeBase.service';
import { workspaceService } from '@/api/services/workspace.service';
import type { Workspace } from '@/api/types/workspace';
import { Button } from '@/components/ui/Button';
import { Skeleton } from '@/components/ui/Skeleton';
import { EmptyState } from '@/components/ui/EmptyState';
import { formatBytes } from '@/utils/format';

type PeriodFilter = '7d' | '30d' | '90d' | 'all';

const TOOLTIP_STYLE = {
  backgroundColor: '#151E32',
  borderColor: '#29344B',
  borderRadius: '12px',
  color: '#F1F5F9',
  fontSize: '12px',
};

export default function AnalyticsPage() {
  const [period, setPeriod] = useState<PeriodFilter>('30d');
  const [workspaceId, setWorkspaceId] = useState<string>('');
  const [knowledgeBaseId, setKnowledgeBaseId] = useState<string>('');
  const [workspaces, setWorkspaces] = useState<Workspace[]>([]);
  const [kbs, setKbs] = useState<KnowledgeBase[]>([]);

  const [docs, setDocs] = useState<DocumentAnalytics | null>(null);
  const [aiUsage, setAiUsage] = useState<AiUsageAnalytics | null>(null);
  const [conversations, setConversations] = useState<ConversationAnalytics | null>(null);
  const [searchStats, setSearchStats] = useState<SearchAnalytics | null>(null);
  const [team, setTeam] = useState<TeamAnalytics | null>(null);
  const [teamForbidden, setTeamForbidden] = useState(false);

  const [docPage, setDocPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    workspaceService
      .list()
      .then((res) => setWorkspaces(res.data.data || []))
      .catch(() => {});
    knowledgeBaseService
      .list()
      .then((res) => setKbs(res.data.data || []))
      .catch(() => {});
  }, []);

  const fetchAll = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const params = {
        period,
        workspaceId: workspaceId || undefined,
        knowledgeBaseId: knowledgeBaseId || undefined,
      };

      const [docsRes, aiRes, convRes, searchRes] = await Promise.all([
        analyticsService.getDocuments({ ...params, page: docPage, size: 5 }),
        analyticsService.getAiUsage(params),
        analyticsService.getConversations({ ...params, page: 0, size: 5 }),
        analyticsService.getSearch(params),
      ]);

      setDocs(docsRes.data.data);
      setAiUsage(aiRes.data.data);
      setConversations(convRes.data.data);
      setSearchStats(searchRes.data.data);

      try {
        const teamRes = await analyticsService.getTeam({ page: 0, size: 10 });
        setTeam(teamRes.data.data);
        setTeamForbidden(false);
      } catch {
        setTeam(null);
        setTeamForbidden(true);
      }
    } catch {
      setError('Unable to load analytics data from server.');
    } finally {
      setLoading(false);
    }
  }, [period, workspaceId, knowledgeBaseId, docPage]);

  useEffect(() => {
    void fetchAll();
  }, [fetchAll]);

  return (
    <div className="space-y-8">
      {/* Header & Filters */}
      <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-light-text dark:text-dark-text">
            Analytics &amp; Usage Intelligence
          </h1>
          <p className="text-sm text-light-muted dark:text-dark-muted mt-1">
            Database-backed insights across documents, AI usage, search, and conversations
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            aria-label="Filter by workspace"
            value={workspaceId}
            onChange={(e) => {
              setWorkspaceId(e.target.value);
              setDocPage(0);
            }}
            className="rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-3 py-1.5 text-xs text-light-text dark:text-dark-text focus:outline-none"
          >
            <option value="">All Workspaces</option>
            {workspaces.map((ws) => (
              <option key={ws.id} value={ws.id}>
                {ws.name}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by knowledge base"
            value={knowledgeBaseId}
            onChange={(e) => {
              setKnowledgeBaseId(e.target.value);
              setDocPage(0);
            }}
            className="rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-3 py-1.5 text-xs text-light-text dark:text-dark-text focus:outline-none"
          >
            <option value="">All Knowledge Bases</option>
            {kbs.map((kb) => (
              <option key={kb.id} value={kb.id}>
                {kb.name}
              </option>
            ))}
          </select>

          {(['7d', '30d', '90d', 'all'] as const).map((p) => (
            <Button
              key={p}
              variant={period === p ? 'primary' : 'outline'}
              size="sm"
              onClick={() => {
                setPeriod(p);
                setDocPage(0);
              }}
              className="text-xs"
            >
              {p === 'all' ? 'ALL' : p.toUpperCase()}
            </Button>
          ))}
          <Button onClick={() => void fetchAll()} variant="outline" size="sm" title="Refresh">
            <RefreshCw className="h-3.5 w-3.5" />
          </Button>
        </div>
      </div>

      {loading ? (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <Skeleton className="h-24 w-full rounded-xl" />
            <Skeleton className="h-24 w-full rounded-xl" />
            <Skeleton className="h-24 w-full rounded-xl" />
            <Skeleton className="h-24 w-full rounded-xl" />
          </div>
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <Skeleton className="h-80 w-full rounded-2xl" />
            <Skeleton className="h-80 w-full rounded-2xl" />
          </div>
        </div>
      ) : error || !docs || !aiUsage || !conversations || !searchStats ? (
        <EmptyState
          icon={<BarChart2 className="h-8 w-8 text-primary" />}
          title="No Analytics Data Available"
          description={error || 'Upload documents and run searches or chats to generate usage metrics.'}
          action={{ label: 'Try Again', onClick: () => void fetchAll() }}
        />
      ) : (
        <div className="space-y-6">
          {/* AI Usage KPI Row */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
            <MetricTile
              label="AI Chat Requests"
              value={aiUsage.totalChatRequests.toLocaleString()}
              icon={<MessageSquare className="h-4 w-4 text-indigo-400" />}
            />
            <MetricTile
              label="Semantic Searches"
              value={searchStats.totalSearches.toLocaleString()}
              icon={<Search className="h-4 w-4 text-cyan-400" />}
            />
            <MetricTile
              label="Successful Requests"
              value={aiUsage.successfulRequests.toLocaleString()}
              icon={<TrendingUp className="h-4 w-4 text-emerald-400" />}
            />
            <MetricTile
              label="Failed / Quota (429)"
              value={`${aiUsage.failedRequests} / ${aiUsage.quotaExceededRequests}`}
              icon={<AlertTriangle className="h-4 w-4 text-amber-400" />}
            />
            <MetricTile
              label="Avg Latency"
              value={aiUsage.averageLatencyMs != null ? `${Math.round(aiUsage.averageLatencyMs)} ms` : '—'}
              icon={<BarChart2 className="h-4 w-4 text-violet-400" />}
            />
          </div>

          {/* Row 1: AI Requests Over Time + Document Status/Type Breakdown */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <ChartCard
              title="AI Chat & Search Activity"
              subtitle="Application requests over time (chat, search, failed)"
              icon={<TrendingUp className="h-4 w-4 text-primary" />}
            >
              {aiUsage.requestsOverTime.length === 0 ? (
                <NoChartData message="No AI chat or search activity recorded in this period." />
              ) : (
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={aiUsage.requestsOverTime}>
                    <CartesianGrid strokeDasharray="3 3" opacity={0.15} />
                    <XAxis dataKey="date" stroke="#888888" fontSize={11} tickLine={false} />
                    <YAxis stroke="#888888" fontSize={11} tickLine={false} allowDecimals={false} />
                    <RechartsTooltip contentStyle={TOOLTIP_STYLE} />
                    <Line type="monotone" dataKey="chatCount" name="Chat" stroke="#635BDB" strokeWidth={2.5} dot={{ r: 3 }} />
                    <Line type="monotone" dataKey="searchCount" name="Search" stroke="#06B6D4" strokeWidth={2} dot={{ r: 3 }} />
                    <Line type="monotone" dataKey="failedCount" name="Failed" stroke="#EF4444" strokeWidth={2} dot={{ r: 2 }} />
                  </LineChart>
                </ResponsiveContainer>
              )}
            </ChartCard>

            <ChartCard
              title="Document Status Distribution"
              subtitle={`${docs.totalUploaded} uploaded • ${docs.failedCount} failed`}
              icon={<FileCheck2 className="h-4 w-4 text-emerald-400" />}
            >
              {docs.statusDistribution.length === 0 ? (
                <NoChartData message="No documents uploaded in this scope." />
              ) : (
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={docs.statusDistribution}>
                    <CartesianGrid strokeDasharray="3 3" opacity={0.15} />
                    <XAxis dataKey="name" stroke="#888888" fontSize={11} tickLine={false} />
                    <YAxis stroke="#888888" fontSize={11} tickLine={false} allowDecimals={false} />
                    <RechartsTooltip contentStyle={TOOLTIP_STYLE} />
                    <Bar dataKey="count" name="Documents" fill="#635BDB" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              )}
            </ChartCard>
          </div>

          {/* Row 2: Storage Over Time + Conversations Over Time */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <ChartCard
              title="Storage Usage Over Time"
              subtitle="Uploaded document bytes by day"
              icon={<HardDrive className="h-4 w-4 text-violet-400" />}
            >
              {docs.storageOverTime.length === 0 ? (
                <NoChartData message="No storage records in this period." />
              ) : (
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={docs.storageOverTime}>
                    <defs>
                      <linearGradient id="storageGrad" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#8B5CF6" stopOpacity={0.4} />
                        <stop offset="95%" stopColor="#8B5CF6" stopOpacity={0} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" opacity={0.15} />
                    <XAxis dataKey="date" stroke="#888888" fontSize={11} tickLine={false} />
                    <YAxis stroke="#888888" fontSize={11} tickLine={false} tickFormatter={(v) => formatBytes(v)} />
                    <RechartsTooltip contentStyle={TOOLTIP_STYLE} />
                    <Area type="monotone" dataKey="bytes" name="Bytes" stroke="#8B5CF6" strokeWidth={2} fill="url(#storageGrad)" />
                  </AreaChart>
                </ResponsiveContainer>
              )}
            </ChartCard>

            <ChartCard
              title="Conversations Created"
              subtitle={`${conversations.totalConversations} active • Avg ${conversations.averageMessagesPerConversation} msgs/chat`}
              icon={<MessageSquare className="h-4 w-4 text-cyan-400" />}
            >
              {conversations.conversationsOverTime.length === 0 ? (
                <NoChartData message="No active conversations in this period." />
              ) : (
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={conversations.conversationsOverTime}>
                    <CartesianGrid strokeDasharray="3 3" opacity={0.15} />
                    <XAxis dataKey="date" stroke="#888888" fontSize={11} tickLine={false} />
                    <YAxis stroke="#888888" fontSize={11} tickLine={false} allowDecimals={false} />
                    <RechartsTooltip contentStyle={TOOLTIP_STYLE} />
                    <Bar dataKey="count" name="Conversations" fill="#06B6D4" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              )}
            </ChartCard>
          </div>

          {/* Row 3: Search Insights & Document Types */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="p-6 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-sm space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-light-text dark:text-dark-text">
                  Search Intelligence
                </h3>
                <span className="text-xs text-light-muted dark:text-dark-muted">
                  No-result searches: {searchStats.noResultSearches}
                </span>
              </div>
              <div className="grid grid-cols-2 gap-3 text-xs">
                <div className="rounded-xl border border-light-border dark:border-dark-border p-3">
                  <p className="text-light-muted dark:text-dark-muted">Avg Results / Search</p>
                  <p className="text-lg font-bold text-light-text dark:text-dark-text mt-1">
                    {searchStats.averageResultCount != null ? searchStats.averageResultCount.toFixed(1) : '—'}
                  </p>
                </div>
                <div className="rounded-xl border border-light-border dark:border-dark-border p-3">
                  <p className="text-light-muted dark:text-dark-muted">Avg Search Latency</p>
                  <p className="text-lg font-bold text-light-text dark:text-dark-text mt-1">
                    {searchStats.averageLatencyMs != null ? `${Math.round(searchStats.averageLatencyMs)} ms` : '—'}
                  </p>
                </div>
              </div>
              {searchStats.topKnowledgeBases.length > 0 && (
                <div className="space-y-2">
                  <p className="text-xs font-semibold text-light-muted dark:text-dark-muted">
                    Most Searched Knowledge Bases
                  </p>
                  {searchStats.topKnowledgeBases.map((kb) => (
                    <div key={kb.knowledgeBaseId} className="flex items-center justify-between text-xs py-1">
                      <span className="text-light-text dark:text-dark-text truncate">{kb.knowledgeBaseName}</span>
                      <span className="font-semibold text-primary">{kb.searchCount} searches</span>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="p-6 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-sm space-y-4">
              <h3 className="text-sm font-bold text-light-text dark:text-dark-text">
                Document Types &amp; Active Knowledge Bases
              </h3>
              {docs.typeDistribution.length === 0 ? (
                <p className="text-xs text-light-muted dark:text-dark-muted">No document types recorded yet.</p>
              ) : (
                <div className="flex flex-wrap gap-2">
                  {docs.typeDistribution.map((t) => (
                    <span
                      key={t.name}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-light-border dark:border-dark-border px-3 py-1.5 text-xs"
                    >
                      <span className="font-semibold text-light-text dark:text-dark-text">{t.name}</span>
                      <span className="text-light-muted dark:text-dark-muted">{t.count}</span>
                    </span>
                  ))}
                </div>
              )}
              {conversations.mostActiveKnowledgeBases.length > 0 && (
                <div className="space-y-2 pt-2">
                  <p className="text-xs font-semibold text-light-muted dark:text-dark-muted">
                    Most Active Knowledge Bases in Chat
                  </p>
                  {conversations.mostActiveKnowledgeBases.map((kb) => (
                    <div key={kb.knowledgeBaseId} className="flex items-center justify-between text-xs py-1">
                      <span className="text-light-text dark:text-dark-text truncate">{kb.knowledgeBaseName}</span>
                      <span className="text-light-muted dark:text-dark-muted">
                        {kb.conversationCount} chats • {kb.messageCount} msgs
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* Paginated Recent Document Activity */}
          <div className="rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-sm overflow-hidden">
            <div className="px-6 py-4 border-b border-light-border dark:border-dark-border flex items-center justify-between">
              <h3 className="text-sm font-bold text-light-text dark:text-dark-text">
                Recent Document Activity
              </h3>
              <div className="flex items-center gap-2 text-xs">
                <Button
                  size="sm"
                  variant="outline"
                  disabled={!docs.recentDocuments.hasPrevious}
                  onClick={() => setDocPage((p) => Math.max(0, p - 1))}
                >
                  Prev
                </Button>
                <span className="text-light-muted dark:text-dark-muted">
                  Page {docs.recentDocuments.page + 1} / {Math.max(1, docs.recentDocuments.totalPages)}
                </span>
                <Button
                  size="sm"
                  variant="outline"
                  disabled={!docs.recentDocuments.hasNext}
                  onClick={() => setDocPage((p) => p + 1)}
                >
                  Next
                </Button>
              </div>
            </div>
            {docs.recentDocuments.items.length === 0 ? (
              <p className="p-6 text-xs text-light-muted dark:text-dark-muted">No recent documents.</p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-xs">
                  <thead>
                    <tr className="border-b border-light-border dark:border-dark-border text-light-muted dark:text-dark-muted">
                      <th className="px-6 py-3 text-left font-medium">Document</th>
                      <th className="px-6 py-3 text-left font-medium">Knowledge Base</th>
                      <th className="px-6 py-3 text-left font-medium">Size</th>
                      <th className="px-6 py-3 text-left font-medium">Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {docs.recentDocuments.items.map((item) => (
                      <tr key={item.id} className="border-b border-light-border dark:border-dark-border last:border-0">
                        <td className="px-6 py-3 font-medium text-light-text dark:text-dark-text">{item.fileName}</td>
                        <td className="px-6 py-3 text-light-muted dark:text-dark-muted">{item.knowledgeBaseName}</td>
                        <td className="px-6 py-3 text-light-muted dark:text-dark-muted">{formatBytes(item.fileSize)}</td>
                        <td className="px-6 py-3 font-semibold text-primary">{item.status}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Team Analytics (Admin-only when tenant org active) */}
          {!teamForbidden && team && team.totalMembers > 0 && (
            <div className="p-6 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-sm space-y-4">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Users className="h-4 w-4 text-primary" />
                  <h3 className="text-sm font-bold text-light-text dark:text-dark-text">
                    Team Analytics
                  </h3>
                </div>
                <span className="text-xs text-light-muted dark:text-dark-muted">
                  {team.activeMembers} active / {team.totalMembers} total • {team.pendingInvitations} pending
                </span>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-xs">
                  <thead>
                    <tr className="border-b border-light-border dark:border-dark-border text-light-muted dark:text-dark-muted">
                      <th className="py-2 text-left font-medium">Member</th>
                      <th className="py-2 text-left font-medium">Role</th>
                      <th className="py-2 text-left font-medium">Status</th>
                      <th className="py-2 text-right font-medium">Recorded Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {team.memberActivity.items.map((m) => (
                      <tr key={m.userId} className="border-b border-light-border dark:border-dark-border last:border-0">
                        <td className="py-2 font-medium text-light-text dark:text-dark-text">
                          {m.fullName} <span className="text-light-muted dark:text-dark-muted">({m.email})</span>
                        </td>
                        <td className="py-2 text-light-muted dark:text-dark-muted">{m.roleName}</td>
                        <td className="py-2 text-light-muted dark:text-dark-muted">{m.status}</td>
                        <td className="py-2 text-right font-semibold text-primary">{m.actionCount}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

function MetricTile({ label, value, icon }: { label: string; value: string; icon: React.ReactNode }) {
  return (
    <div className="rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-4 shadow-sm transition-all duration-200 hover:-translate-y-0.5 hover:border-indigo-500/50 hover:shadow-[0_6px_20px_-6px_rgba(99,102,241,0.35)]">
      <div className="flex items-center justify-between">
        <span className="text-xs text-light-muted dark:text-dark-muted">{label}</span>
        {icon}
      </div>
      <p className="mt-2 text-xl font-bold text-light-text dark:text-dark-text">{value}</p>
    </div>
  );
}

function ChartCard({
  title,
  subtitle,
  icon,
  children,
}: {
  title: string;
  subtitle: string;
  icon: React.ReactNode;
  children: React.ReactNode;
}) {
  return (
    <div className="p-6 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-sm transition-all duration-200 hover:-translate-y-0.5 hover:border-indigo-500/50 hover:shadow-[0_6px_20px_-6px_rgba(99,102,241,0.35)]">
      <div className="flex items-center gap-2.5 mb-5">
        <div className="p-2 rounded-lg bg-light-elevated dark:bg-dark-elevated">{icon}</div>
        <div>
          <h3 className="text-sm font-bold text-light-text dark:text-dark-text">{title}</h3>
          <span className="text-xs text-light-muted dark:text-dark-muted">{subtitle}</span>
        </div>
      </div>
      <div className="h-64 w-full">{children}</div>
    </div>
  );
}

function NoChartData({ message }: { message: string }) {
  return (
    <div className="h-full flex items-center justify-center text-xs text-light-muted dark:text-dark-muted text-center px-4">
      {message}
    </div>
  );
}
