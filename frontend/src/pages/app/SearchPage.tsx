import { useState, useEffect } from 'react';
import { Search, Sparkles, FileText, ArrowRight, ExternalLink } from 'lucide-react';
import { searchService, type SearchResult } from '@/api/services/search.service';
import { knowledgeBaseService, type KnowledgeBase } from '@/api/services/knowledgeBase.service';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { SearchLoader } from '@/components/ui/loaders';
import { EmptyState } from '@/components/ui/EmptyState';

export default function SearchPage() {
  const [query, setQuery] = useState('');
  const [kbs, setKbs] = useState<KnowledgeBase[]>([]);
  const [selectedKb, setSelectedKb] = useState('');
  const [topK, setTopK] = useState(5);
  const [similarityThreshold, setSimilarityThreshold] = useState<number>(0);
  const [results, setResults] = useState<SearchResult[]>([]);
  const [loading, setLoading] = useState(false);
  const [searched, setSearched] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [quotaExceeded, setQuotaExceeded] = useState(false);

  useEffect(() => {
    knowledgeBaseService
      .list()
      .then((res) => setKbs(res.data.data || []))
      .catch(() => { });
  }, []);

  const handleSearch = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!query.trim()) return;

    try {
      setLoading(true);
      setError(null);
      setQuotaExceeded(false);
      setSearched(true);
      const res = await searchService.search(
        query.trim(),
        selectedKb || undefined,
        topK,
        similarityThreshold > 0 ? similarityThreshold : undefined
      );
      setResults(res.data.data || []);
    } catch (err: unknown) {
      const axiosErr = err as {
        response?: { status?: number; data?: { error?: { code?: string; message?: string } } };
      };
      const status = axiosErr?.response?.status;
      const apiCode = axiosErr?.response?.data?.error?.code;
      const apiMessage = axiosErr?.response?.data?.error?.message;

      if (status === 429 || apiCode === 'NX-4290') {
        setQuotaExceeded(true);
        setError(
          apiMessage ||
          'Gemini free-tier embedding quota exceeded. Please wait a moment and try again.'
        );
      } else {
        setError(
          apiMessage || 'Search request failed. Ensure the backend service and embedding API are available.'
        );
      }
      setResults([]);
    } finally {
      setLoading(false);
    }
  };

  const formatScore = (score: number) => {
    const pct = Math.round(score * 100);
    return `${pct}%`;
  };

  return (
    <div className="space-y-8 max-w-5xl mx-auto">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-light-text dark:text-dark-text">
          Semantic Search
        </h1>
        <p className="text-sm text-light-muted dark:text-dark-muted mt-1">
          Perform cosine similarity searches across your indexed vector embeddings
        </p>
      </div>

      {/* Search Input Box */}
      <form onSubmit={handleSearch} className="space-y-4">
        <div className="relative">
          <Search className="absolute left-4 top-1/2 -translate-y-1/2 h-5 w-5 text-light-muted dark:text-dark-muted" />
          <Input
            type="text"
            placeholder="Search by topic, question, keyword, or concept..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            className="pl-12 pr-28 py-3.5 text-base rounded-2xl shadow-sm"
            required
          />
          <Button
            type="submit"
            isLoading={loading}
            className="absolute right-2 top-1/2 -translate-y-1/2 rounded-xl"
            size="sm"
          >
            Search <ArrowRight className="h-4 w-4 ml-1" />
          </Button>
        </div>

        {/* Filters */}
        <div className="flex flex-wrap items-center gap-4 text-xs">
          <div className="flex items-center gap-2">
            <span className="text-light-muted dark:text-dark-muted font-medium">Knowledge Base:</span>
            <select
              value={selectedKb}
              onChange={(e) => setSelectedKb(e.target.value)}
              className="rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-3 py-1.5 text-light-text dark:text-dark-text focus:outline-none"
            >
              <option value="">All Knowledge Bases</option>
              {kbs.map((k) => (
                <option key={k.id} value={k.id}>
                  {k.name}
                </option>
              ))}
            </select>
          </div>

          <div className="flex items-center gap-2">
            <span className="text-light-muted dark:text-dark-muted font-medium">Top Matches:</span>
            <select
              value={topK}
              onChange={(e) => setTopK(Number(e.target.value))}
              className="rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-2.5 py-1.5 text-light-text dark:text-dark-text focus:outline-none"
            >
              <option value={3}>3 passages</option>
              <option value={5}>5 passages</option>
              <option value={10}>10 passages</option>
            </select>
          </div>

          <div className="flex items-center gap-2">
            <span className="text-light-muted dark:text-dark-muted font-medium">Min Similarity:</span>
            <select
              value={similarityThreshold}
              onChange={(e) => setSimilarityThreshold(Number(e.target.value))}
              className="rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-2.5 py-1.5 text-light-text dark:text-dark-text focus:outline-none"
            >
              <option value={0}>Any</option>
              <option value={0.3}>30%+</option>
              <option value={0.5}>50%+</option>
              <option value={0.7}>70%+</option>
            </select>
          </div>
        </div>
      </form>

      {/* Results Section */}
      <div className="space-y-4">
        {loading ? (
          <SearchLoader message={`Searching for "${query}" across authorized vector indices…`} />
        ) : error ? (
          <div
            className={`p-6 rounded-2xl border text-sm ${quotaExceeded
              ? 'border-amber-500/30 bg-amber-500/10 text-amber-600 dark:text-amber-400'
              : 'border-red-500/20 bg-red-500/10 text-red-500'
              }`}
          >
            {error}
          </div>
        ) : searched && results.length === 0 ? (
          <EmptyState
            icon={<Search className="h-8 w-8 text-primary" />}
            title="No relevant passages found"
            description="Try modifying your keywords or searching across all knowledge bases."
          />
        ) : !searched ? (
          <div className="rounded-2xl border border-light-border dark:border-dark-border bg-light-card/40 dark:bg-dark-card/40 p-12 text-center">
            <div className="h-12 w-12 rounded-xl bg-primary/10 text-primary flex items-center justify-center mx-auto mb-3">
              <Sparkles className="h-6 w-6" />
            </div>
            <h3 className="text-base font-bold text-light-text dark:text-dark-text mb-1">
              Natural Language Vector Search
            </h3>
            <p className="text-xs text-light-muted dark:text-dark-muted max-w-md mx-auto">
              Nexus uses pgvector semantic similarity to match the conceptual meaning of your query rather than pure keywords.
            </p>
          </div>
        ) : (
          <div className="space-y-4">
            <div className="flex items-center justify-between text-xs text-light-muted dark:text-dark-muted px-1">
              <span>Found {results.length} relevant passage{results.length > 1 ? 's' : ''}</span>
            </div>

            {results.map((res) => (
              <div
                key={res.chunkId}
                className="rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-6 shadow-sm transition-all duration-200 hover:-translate-y-0.5 hover:border-indigo-500/50 hover:shadow-[0_6px_20px_-6px_rgba(99,102,241,0.35)] space-y-3"
              >
                <div className="flex items-center justify-between gap-4">
                  <div className="flex items-center gap-2">
                    <FileText className="h-4 w-4 text-primary shrink-0" />
                    <span className="text-sm font-bold text-light-text dark:text-dark-text truncate">
                      {res.documentName}
                    </span>
                    {res.pageNumber != null && (
                      <span className="text-xs px-2 py-0.5 rounded-md bg-light-elevated dark:bg-dark-elevated text-light-muted dark:text-dark-muted">
                        Page {res.pageNumber}
                      </span>
                    )}
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    <span className="text-xs font-semibold text-primary">
                      {formatScore(res.similarityScore)} match
                    </span>
                  </div>
                </div>

                <p className="text-xs sm:text-sm leading-relaxed text-light-muted dark:text-dark-muted bg-light-elevated/50 dark:bg-dark-elevated/50 p-4 rounded-xl border border-light-border dark:border-dark-border font-serif">
                  &ldquo;{res.excerpt}&rdquo;
                </p>

                <div className="flex justify-end pt-1">
                  <button
                    type="button"
                    className="inline-flex items-center gap-1 text-xs text-primary font-medium hover:underline"
                  >
                    Open Document <ExternalLink className="h-3 w-3" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
