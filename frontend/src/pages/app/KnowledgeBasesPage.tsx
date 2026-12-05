import { useEffect, useState } from 'react';
import { Database, Plus, Search, Trash2, Calendar, FileText, ArrowUpRight } from 'lucide-react';
import { Link } from 'react-router-dom';
import { knowledgeBaseService, type KnowledgeBase } from '@/api/services/knowledgeBase.service';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Modal } from '@/components/ui/Modal';
import { ConfirmDeleteDialog } from '@/components/ui/ConfirmDeleteDialog';
import { Textarea } from '@/components/ui/Textarea';
import { useToast } from '@/contexts/ToastContext';
import { DualOrbitalLoader } from '@/components/ui/loaders';
import { Skeleton } from '@/components/ui/Skeleton';
import { EmptyState } from '@/components/ui/EmptyState';
import { formatDate } from '@/utils/format';
import { ROUTES } from '@/utils/constants';

export default function KnowledgeBasesPage() {
  const toast = useToast();
  const [kbs, setKbs] = useState<KnowledgeBase[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [kbToDelete, setKbToDelete] = useState<KnowledgeBase | null>(null);
  const [deleting, setDeleting] = useState(false);

  const fetchKbs = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await knowledgeBaseService.list();
      setKbs(res.data.data || []);
    } catch {
      setError('Failed to load knowledge bases from backend.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchKbs();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    try {
      setCreating(true);
      const [res] = await Promise.all([
        knowledgeBaseService.create(name, description),
        new Promise((resolve) => setTimeout(resolve, 650)),
      ]);
      setKbs((prev) => [res.data.data, ...prev]);
      setName('');
      setDescription('');
      setIsModalOpen(false);
      toast.success('Knowledge base created', `"${res.data.data.name}" is ready for documents.`);
    } catch {
      setError('Could not create knowledge base. Make sure the backend service is reachable.');
      toast.error('Creation failed', 'Could not create knowledge base.');
    } finally {
      setCreating(false);
    }
  };

  const handleConfirmDelete = async () => {
    if (!kbToDelete || deleting) return;
    const deletedName = kbToDelete.name;
    try {
      setDeleting(true);
      setError(null);
      await knowledgeBaseService.delete(kbToDelete.id);
      setKbs((prev) => prev.filter((k) => k.id !== kbToDelete.id));
      setKbToDelete(null);
      toast.success('Knowledge base deleted', `"${deletedName}" and its vectors were removed.`);
    } catch {
      setError('Failed to delete knowledge base.');
      toast.error('Deletion failed', `Unable to delete "${deletedName}".`);
      setKbToDelete(null);
    } finally {
      setDeleting(false);
    }
  };

  const filtered = kbs.filter(
    (k) =>
      k.name.toLowerCase().includes(search.toLowerCase()) ||
      (k.description && k.description.toLowerCase().includes(search.toLowerCase()))
  );

  return (
    <div className="space-y-6">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-light-text dark:text-dark-text">
            Knowledge Bases
          </h1>
          <p className="text-sm text-light-muted dark:text-dark-muted mt-1">
            Segment and manage organizational repositories for targeted vector search
          </p>
        </div>
        <Button onClick={() => setIsModalOpen(true)} className="shrink-0">
          <Plus className="h-4 w-4 mr-1.5" /> New Knowledge Base
        </Button>
      </div>

      {/* Filter and search bar */}
      <div className="flex items-center gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-light-muted dark:text-dark-muted" />
          <Input
            placeholder="Search knowledge bases..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-10"
          />
        </div>
      </div>

      {/* Content */}
      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {[1, 2, 3].map((i) => (
            <div key={i} className="p-6 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card space-y-4">
              <Skeleton className="h-6 w-3/4" />
              <Skeleton className="h-12 w-full" />
              <div className="flex justify-between pt-2">
                <Skeleton className="h-4 w-20" />
                <Skeleton className="h-4 w-24" />
              </div>
            </div>
          ))}
        </div>
      ) : error && kbs.length === 0 ? (
        <EmptyState
          icon={<Database className="h-8 w-8 text-primary" />}
          title="No Knowledge Bases Found"
          description={error}
          action={{
            label: 'Retry Connection',
            onClick: fetchKbs,
          }}
        />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Database className="h-8 w-8 text-primary" />}
          title="No knowledge bases match your query"
          description={search ? 'Try adjusting your search terms.' : 'Create your first knowledge base to start indexing documents.'}
          action={{
            label: 'Create Knowledge Base',
            onClick: () => setIsModalOpen(true),
          }}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {filtered.map((kb) => (
            <div
              key={kb.id}
              className="rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-6 flex flex-col justify-between transition-all duration-200 hover:-translate-y-0.5 hover:border-indigo-500/50 hover:shadow-[0_6px_20px_-6px_rgba(99,102,241,0.35)] shadow-sm group"
            >
              <div>
                <div className="flex items-start justify-between gap-3 mb-3">
                  <div className="h-10 w-10 rounded-xl bg-primary/10 text-primary flex items-center justify-center shrink-0">
                    <Database className="h-5 w-5" />
                  </div>
                  <div className="flex items-center gap-1">
                    <button
                      onClick={() => setKbToDelete(kb)}
                      className="p-1.5 rounded-lg text-light-muted dark:text-dark-muted hover:text-red-500 hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                      title="Delete Knowledge Base"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>

                <h3 className="text-base font-bold text-light-text dark:text-dark-text group-hover:text-primary transition-colors">
                  {kb.name}
                </h3>
                <p className="text-xs text-light-muted dark:text-dark-muted mt-1.5 line-clamp-2 leading-relaxed">
                  {kb.description || 'No description provided.'}
                </p>
              </div>

              <div className="pt-5 mt-5 border-t border-light-border dark:border-dark-border flex items-center justify-between text-xs text-light-muted dark:text-dark-muted">
                <span className="flex items-center gap-1.5 font-medium text-light-text dark:text-dark-text">
                  <FileText className="h-3.5 w-3.5 text-primary" />
                  {kb.documentCount ?? 0} docs
                </span>
                <span className="flex items-center gap-1.5">
                  <Calendar className="h-3.5 w-3.5" />
                  {formatDate(kb.createdAt)}
                </span>
                <Link
                  to={`${ROUTES.DOCUMENTS}?kb=${kb.id}`}
                  className="inline-flex items-center text-primary font-semibold hover:underline"
                >
                  View <ArrowUpRight className="h-3.5 w-3.5 ml-0.5" />
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Create Modal */}
      <Modal
        open={isModalOpen}
        onClose={() => {
          if (!creating) setIsModalOpen(false);
        }}
        title="Create New Knowledge Base"
      >
        <div className="relative">
          {creating && (
            <div className="absolute inset-0 z-10 flex items-center justify-center rounded-xl bg-light-card/90 dark:bg-dark-card/90 backdrop-blur-sm">
              <DualOrbitalLoader
                message="Creating Knowledge Base..."
                subMessage="Initializing vector repository"
              />
            </div>
          )}
          <form onSubmit={handleCreate} className="space-y-4 pt-2">
          <div>
            <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
              Name *
            </label>
            <Input
              placeholder="e.g., Engineering Handbook, Q3 Financials"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
              Description (Optional)
            </label>
            <Textarea
              placeholder="Summary of documents in this repository..."
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              rows={3}
            />
          </div>

          <div className="flex justify-end gap-3 pt-3">
            <Button type="button" variant="outline" onClick={() => setIsModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" isLoading={creating}>
              Create Repository
            </Button>
          </div>
        </form>
        </div>
      </Modal>

      {/* Delete Knowledge Base Confirmation Dialog (#3 + #4 + #10) */}
      <ConfirmDeleteDialog
        open={kbToDelete !== null}
        onClose={() => setKbToDelete(null)}
        onConfirm={handleConfirmDelete}
        title={`Delete "${kbToDelete?.name ?? ''}" Knowledge Base?`}
        description="This permanently removes the knowledge base and all indexed data."
        impacts={[
          `Knowledge Base: ${kbToDelete?.name ?? ''}`,
          `${kbToDelete?.documentCount ?? 0} uploaded document(s) & all pgvector embeddings`,
        ]}
        acknowledgeLabel="I understand all indexed documents and vector embeddings will be lost."
        confirmText={kbToDelete?.name}
        confirmButtonLabel="Delete Knowledge Base"
        isLoading={deleting}
      />
    </div>
  );
}
