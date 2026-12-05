import apiClient, { getAccessToken } from '@/api/client';
import { API_BASE } from '@/utils/constants';

export interface MessageSource {
  documentId: string;
  documentName: string;
  chunkId?: string;
  pageNumber?: number | null;
  excerpt: string;
  relevanceScore?: number;
}

export interface Conversation {
  id: string;
  title: string;
  knowledgeBaseId?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ChatMessage {
  id: string;
  conversationId: string;
  role: 'USER' | 'ASSISTANT';
  content: string;
  sources?: MessageSource[];
  createdAt: string;
}

export interface SendMessageRequest {
  content: string;
  knowledgeBaseId?: string;
}

export type StreamStage = 'retrieving' | 'analyzing' | 'generating' | 'finalizing';

export interface StreamCallbacks {
  onStart?: (stage: StreamStage) => void;
  onToken?: (text: string) => void;
  onCitations?: (sources: MessageSource[]) => void;
  onComplete?: (message: ChatMessage) => void;
  onError?: (error: { code?: string; message: string }) => void;
}

function parseSseFrames(
  buffer: string,
  onFrame: (eventName: string, data: string) => void
): string {
  const normalized = buffer.replace(/\r\n/g, '\n');
  let boundary = normalized.indexOf('\n\n');
  let remaining = normalized;

  while (boundary !== -1) {
    const rawFrame = remaining.slice(0, boundary);
    remaining = remaining.slice(boundary + 2);

    let eventName = 'message';
    const dataLines: string[] = [];

    for (const line of rawFrame.split('\n')) {
      if (line.startsWith('event:')) {
        eventName = line.slice(6).trim();
      } else if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).trimStart());
      }
    }

    if (dataLines.length > 0) {
      onFrame(eventName, dataLines.join('\n'));
    }
    boundary = remaining.indexOf('\n\n');
  }

  return remaining;
}

export const chatService = {
  listConversations: () => apiClient.get<{ data: Conversation[] }>('/chat/conversations'),
  createConversation: (title?: string, knowledgeBaseId?: string) =>
    apiClient.post<{ data: Conversation }>('/chat/conversations', { title, knowledgeBaseId }),
  renameConversation: (id: string, title: string) =>
    apiClient.patch<{ data: Conversation }>(`/chat/conversations/${id}`, { title }),
  deleteConversation: (id: string) => apiClient.delete(`/chat/conversations/${id}`),
  deleteAllConversations: () =>
    apiClient.delete<{ data: { deletedCount: number } }>('/chat/conversations'),
  listMessages: (conversationId: string) =>
    apiClient.get<{ data: ChatMessage[] }>(`/chat/conversations/${conversationId}/messages`),
  sendMessage: (conversationId: string, req: SendMessageRequest) =>
    apiClient.post<{ data: ChatMessage }>(`/chat/conversations/${conversationId}/messages`, req),

  async streamMessage(
    conversationId: string,
    req: SendMessageRequest,
    callbacks: StreamCallbacks,
    signal?: AbortSignal
  ): Promise<void> {
    const token = getAccessToken();
    const workspaceId = localStorage.getItem('nexus_active_workspace');
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
    };
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }
    if (workspaceId) {
      headers['X-Workspace-Id'] = workspaceId;
    }

    const response = await fetch(
      `${API_BASE}/chat/conversations/${conversationId}/messages/stream`,
      {
        method: 'POST',
        headers,
        body: JSON.stringify(req),
        signal,
      }
    );

    if (!response.ok) {
      let message = `Request failed (${response.status})`;
      let code: string | undefined;
      try {
        const errJson = (await response.json()) as {
          error?: { code?: string; message?: string };
        };
        code = errJson?.error?.code;
        if (errJson?.error?.message) {
          message = errJson.error.message;
        }
      } catch {
        // Ignore JSON parse failures on non-JSON error responses
      }
      callbacks.onError?.({ code, message });
      return;
    }

    if (!response.body) {
      callbacks.onError?.({ message: 'Streaming response body unavailable' });
      return;
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';

    const handleFrame = (eventName: string, data: string) => {
      try {
        const parsed = JSON.parse(data) as Record<string, unknown>;
        if (eventName === 'start' && typeof parsed.stage === 'string') {
          callbacks.onStart?.(parsed.stage as StreamStage);
        } else if (eventName === 'token' && typeof parsed.text === 'string') {
          callbacks.onToken?.(parsed.text);
        } else if (eventName === 'citation' && Array.isArray(parsed.sources)) {
          callbacks.onCitations?.(parsed.sources as MessageSource[]);
        } else if (eventName === 'complete') {
          callbacks.onComplete?.(parsed as unknown as ChatMessage);
        } else if (eventName === 'error') {
          callbacks.onError?.({
            code: typeof parsed.code === 'string' ? parsed.code : undefined,
            message:
              typeof parsed.message === 'string'
                ? parsed.message
                : 'An error occurred while streaming the response.',
          });
        }
      } catch {
        // Ignore malformed frame payload
      }
    };

    while (true) {
      const { value, done } = await reader.read();
      if (done) {
        if (buffer.trim()) {
          parseSseFrames(`${buffer}\n\n`, handleFrame);
        }
        break;
      }
      buffer += decoder.decode(value, { stream: true });
      buffer = parseSseFrames(buffer, handleFrame);
    }
  },
};
