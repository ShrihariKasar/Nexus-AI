import React, { useEffect, useRef, useState } from 'react';
import {
  Plus,
  MessageSquare,
  Send,
  X,
  ChevronRight,
  AlertCircle,
  BookOpen,
  RefreshCw,
  ExternalLink,
  MoreVertical,
  Trash2,
  CheckCircle2,
  Pencil,
} from 'lucide-react';
import type { Conversation, ChatMessage, MessageSource, StreamStage } from '@/api/services/chat.service';
import { chatService } from '@/api/services/chat.service';
import { knowledgeBaseService, type KnowledgeBase } from '@/api/services/knowledgeBase.service';
import { documentService } from '@/api/services/document.service';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Modal } from '@/components/ui/Modal';
import { ConfirmDeleteDialog } from '@/components/ui/ConfirmDeleteDialog';
import { useToast } from '@/contexts/ToastContext';
import { Spinner } from '@/components/ui/Spinner';
import { NexusChatLoader } from '@/components/ui/loaders';
import { EmptyState } from '@/components/ui/EmptyState';
import { cn } from '@/utils/cn';

function formatDate(dateStr: string): string {
  const d = new Date(dateStr);
  const now = new Date();
  const diffMs = now.getTime() - d.getTime();
  const diffDays = Math.floor(diffMs / (1000 * 60 * 60 * 24));
  if (diffDays === 0) return d.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' });
  if (diffDays === 1) return 'Yesterday';
  if (diffDays < 7) return d.toLocaleDateString('en-US', { weekday: 'short' });
  return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
}

