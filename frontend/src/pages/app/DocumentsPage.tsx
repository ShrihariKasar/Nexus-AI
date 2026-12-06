import { useCallback, useEffect, useState, useRef } from 'react';
import {
  FileText,
  UploadCloud,
  Search,
  Trash2,
  AlertCircle,
  FileCode,
  FileType,
  RefreshCw,
  Download,
  RotateCcw,
} from 'lucide-react';
import { useSearchParams } from 'react-router-dom';
import { documentService, type Document } from '@/api/services/document.service';
import { knowledgeBaseService, type KnowledgeBase } from '@/api/services/knowledgeBase.service';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Badge } from '@/components/ui/Badge';
import { ConfirmDeleteDialog } from '@/components/ui/ConfirmDeleteDialog';
import { Skeleton } from '@/components/ui/Skeleton';
import { useToast } from '@/contexts/ToastContext';
import { EmptyState } from '@/components/ui/EmptyState';
import { NexusDocumentLoader, NexusInlineLoader } from '@/components/ui/loaders';
import { formatBytes, formatDate } from '@/utils/format';

export default function DocumentsPage() {
  const toast = useToast();
  const [searchParams] = useSearchParams();
  const initialKb = searchParams.get('kb') || '';

  const [docs, setDocs] = useState<Document[]>([]);
  const [kbs, setKbs] = useState<KnowledgeBase[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [selectedKb, setSelectedKb] = useState(initialKb);
  const [selectedStatus, setSelectedStatus] = useState('ALL');

  // Upload state
  const [targetKb, setTargetKb] = useState(initialKb);
  const [uploadFile, setUploadFile] = useState<File | null>(null);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [uploading, setUploading] = useState(false);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [docToDelete, setDocToDelete] = useState<Document | null>(null);
  const [deleting, setDeleting] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const fetchData = useCallback(async () => {
    try {
      setLoading(true);
      const [docRes, kbRes] = await Promise.allSettled([
        documentService.list(),
        knowledgeBaseService.list(),
      ]);

      if (docRes.status === 'fulfilled') {
        const payload = docRes.value.data.data;
        const items = Array.isArray(payload) ? payload : payload?.items || [];
        setDocs(items);
      }
      if (kbRes.status === 'fulfilled') {
        const kbList = kbRes.value.data.data || [];
        setKbs(kbList);
        if (kbList.length > 0) {
          setTargetKb((prev) =>
            prev && kbList.some((k) => k.id === prev) ? prev : kbList[0].id
          );
        }
      } else {
        setUploadError('Could not load Knowledge Bases. Please refresh or sign in again.');
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void fetchData();
  }, [fetchData]);

  const handleFileDrop = (e: React.DragEvent) => {
    e.preventDefault();
    if (e.dataTransfer.files && e.dataTransfer.files.length > 0) {
      const file = e.dataTransfer.files[0];
      validateAndSetFile(file);
    }
  };

  const validateAndSetFile = (file: File) => {
    setUploadError(null);
    const validExts = ['.pdf', '.docx', '.txt'];
    const hasValidExt = validExts.some((ext) => file.name.toLowerCase().endsWith(ext));
    if (!hasValidExt) {
      setUploadError('Only .pdf, .docx, and .txt files are supported.');
      return;
    }
    setUploadFile(file);
  };

  const handleUpload = async () => {
    if (!uploadFile) return;
    if (!targetKb) {
      setUploadError('Please select a target Knowledge Base first.');
      return;
    }

    try {
      setUploading(true);
      setUploadProgress(10);
      setUploadError(null);

      const res = await documentService.upload(uploadFile, targetKb, (prog) => {
        setUploadProgress(prog);
      });

      setDocs((prev) => [res.data.data, ...prev]);
      setUploadFile(null);
      setUploadProgress(0);
      if (fileInputRef.current) fileInputRef.current.value = '';
    } catch (err: unknown) {
      const apiMsg =
        (err as { response?: { data?: { error?: { message?: string } } } })?.response?.data?.error?.message;
      setUploadError(apiMsg || 'Upload failed. Ensure backend service is reachable.');
    } finally {
      setUploading(false);
    }
  };

  const handleConfirmDelete = async () => {
    if (!docToDelete || deleting) return;
    const deletedName = docToDelete.originalFilename || docToDelete.fileName;
    try {
      setDeleting(true);
      await documentService.delete(docToDelete.id);
      setDocs((prev) => prev.filter((d) => d.id !== docToDelete.id));
      setDocToDelete(null);
      toast.success('Document deleted', `"${deletedName}" and its embeddings were removed.`);
    } catch {
      setUploadError('Failed to delete document.');
      toast.error('Deletion failed', `Unable to delete "${deletedName}".`);
      setDocToDelete(null);
    } finally {
      setDeleting(false);
    }
  };

  const handleRetry = async (id: string) => {
    try {
      const res = await documentService.retry(id);
      setDocs((prev) => prev.map((d) => (d.id === id ? res.data.data : d)));
      toast.success('Retry scheduled', 'Document processing has been re-queued.');
    } catch {
      toast.error('Retry failed', 'Failed to schedule retry.');
    }
  };

  const handleDownload = async (doc: Document) => {
    try {
      const res = await documentService.download(doc.id);
      const url = window.URL.createObjectURL(res.data);
      const link = document.createElement('a');
      link.href = url;
      link.download = doc.originalFilename || doc.fileName;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch {
      toast.error('Download failed', 'Failed to download document.');
    }
  };

  const getStatusBadge = (status: string) => {
    switch (status) {
      case 'INDEXED':
        return <Badge variant="success">Indexed</Badge>;
      case 'PROCESSED':
        return <Badge variant="success">Processed</Badge>;
      case 'PROCESSING':
        return (
          <Badge variant="warning" className="inline-flex items-center gap-1.5">
            <NexusInlineLoader size="xs" />
            <span>Processing</span>
          </Badge>
        );
      case 'UPLOADED':
        return <Badge variant="default">Queued</Badge>;
      case 'FAILED':
        return <Badge variant="error">Failed</Badge>;
      default:
        return <Badge variant="default">Pending</Badge>;
    }
  };

  const getFileIcon = (fileName: string) => {
    if (fileName.endsWith('.pdf')) return <FileType className="h-5 w-5 text-red-500" />;
    if (fileName.endsWith('.docx')) return <FileCode className="h-5 w-5 text-blue-500" />;
    return <FileText className="h-5 w-5 text-gray-500" />;
  };

  const filteredDocs = docs.filter((d) => {
    const matchesSearch = d.fileName.toLowerCase().includes(search.toLowerCase());
    const matchesKb = !selectedKb || d.knowledgeBaseId === selectedKb;
    const matchesStatus = selectedStatus === 'ALL' || d.status === selectedStatus;
    return matchesSearch && matchesKb && matchesStatus;
  });

  return (
    <div className="space-y-8">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-light-text dark:text-dark-text">
            Documents
          </h1>
          <p className="text-sm text-light-muted dark:text-dark-muted mt-1">
            Upload, chunk, and inspect vectors stored across your knowledge bases
          </p>
        </div>
        <Button onClick={fetchData} variant="outline" size="sm" className="shrink-0">
          <RefreshCw className="h-3.5 w-3.5 mr-1.5" /> Refresh List
        </Button>
      </div>

      {/* Upload Zone */}
      <div className="rounded-2xl border-2 border-dashed border-light-border dark:border-dark-border bg-light-card/50 dark:bg-dark-card/50 p-8 text-center transition-colors hover:border-primary/50">
        <input
          type="file"
          ref={fileInputRef}
          onChange={(e) => e.target.files && validateAndSetFile(e.target.files[0])}
          accept=".pdf,.docx,.txt"
          className="hidden"
        />

        <div
          onDragOver={(e) => e.preventDefault()}
          onDrop={handleFileDrop}
          className="flex flex-col items-center justify-center cursor-pointer"
          onClick={() => fileInputRef.current?.click()}
        >
          <div className="h-14 w-14 rounded-2xl bg-primary/10 text-primary flex items-center justify-center mb-4 shadow-sm">
            <UploadCloud className="h-7 w-7" />
          </div>
          <h3 className="text-base font-bold text-light-text dark:text-dark-text mb-1">
            {uploadFile ? uploadFile.name : 'Choose a file or drag it here'}
          </h3>
          <p className="text-xs text-light-muted dark:text-dark-muted max-w-sm mb-4">
            Supports standard PDF, Word (.docx), and plain text (.txt) files up to 50MB.
          </p>
        </div>

        {uploadError && (
          <div className="max-w-md mx-auto mb-4 flex items-center gap-2 p-3 rounded-xl bg-red-500/10 text-red-500 text-xs">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{uploadError}</span>
          </div>
        )}

        {uploadFile && (
          <div className="max-w-md mx-auto p-4 rounded-xl border border-light-border dark:border-dark-border bg-light-elevated dark:bg-dark-elevated text-left">
            <div className="flex items-center justify-between mb-3">
              <span className="text-xs font-semibold text-light-text dark:text-dark-text truncate">
                {uploadFile.name} ({formatBytes(uploadFile.size)})
              </span>
              <button
                type="button"
                onClick={() => setUploadFile(null)}
                className="text-xs text-red-500 hover:underline"
              >
                Clear
              </button>
            </div>

            <div className="mb-3">
              <label className="block text-xs text-light-muted dark:text-dark-muted mb-1 font-medium">
                Target Knowledge Base:
              </label>
              <select
                value={targetKb}
                onChange={(e) => setTargetKb(e.target.value)}
                className="w-full text-xs rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-3 py-2 text-light-text dark:text-dark-text focus:outline-none"
              >
                {kbs.length === 0 ? (
                  <option value="">No Knowledge Bases available</option>
                ) : (
                  kbs.map((k) => (
                    <option key={k.id} value={k.id}>
                      {k.name}
                    </option>
                  ))
                )}
              </select>
            </div>

            {uploading && (
              <div className="mb-4">
                <NexusDocumentLoader
                  state={uploadProgress < 100 ? 'UPLOADING' : 'CHUNKING'}
                  fileName={uploadFile?.name}
                  progressPercent={uploadProgress}
                />
              </div>
            )}

            <Button
              onClick={handleUpload}
              isLoading={uploading}
              className="w-full"
              size="sm"
            >
              Confirm & Index Document
            </Button>
          </div>
        )}
      </div>

      {/* Filters */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3">
        <div className="relative flex-1 max-w-sm">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-light-muted dark:text-dark-muted" />
          <Input
            placeholder="Search documents by name..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-10"
          />
        </div>

        <div className="flex items-center gap-2">
          {/* KB Filter */}
          <select
            value={selectedKb}
            onChange={(e) => setSelectedKb(e.target.value)}
            className="text-xs rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-3 py-2.5 text-light-text dark:text-dark-text"
          >
            <option value="">All Knowledge Bases</option>
            {kbs.map((k) => (
              <option key={k.id} value={k.id}>
                {k.name}
              </option>
            ))}
          </select>

          {/* Status Filter */}
          <select
            value={selectedStatus}
            onChange={(e) => setSelectedStatus(e.target.value)}
            className="text-xs rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-3 py-2.5 text-light-text dark:text-dark-text"
          >
            <option value="ALL">All Statuses</option>
            <option value="PROCESSED">Processed</option>
            <option value="INDEXED">Indexed</option>
            <option value="PROCESSING">Processing</option>
            <option value="UPLOADED">Queued</option>
            <option value="FAILED">Failed</option>
          </select>
        </div>
      </div>

      {/* Active Processing Horizon Scanner */}
      {(() => {
        const processingDoc = docs.find((d) => d.status === 'PROCESSING' || d.status === 'UPLOADED');
        if (!processingDoc) return null;
        return (
          <NexusDocumentLoader
            state={processingDoc.status === 'PROCESSING' ? 'INDEXING' : 'EXTRACTING'}
            fileName={processingDoc.fileName}
          />
        );
      })()}

      {/* Document Table */}
      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3, 4].map((i) => (
            <Skeleton key={i} className="h-16 w-full rounded-xl" />
          ))}
        </div>
      ) : filteredDocs.length === 0 ? (
        <EmptyState
          icon={<FileText className="h-8 w-8 text-primary" />}
          title="No documents found"
          description={
            search || selectedKb || selectedStatus !== 'ALL'
              ? 'No documents matched the applied filters.'
              : 'Upload your first document above to start indexing vectors.'
          }
        />
      ) : (
        <div className="rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card overflow-hidden shadow-sm">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs sm:text-sm">
              <thead>
                <tr className="border-b border-light-border dark:border-dark-border bg-light-elevated/50 dark:bg-dark-elevated/50 text-light-muted dark:text-dark-muted font-semibold uppercase tracking-wider text-[11px]">
                  <th className="py-3.5 px-4">Document</th>
                  <th className="py-3.5 px-4">Size</th>
                  <th className="py-3.5 px-4">Chunks</th>
                  <th className="py-3.5 px-4">Status</th>
                  <th className="py-3.5 px-4">Uploaded</th>
                  <th className="py-3.5 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-light-border dark:divide-dark-border">
                {filteredDocs.map((doc) => (
                  <tr
                    key={doc.id}
                    className="hover:bg-light-elevated/40 dark:hover:bg-dark-elevated/40 transition-colors"
                  >
                    <td className="py-3.5 px-4">
                      <div className="flex items-center gap-3">
                        {getFileIcon(doc.fileName)}
                        <div>
                          <span className="font-semibold text-light-text dark:text-dark-text block">
                            {doc.fileName}
                          </span>
                          <span className="text-[11px] text-light-muted dark:text-dark-muted uppercase">
                            {doc.fileType}
                          </span>
                        </div>
                      </div>
                    </td>
                    <td className="py-3.5 px-4 text-light-muted dark:text-dark-muted">
                      {formatBytes(doc.fileSize)}
                    </td>
                    <td className="py-3.5 px-4 font-mono text-light-text dark:text-dark-text">
                      {doc.chunkCount ?? 0}
                    </td>
                    <td className="py-3.5 px-4">{getStatusBadge(doc.status)}</td>
                    <td className="py-3.5 px-4 text-light-muted dark:text-dark-muted">
                      {formatDate(doc.createdAt)}
                    </td>
                    <td className="py-3.5 px-4 text-right">
                      <div className="inline-flex items-center gap-1">
                        {doc.status === 'FAILED' && (
                          <button
                            onClick={() => handleRetry(doc.id)}
                            className="p-1.5 rounded-lg text-light-muted dark:text-dark-muted hover:text-primary hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                            title={doc.errorMessage ? `Retry (${doc.errorMessage})` : 'Retry Processing'}
                          >
                            <RotateCcw className="h-4 w-4" />
                          </button>
                        )}
                        <button
                          onClick={() => handleDownload(doc)}
                          className="p-1.5 rounded-lg text-light-muted dark:text-dark-muted hover:text-primary hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                          title="Download Original"
                        >
                          <Download className="h-4 w-4" />
                        </button>
                        <button
                          onClick={() => setDocToDelete(doc)}
                          className="p-1.5 rounded-lg text-light-muted dark:text-dark-muted hover:text-red-500 hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                          title="Delete Document"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <ConfirmDeleteDialog
        open={docToDelete !== null}
        onClose={() => setDocToDelete(null)}
        onConfirm={handleConfirmDelete}
        title={`Delete "${docToDelete?.originalFilename || docToDelete?.fileName || 'Document'}"?`}
        description="This permanently removes the file and its searchable embeddings."
        impacts={[
          `File: ${docToDelete?.originalFilename || docToDelete?.fileName || ''}`,
          `${docToDelete?.chunkCount ?? 0} extracted text chunk(s) & pgvector embeddings`,
        ]}
        acknowledgeLabel="I understand this document and its vector embeddings will be permanently deleted."
        confirmButtonLabel="Delete Document"
        isLoading={deleting}
      />
    </div>
  );
}
