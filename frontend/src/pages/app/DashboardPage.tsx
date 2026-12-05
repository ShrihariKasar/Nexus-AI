import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  FileText,
  FileCheck2,
  Loader2,
  AlertTriangle,
  Database,
  MessageSquare,
  MessagesSquare,
  Search,
  HardDrive,
  Users,
  Upload,
  Plus,
  AlertCircle,
} from 'lucide-react';
import type { OverviewStats } from '@/api/services/analytics.service';
import { analyticsService } from '@/api/services/analytics.service';
import { DashboardLoader } from '@/components/ui/loaders';
import { EmptyState } from '@/components/ui/EmptyState';

function formatBytes(n: number): string {
  if (n === 0) return '0 B';
  const units = ['B', 'KB', 'MB', 'GB', 'TB'];
  const i = Math.floor(Math.log(n) / Math.log(1024));
  return `${(n / Math.pow(1024, i)).toFixed(1)} ${units[i]}`;
}

function formatDate(dateStr: string): string {
  return new Date(dateStr).toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

function StatusBadge({ status }: { status: string }) {
  const statusMap: Record<string, string> = {
    INDEXED: 'bg-success/15 text-success',
    PROCESSED: 'bg-indigo-500/15 text-indigo-400',
    PROCESSING: 'bg-yellow-500/15 text-yellow-400',
    UPLOADED: 'bg-cyan-500/15 text-cyan-400',
    FAILED: 'bg-red-500/15 text-red-400',
    PENDING: 'bg-gray-500/15 text-gray-400',
  };
  const cls = statusMap[status] ?? 'bg-gray-500/15 text-gray-400';
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${cls}`}>
      {status}
    </span>
  );
}

export default function DashboardPage() {
  const [stats, setStats] = useState<OverviewStats | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const fetchStats = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await analyticsService.getOverview();
      setStats(res.data.data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load dashboard overview');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void fetchStats();
  }, []);

  if (loading) {
    return (
      <div className="py-12 flex items-center justify-center min-h-[60vh]">
        <DashboardLoader message="Aggregating workspace documents and vector statistics…" />
      </div>
    );
  }

  if (error || !stats) {
    return (
      <div className="flex items-center justify-center min-h-[60vh]">
        <EmptyState
          icon={<AlertCircle className="h-8 w-8" />}
          title="Failed to load dashboard"
          description={error ?? 'An unexpected error occurred. Please try again.'}
          action={{ label: 'Retry', onClick: () => void fetchStats() }}
        />
      </div>
    );
  }

  const statCards = [
    {
      label: 'Total Documents',
      value: stats.totalDocuments.toLocaleString(),
      icon: <FileText className="h-5 w-5" />,
      color: 'text-indigo-400',
      bg: 'bg-indigo-500/15',
    },
    {
      label: 'Indexed Documents',
      value: stats.indexedDocuments.toLocaleString(),
      icon: <FileCheck2 className="h-5 w-5" />,
      color: 'text-emerald-400',
      bg: 'bg-emerald-500/15',
    },
    {
      label: 'Processing Documents',
      value: stats.processingDocuments.toLocaleString(),
      icon: <Loader2 className="h-5 w-5" />,
      color: 'text-amber-400',
      bg: 'bg-amber-500/15',
    },
    {
      label: 'Failed Documents',
      value: stats.failedDocuments.toLocaleString(),
      icon: <AlertTriangle className="h-5 w-5" />,
      color: 'text-red-400',
      bg: 'bg-red-500/15',
    },
    {
      label: 'Knowledge Bases',
      value: stats.totalKnowledgeBases.toLocaleString(),
      icon: <Database className="h-5 w-5" />,
      color: 'text-violet-400',
      bg: 'bg-violet-500/15',
    },
    {
      label: 'Total Conversations',
      value: stats.totalConversations.toLocaleString(),
      icon: <MessagesSquare className="h-5 w-5" />,
      color: 'text-blue-400',
      bg: 'bg-blue-500/15',
    },
    {
      label: 'Total Chat Messages',
      value: stats.totalChatMessages.toLocaleString(),
      icon: <MessageSquare className="h-5 w-5" />,
      color: 'text-cyan-400',
      bg: 'bg-cyan-500/15',
    },
    {
      label: 'Total Searches',
      value: stats.totalSearches.toLocaleString(),
      icon: <Search className="h-5 w-5" />,
      color: 'text-sky-400',
      bg: 'bg-sky-500/15',
    },
    {
      label: 'Storage Used',
      value: formatBytes(stats.totalStorageUsedBytes),
      icon: <HardDrive className="h-5 w-5" />,
      color: 'text-teal-400',
      bg: 'bg-teal-500/15',
    },
    {
      label: 'Active Members',
      value: stats.activeMembers.toLocaleString(),
      icon: <Users className="h-5 w-5" />,
      color: 'text-fuchsia-400',
      bg: 'bg-fuchsia-500/15',
    },
  ];

  return (
    <div className="p-6 space-y-6 max-w-7xl mx-auto">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold text-light-text dark:text-dark-text">Overview</h1>
        <p className="mt-1 text-sm text-light-muted dark:text-dark-muted">
          Real-time metrics across your authorized workspaces, documents, and AI usage.
        </p>
      </div>

      {/* 10 Overview Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        {statCards.map((card) => (
          <div
            key={card.label}
            className="rounded-xl p-5 bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border shadow-card transition-all duration-200 hover:-translate-y-0.5 hover:border-indigo-500/50 hover:shadow-[0_6px_20px_-6px_rgba(99,102,241,0.35)]"
          >
            <div className="flex items-start justify-between gap-2">
              <div className="min-w-0">
                <p className="text-xs font-medium text-light-muted dark:text-dark-muted truncate">
                  {card.label}
                </p>
                <p className="mt-2 text-2xl font-bold text-light-text dark:text-dark-text">
                  {card.value}
                </p>
              </div>
              <div
                className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${card.bg} ${card.color}`}
              >
                {card.icon}
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Quick Actions */}
      <div className="flex flex-wrap gap-3">
        <Link
          to="/app/documents"
          className="inline-flex items-center gap-2 rounded-lg bg-primary px-4 h-10 text-sm font-medium text-white hover:bg-primary-hover transition-colors shadow-sm"
        >
          <Upload className="h-4 w-4" />
          Upload Document
        </Link>
        <Link
          to="/app/chat"
          className="inline-flex items-center gap-2 rounded-lg bg-light-elevated dark:bg-dark-elevated border border-light-border dark:border-dark-border px-4 h-10 text-sm font-medium text-light-text dark:text-dark-text hover:bg-light-card dark:hover:bg-dark-card transition-colors"
        >
          <MessageSquare className="h-4 w-4" />
          New AI Chat
        </Link>
        <Link
          to="/app/knowledge-bases"
          className="inline-flex items-center gap-2 rounded-lg bg-light-elevated dark:bg-dark-elevated border border-light-border dark:border-dark-border px-4 h-10 text-sm font-medium text-light-text dark:text-dark-text hover:bg-light-card dark:hover:bg-dark-card transition-colors"
        >
          <Plus className="h-4 w-4" />
          New Knowledge Base
        </Link>
      </div>

      {/* Recent Documents */}
      <div className="rounded-xl bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border shadow-card overflow-hidden">
        <div className="px-6 py-4 border-b border-light-border dark:border-dark-border">
          <h2 className="text-base font-semibold text-light-text dark:text-dark-text">
            Recent Documents
          </h2>
        </div>
        {stats.recentDocuments.length === 0 ? (
          <EmptyState
            icon={<FileText className="h-6 w-6" />}
            title="No documents yet"
            description="Upload your first document to get started."
            className="py-10"
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-light-border dark:border-dark-border">
                  <th className="px-6 py-3 text-left font-medium text-light-muted dark:text-dark-muted">
                    File Name
                  </th>
                  <th className="px-6 py-3 text-left font-medium text-light-muted dark:text-dark-muted">
                    Status
                  </th>
                  <th className="px-6 py-3 text-left font-medium text-light-muted dark:text-dark-muted">
                    Created
                  </th>
                </tr>
              </thead>
              <tbody>
                {stats.recentDocuments.map((doc) => (
                  <tr
                    key={doc.id}
                    className="border-b border-light-border dark:border-dark-border last:border-0 hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                  >
                    <td className="px-6 py-3 font-medium text-light-text dark:text-dark-text">
                      {doc.fileName}
                    </td>
                    <td className="px-6 py-3">
                      <StatusBadge status={doc.status} />
                    </td>
                    <td className="px-6 py-3 text-light-muted dark:text-dark-muted">
                      {formatDate(doc.createdAt)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Recent Conversations */}
      <div className="rounded-xl bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border shadow-card overflow-hidden">
        <div className="px-6 py-4 border-b border-light-border dark:border-dark-border">
          <h2 className="text-base font-semibold text-light-text dark:text-dark-text">
            Recent Conversations
          </h2>
        </div>
        {stats.recentConversations.length === 0 ? (
          <EmptyState
            icon={<MessageSquare className="h-6 w-6" />}
            title="No conversations yet"
            description="Start a new AI chat to get answers from your documents."
            className="py-10"
          />
        ) : (
          <ul className="divide-y divide-light-border dark:divide-dark-border">
            {stats.recentConversations.map((conv) => (
              <li key={conv.id}>
                <Link
                  to="/app/chat"
                  state={{ conversationId: conv.id }}
                  className="flex items-center justify-between px-6 py-4 hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                >
                  <span className="font-medium text-light-text dark:text-dark-text truncate max-w-xs">
                    {conv.title}
                  </span>
                  <span className="text-xs text-light-muted dark:text-dark-muted shrink-0 ml-4">
                    {formatDate(conv.updatedAt)}
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