export default function ChatPage() {
  const toast = useToast();
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [activeConversationId, setActiveConversationId] = useState<string | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [input, setInput] = useState<string>('');
  const [sending, setSending] = useState<boolean>(false);
  const [sourcesPanelOpen, setSourcesPanelOpen] = useState<boolean>(true);
  const [selectedSources, setSelectedSources] = useState<MessageSource[]>([]);
  const [loadingConversations, setLoadingConversations] = useState<boolean>(true);
  const [loadingMessages, setLoadingMessages] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);
  const [quotaExceeded, setQuotaExceeded] = useState<boolean>(false);
  const [lastFailedContent, setLastFailedContent] = useState<string | null>(null);
  const [kbs, setKbs] = useState<KnowledgeBase[]>([]);
  const [selectedKb, setSelectedKb] = useState<string>('');
  const [showLeftPanel, setShowLeftPanel] = useState<boolean>(false);
  const [openMenuConvId, setOpenMenuConvId] = useState<string | null>(null);
  const [sidebarMenuOpen, setSidebarMenuOpen] = useState<boolean>(false);
  const [deleteTarget, setDeleteTarget] = useState<{ type: 'single'; conv: Conversation } | { type: 'all' } | null>(null);
  const [deleting, setDeleting] = useState<boolean>(false);
  const [renameTarget, setRenameTarget] = useState<Conversation | null>(null);
  const [renameTitle, setRenameTitle] = useState<string>('');
  const [renaming, setRenaming] = useState<boolean>(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [loaderStage, setLoaderStage] = useState<StreamStage>('retrieving');
  const [streamingText, setStreamingText] = useState<string>('');

  const messagesEndRef = useRef<HTMLDivElement>(null);
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const streamAbortRef = useRef<AbortController | null>(null);

  // Load conversations and knowledge bases on mount
  useEffect(() => {
    knowledgeBaseService
      .list()
      .then((res) => setKbs(res.data.data || []))
      .catch(() => {});

    const load = async () => {
      try {
        setLoadingConversations(true);
        const res = await chatService.listConversations();
        setConversations(res.data.data);
        if (res.data.data.length > 0) {
          setActiveConversationId(res.data.data[0].id);
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load conversations');
      } finally {
        setLoadingConversations(false);
      }
    };
    void load();
  }, []);

  // Load messages when active conversation changes
  useEffect(() => {
    if (!activeConversationId) return;
    const load = async () => {
      try {
        setLoadingMessages(true);
        setMessages([]);
        setSelectedSources([]);
        const res = await chatService.listMessages(activeConversationId);
        const loaded = res.data.data;
        setMessages(loaded);
        const lastWithSources = [...loaded]
          .reverse()
          .find((m) => m.role === 'ASSISTANT' && m.sources && m.sources.length > 0);
        if (lastWithSources?.sources) {
          setSelectedSources(lastWithSources.sources);
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load messages');
      } finally {
        setLoadingMessages(false);
      }
    };
    void load();
  }, [activeConversationId]);

  // Scroll to bottom when messages or streaming text change
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, streamingText]);

  const handleNewConversation = async () => {
    try {
      const res = await chatService.createConversation(undefined, selectedKb || undefined);
      const newConv = res.data.data;
      setConversations((prev) => [newConv, ...prev]);
      setActiveConversationId(newConv.id);
      setMessages([]);
      setSelectedSources([]);
      setError(null);
      setQuotaExceeded(false);
      setLastFailedContent(null);
      setShowLeftPanel(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create conversation');
    }
  };

  const handleSelectConversation = (id: string) => {
    setActiveConversationId(id);
    const conv = conversations.find((c) => c.id === id);
    if (conv?.knowledgeBaseId) {
      setSelectedKb(conv.knowledgeBaseId);
    }
    setError(null);
    setQuotaExceeded(false);
    setLastFailedContent(null);
    setShowLeftPanel(false);
  };

  const handleSend = async (overrideContent?: string) => {
    const content = (overrideContent ?? input).trim();
    if (!content || sending) return;

    let conversationId = activeConversationId;

    // Create a new conversation if none selected
    if (!conversationId) {
      try {
        const res = await chatService.createConversation(undefined, selectedKb || undefined);
        const newConv = res.data.data;
        setConversations((prev) => [newConv, ...prev]);
        setActiveConversationId(newConv.id);
        conversationId = newConv.id;
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to create conversation');
        return;
      }
    }

    // Optimistic user message
    const tempUserMsg: ChatMessage = {
      id: `temp-user-${Date.now()}`,
      conversationId,
      role: 'USER',
      content,
      createdAt: new Date().toISOString(),
    };
    setMessages((prev) => [...prev, tempUserMsg]);
    if (!overrideContent) {
      setInput('');
    }
    setSending(true);
    setLoaderStage('retrieving');
    setStreamingText('');
    setError(null);
    setNotice(null);
    setQuotaExceeded(false);
    setLastFailedContent(null);

    const controller = new AbortController();
    streamAbortRef.current = controller;
    let streamErrored = false;
    let streamCompleted = false;

    try {
      await chatService.streamMessage(
        conversationId,
        {
          content,
          knowledgeBaseId: selectedKb || undefined,
        },
        {
          onStart: (stage) => {
            setLoaderStage(stage);
          },
          onToken: (text) => {
            setStreamingText((prev) => prev + text);
          },
          onCitations: (sources) => {
            if (sources.length > 0) {
              setSelectedSources(sources);
              setSourcesPanelOpen(true);
            } else {
              setSelectedSources([]);
            }
          },
          onComplete: (assistantMsg) => {
            streamCompleted = true;
            setStreamingText('');
            setMessages((prev) => [...prev, assistantMsg]);
            if (assistantMsg.sources && assistantMsg.sources.length > 0) {
              setSelectedSources(assistantMsg.sources);
              setSourcesPanelOpen(true);
            } else {
              setSelectedSources([]);
            }
            // Refresh conversations to update title/timestamps silently
            chatService
              .listConversations()
              .then((res) => setConversations(res.data.data))
              .catch(() => {});
          },
          onError: (errPayload) => {
            streamErrored = true;
            const isQuota = errPayload.code === 'NX-4290';
            setQuotaExceeded(isQuota);
            setError(errPayload.message);
            setLastFailedContent(content);
          },
        },
        controller.signal
      );

      if (streamErrored || (!streamCompleted && !controller.signal.aborted)) {
        setMessages((prev) => prev.filter((m) => m.id !== tempUserMsg.id));
        if (!overrideContent) {
          setInput(content);
        }
        if (!streamErrored) {
          setError('Stream ended unexpectedly before completion.');
          setLastFailedContent(content);
        }
      }
    } catch (err: unknown) {
      const isAbort =
        (err instanceof DOMException && err.name === 'AbortError') ||
        controller.signal.aborted;
      setMessages((prev) => prev.filter((m) => m.id !== tempUserMsg.id));
      if (!overrideContent) {
        setInput(content);
      }
      if (!isAbort) {
        setError(err instanceof Error ? err.message : 'Failed to stream message');
        setLastFailedContent(content);
      }
    } finally {
      streamAbortRef.current = null;
      setStreamingText('');
      setSending(false);
    }
  };

  const handleCancelStream = () => {
    streamAbortRef.current?.abort();
  };

  const handleInspectDocument = async (documentId: string, documentName: string) => {
    try {
      const res = await documentService.download(documentId);
      const url = URL.createObjectURL(res.data);
      const link = document.createElement('a');
      link.href = url;
      link.target = '_blank';
      link.download = documentName;
      document.body.appendChild(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 10000);
    } catch {
      setError(`Unable to open "${documentName}".`);
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget || deleting) return;
    setDeleting(true);
    setError(null);
    setNotice(null);

    try {
      if (deleteTarget.type === 'single') {
        const targetId = deleteTarget.conv.id;
        const targetTitle = deleteTarget.conv.title || 'Untitled conversation';
        await chatService.deleteConversation(targetId);
        setConversations((prev) => prev.filter((c) => c.id !== targetId));
        if (activeConversationId === targetId) {
          setActiveConversationId(null);
          setMessages([]);
          setSelectedSources([]);
        }
        toast.success('Chat deleted', `"${targetTitle}" and its messages were removed.`);
      } else {
        await chatService.deleteAllConversations();
        setConversations([]);
        setActiveConversationId(null);
        setMessages([]);
        setSelectedSources([]);
        toast.success('All chats deleted', 'All conversations and messages were cleared.');
      }
      setDeleteTarget(null);
    } catch (err: unknown) {
      const axiosErr = err as { response?: { data?: { error?: { message?: string } } } };
      const msg =
        axiosErr?.response?.data?.error?.message ||
        (err instanceof Error ? err.message : 'Failed to delete conversation(s)');
      setError(msg);
      toast.error('Deletion failed', msg);
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  };

  const handleOpenRename = (conv: Conversation) => {
    setRenameTarget(conv);
    setRenameTitle(conv.title || '');
  };

  const handleConfirmRename = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = renameTitle.trim();
    if (!renameTarget || !trimmed || renaming) return;
    setRenaming(true);
    setError(null);
    setNotice(null);
    try {
      const res = await chatService.renameConversation(renameTarget.id, trimmed);
      const updated = res.data.data;
      setConversations((prev) => prev.map((c) => (c.id === updated.id ? updated : c)));
      setRenameTarget(null);
      toast.success('Chat renamed', `Renamed to "${updated.title}".`);
    } catch (err: unknown) {
      const axiosErr = err as { response?: { data?: { error?: { message?: string } } } };
      const msg =
        axiosErr?.response?.data?.error?.message ||
        (err instanceof Error ? err.message : 'Failed to rename conversation');
      setError(msg);
      toast.error('Rename failed', msg);
    } finally {
      setRenaming(false);
    }
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      void handleSend();
    }
  };

  return (
    <div className="flex h-full overflow-hidden">
      {/* Mobile overlay for left panel */}
      {showLeftPanel && (
        <div
          className="fixed inset-0 bg-black/50 z-30 lg:hidden"
          onClick={() => setShowLeftPanel(false)}
        />
      )}

      {/* Left Panel — Conversation List */}
      <aside
        className={cn(
          'w-64 shrink-0 border-r border-light-border dark:border-dark-border bg-light-sidebar dark:bg-dark-sidebar flex flex-col',
          'fixed inset-y-0 left-0 z-40 transition-transform duration-200 lg:static lg:translate-x-0',
          showLeftPanel ? 'translate-x-0' : '-translate-x-full'
        )}
      >
        <div className="p-3 border-b border-light-border dark:border-dark-border shrink-0 flex items-center gap-2 relative">
          <Button
            variant="primary"
            size="md"
            className="flex-1"
            leftIcon={<Plus className="h-4 w-4" />}
            onClick={() => void handleNewConversation()}
          >
            New Chat
          </Button>
          <button
            type="button"
            aria-label="Chat options"
            onClick={() => setSidebarMenuOpen((v) => !v)}
            className="p-2 rounded-lg border border-light-border dark:border-dark-border hover:bg-light-elevated dark:hover:bg-dark-elevated text-light-muted dark:text-dark-muted"
          >
            <MoreVertical className="h-4 w-4" />
          </button>
          {sidebarMenuOpen && (
            <div className="absolute right-3 top-14 z-50 w-44 rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-lg py-1">
              <button
                type="button"
                disabled={conversations.length === 0 || deleting}
                onClick={() => {
                  setSidebarMenuOpen(false);
                  setDeleteTarget({ type: 'all' });
                }}
                className="w-full flex items-center gap-2 px-3 py-2 text-xs text-red-500 hover:bg-red-500/10 disabled:opacity-40 disabled:pointer-events-none"
              >
                <Trash2 className="h-3.5 w-3.5" />
                Delete All Chats
              </button>
            </div>
          )}
        </div>

        <div className="flex-1 overflow-y-auto scrollbar-thin py-2">
          {loadingConversations ? (
            <div className="flex justify-center py-8">
              <Spinner size="md" />
            </div>
          ) : conversations.length === 0 ? (
            <p className="text-xs text-center text-light-muted dark:text-dark-muted px-4 py-8">
              No conversations yet
            </p>
          ) : (
            conversations.map((conv) => (
              <div
                key={conv.id}
                className={cn(
                  'group relative flex items-center mx-1 rounded-lg transition-colors',
                  activeConversationId === conv.id
                    ? 'bg-primary/15 text-primary'
                    : 'text-light-text dark:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated'
                )}
              >
                <button
                  type="button"
                  onClick={() => {
                    setOpenMenuConvId(null);
                    handleSelectConversation(conv.id);
                  }}
                  className="flex-1 min-w-0 text-left px-3 py-2.5 text-sm"
                >
                  <p className="truncate font-medium">{conv.title || 'Untitled conversation'}</p>
                  <p className="text-xs text-light-muted dark:text-dark-muted mt-0.5">
                    {formatDate(conv.updatedAt)}
                  </p>
                </button>
                <button
                  type="button"
                  aria-label={`Options for ${conv.title || 'conversation'}`}
                  onClick={(e) => {
                    e.stopPropagation();
                    setOpenMenuConvId((prev) => (prev === conv.id ? null : conv.id));
                  }}
                  className="p-1.5 mr-1.5 rounded-md opacity-70 group-hover:opacity-100 hover:bg-light-card dark:hover:bg-dark-card text-light-muted dark:text-dark-muted"
                >
                  <MoreVertical className="h-3.5 w-3.5" />
                </button>
                {openMenuConvId === conv.id && (
                  <div className="absolute right-2 top-11 z-50 w-40 rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card shadow-lg py-1">
                    <button
                      type="button"
                      disabled={deleting || renaming}
                      onClick={(e) => {
                        e.stopPropagation();
                        setOpenMenuConvId(null);
                        handleOpenRename(conv);
                      }}
                      className="w-full flex items-center gap-2 px-3 py-2 text-xs text-light-text dark:text-dark-text hover:bg-light-elevated dark:hover:bg-dark-elevated disabled:opacity-40"
                    >
                      <Pencil className="h-3.5 w-3.5" />
                      Rename Chat
                    </button>
                    <button
                      type="button"
                      disabled={deleting}
                      onClick={(e) => {
                        e.stopPropagation();
                        setOpenMenuConvId(null);
                        setDeleteTarget({ type: 'single', conv });
                      }}
                      className="w-full flex items-center gap-2 px-3 py-2 text-xs text-red-500 hover:bg-red-500/10 disabled:opacity-40"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                      Delete Chat
                    </button>
                  </div>
                )}
              </div>
            ))
          )}
        </div>
      </aside>

      {/* Center Panel — Messages */}
      <main className="flex-1 flex flex-col min-w-0 overflow-hidden">
        {/* Mobile top bar */}
        <div className="flex items-center gap-2 px-4 py-3 border-b border-light-border dark:border-dark-border lg:hidden">
          <button
            onClick={() => setShowLeftPanel(true)}
            className="p-1.5 rounded-lg hover:bg-light-elevated dark:hover:bg-dark-elevated text-light-muted dark:text-dark-muted"
          >
            <MessageSquare className="h-5 w-5" />
          </button>
          <span className="text-sm font-medium text-light-text dark:text-dark-text truncate flex-1">
            {conversations.find((c) => c.id === activeConversationId)?.title ?? 'Chat'}
          </span>
          <button
            onClick={() => setSourcesPanelOpen((v) => !v)}
            className="p-1.5 rounded-lg hover:bg-light-elevated dark:hover:bg-dark-elevated text-light-muted dark:text-dark-muted"
          >
            <BookOpen className="h-5 w-5" />
          </button>
        </div>

        {/* Desktop / Shared Chat Scope Bar */}
        <div className="hidden lg:flex items-center justify-between px-6 py-3 border-b border-light-border dark:border-dark-border shrink-0">
          <span className="text-sm font-semibold text-light-text dark:text-dark-text truncate">
            {conversations.find((c) => c.id === activeConversationId)?.title ?? 'Nexus AI Chat'}
          </span>
          <div className="flex items-center gap-2 text-xs">
            <span className="text-light-muted dark:text-dark-muted font-medium">Knowledge Base:</span>
            <select
              value={selectedKb}
              onChange={(e) => setSelectedKb(e.target.value)}
              className="rounded-lg border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card px-2.5 py-1 text-light-text dark:text-dark-text focus:outline-none"
            >
              <option value="">All Knowledge Bases</option>
              {kbs.map((k) => (
                <option key={k.id} value={k.id}>
                  {k.name}
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* Success notice banner */}
        {notice && (
          <div className="mx-4 mt-3 flex items-center gap-2 rounded-lg border border-emerald-500/30 bg-emerald-500/10 px-4 py-2 text-xs text-emerald-500">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span className="flex-1">{notice}</span>
            <button onClick={() => setNotice(null)} className="shrink-0">
              <X className="h-3.5 w-3.5" />
            </button>
          </div>
        )}

        {/* Error banner */}
        {error && (
          <div
            className={cn(
              'mx-4 mt-3 flex items-center gap-2 rounded-lg border px-4 py-2.5 text-sm',
              quotaExceeded
                ? 'bg-amber-500/10 border-amber-500/30 text-amber-500'
                : 'bg-red-500/10 border-red-500/20 text-red-400'
            )}
          >
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span className="flex-1">{error}</span>
            {lastFailedContent && (
              <button
                type="button"
                onClick={() => void handleSend(lastFailedContent)}
                className="inline-flex items-center gap-1 text-xs font-medium underline shrink-0"
              >
                <RefreshCw className="h-3 w-3" /> Retry
              </button>
            )}
            <button onClick={() => setError(null)} className="shrink-0">
              <X className="h-4 w-4" />
            </button>
          </div>
        )}

        {/* Messages area */}
        <div className="flex-1 overflow-y-auto scrollbar-thin p-6">
          {!activeConversationId ? (
            <div className="flex items-center justify-center h-full">
              <EmptyState
                icon={<MessageSquare className="h-8 w-8" />}
                title="Start a new conversation"
                description="Ask questions, get insights from your documents using AI."
                action={{ label: 'Start a new conversation', onClick: () => void handleNewConversation() }}
              />
            </div>
          ) : loadingMessages ? (
            <div className="flex justify-center pt-16">
              <Spinner size="lg" />
            </div>
          ) : messages.length === 0 ? (
            <div className="flex items-center justify-center h-full">
              <EmptyState
                icon={<MessageSquare className="h-8 w-8" />}
                title="No messages yet"
                description="Send a message to start the conversation."
              />
            </div>
          ) : (
            <div className="flex flex-col gap-4 max-w-3xl mx-auto">
              {messages.map((msg) => (
                <div
                  key={msg.id}
                  className={cn(
                    'flex',
                    msg.role === 'USER' ? 'justify-end' : 'justify-start'
                  )}
                >
                  <div
                    className={cn(
                      'max-w-[75%] rounded-2xl px-4 py-3 text-sm',
                      msg.role === 'USER'
                        ? 'bg-primary/15 text-light-text dark:text-dark-text'
                        : 'bg-light-elevated dark:bg-dark-elevated text-light-text dark:text-dark-text'
                    )}
                  >
                    <p className="whitespace-pre-wrap leading-relaxed">{msg.content}</p>
                    {msg.role === 'ASSISTANT' && msg.sources && msg.sources.length > 0 && (
                      <button
                        onClick={() => {
                          setSelectedSources(msg.sources ?? []);
                          setSourcesPanelOpen(true);
                        }}
                        className="mt-2 inline-flex items-center gap-1 text-xs text-primary hover:underline"
                      >
                        <BookOpen className="h-3 w-3" />
                        {msg.sources.length} source{msg.sources.length > 1 ? 's' : ''}
                        <ChevronRight className="h-3 w-3" />
                      </button>
                    )}
                    <p className="mt-1 text-xs text-light-muted dark:text-dark-muted text-right">
                      {formatDate(msg.createdAt)}
                    </p>
                  </div>
                </div>
              ))}
              {sending && streamingText && (
                <div className="flex justify-start">
                  <div className="max-w-[75%] rounded-2xl px-4 py-3 text-sm bg-light-elevated dark:bg-dark-elevated text-light-text dark:text-dark-text">
                    <p className="whitespace-pre-wrap leading-relaxed">
                      {streamingText}
                      <span
                        aria-hidden="true"
                        className="inline-block w-1.5 h-4 ml-1 align-middle rounded-sm bg-primary animate-pulse"
                      />
                    </p>
                  </div>
                </div>
              )}
              {sending && (
                <div className="flex justify-start">
                  <NexusChatLoader
                    stage={loaderStage}
                    onCancel={handleCancelStream}
                  />
                </div>
              )}
              <div ref={messagesEndRef} />
            </div>
          )}
        </div>

        {/* Input area */}
        <div className="border-t border-light-border dark:border-dark-border p-4 shrink-0">
          <div className="max-w-3xl mx-auto flex items-end gap-3">
            <textarea
              ref={textareaRef}
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={handleKeyDown}
              placeholder="Ask a question about your documents…"
              rows={1}
              className="flex-1 resize-none rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card text-light-text dark:text-dark-text placeholder:text-light-muted dark:placeholder:text-dark-muted text-sm px-4 py-3 focus:outline-none focus:ring-2 focus:ring-primary focus:border-transparent transition-colors max-h-40 overflow-y-auto scrollbar-thin"
              style={{ minHeight: '48px' }}
            />
            <Button
              variant="primary"
              size="md"
              onClick={() => void handleSend()}
              disabled={!input.trim() || sending}
              className="shrink-0"
              leftIcon={sending ? <Spinner size="sm" /> : <Send className="h-4 w-4" />}
            >
              {sending ? 'Sending' : 'Send'}
            </Button>
          </div>
          <p className="mt-2 text-[11px] text-center text-light-muted dark:text-dark-muted">
            AI-generated responses powered by local Ollama AI · Always verify critical details against the cited source documents.
          </p>
        </div>
      </main>

      {/* Right Panel — Sources */}
      {sourcesPanelOpen && (
        <aside className="w-80 shrink-0 border-l border-light-border dark:border-dark-border bg-light-sidebar dark:bg-dark-sidebar flex flex-col hidden lg:flex">
          <div className="flex items-center justify-between px-5 py-4 border-b border-light-border dark:border-dark-border shrink-0">
            <h3 className="text-sm font-semibold text-light-text dark:text-dark-text">Sources</h3>
            <button
              onClick={() => setSourcesPanelOpen(false)}
              className="p-1 rounded-md hover:bg-light-elevated dark:hover:bg-dark-elevated text-light-muted dark:text-dark-muted"
            >
              <X className="h-4 w-4" />
            </button>
          </div>

          <div className="flex-1 overflow-y-auto scrollbar-thin p-4 space-y-3">
            {selectedSources.length === 0 ? (
              <p className="text-xs text-center text-light-muted dark:text-dark-muted py-8">
                Source references will appear here when the AI cites documents.
              </p>
            ) : (
              selectedSources.map((src, idx) => (
                <div
                  key={src.chunkId ?? `${src.documentId}-${idx}`}
                  className="rounded-xl p-4 bg-light-card dark:bg-dark-card border border-light-border dark:border-dark-border space-y-2"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-start gap-2 min-w-0">
                      <BookOpen className="h-4 w-4 text-primary mt-0.5 shrink-0" />
                      <p className="text-xs font-semibold text-light-text dark:text-dark-text leading-tight truncate">
                        {src.documentName}
                      </p>
                    </div>
                    {src.relevanceScore !== undefined && (
                      <span className="text-[11px] font-semibold text-primary shrink-0">
                        {Math.round(src.relevanceScore * 100)}%
                      </span>
                    )}
                  </div>
                  {src.pageNumber !== undefined && src.pageNumber !== null && (
                    <p className="text-xs text-light-muted dark:text-dark-muted">
                      Page {src.pageNumber}
                    </p>
                  )}
                  <p className="text-xs text-light-muted dark:text-dark-muted line-clamp-4 leading-relaxed">
                    {src.excerpt}
                  </p>
                  <div className="flex justify-end pt-1">
                    <button
                      type="button"
                      onClick={() => void handleInspectDocument(src.documentId, src.documentName)}
                      className="inline-flex items-center gap-1 text-xs text-primary font-medium hover:underline"
                    >
                      Open Document <ExternalLink className="h-3 w-3" />
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </aside>
      )}

      {/* Sources toggle button (desktop, when panel is closed) */}
      {!sourcesPanelOpen && (
        <button
          onClick={() => setSourcesPanelOpen(true)}
          className="hidden lg:flex items-center gap-1.5 text-xs text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text px-2 border-l border-light-border dark:border-dark-border"
          title="Show sources"
        >
          <BookOpen className="h-4 w-4" />
        </button>
      )}

      {/* Rename Conversation Modal */}
      <Modal
        open={renameTarget !== null}
        onClose={() => { if (!renaming) setRenameTarget(null); }}
        title="Rename Conversation"
        size="sm"
      >
        <form onSubmit={(e) => void handleConfirmRename(e)} className="space-y-4">
          <Input
            label="Conversation Title"
            value={renameTitle}
            onChange={(e) => setRenameTitle(e.target.value)}
            placeholder="Enter a descriptive chat title"
            maxLength={255}
            required
            autoFocus
          />
          <div className="flex justify-end gap-2">
            <Button
              type="button"
              variant="ghost"
              size="sm"
              disabled={renaming}
              onClick={() => setRenameTarget(null)}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              size="sm"
              isLoading={renaming}
              disabled={!renameTitle.trim() || renaming}
            >
              Save
            </Button>
          </div>
        </form>
      </Modal>

      {/* Delete Confirmation Dialog (#3 + #4 + #10) */}
      <ConfirmDeleteDialog
        open={deleteTarget !== null}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleConfirmDelete}
        title={deleteTarget?.type === 'all' ? 'Delete All Chats?' : `Delete "${deleteTarget?.conv.title || 'Untitled conversation'}"?`}
        description="This action permanently removes conversation history from Nexus."
        impacts={
          deleteTarget?.type === 'all'
            ? [
                `${conversations.length} conversation${conversations.length === 1 ? '' : 's'} in your workspace`,
                'All user & AI messages and stored source citations',
              ]
            : [
                `Conversation "${deleteTarget?.conv.title || 'Untitled conversation'}"`,
                'All messages and citations inside this thread',
              ]
        }
        acknowledgeLabel="I understand this conversation data will be permanently deleted."
        confirmText={deleteTarget?.type === 'all' ? 'DELETE ALL' : undefined}
        confirmButtonLabel={deleteTarget?.type === 'all' ? 'Delete All Chats' : 'Delete Chat'}
        isLoading={deleting}
      />
    </div>
  );
}
