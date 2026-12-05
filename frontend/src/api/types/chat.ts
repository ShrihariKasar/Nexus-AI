export interface Citation {
  documentId: string;
  documentName: string;
  pageNumber?: number;
  excerpt: string;
  score?: number;
}

export interface Message {
  id: string;
  conversationId: string;
  senderType: 'USER' | 'ASSISTANT';
  content: string;
  citations?: Citation[];
  inputTokens: number;
  outputTokens: number;
  createdAt: string;
}

export interface Conversation {
  id: string;
  workspaceId: string;
  knowledgeBaseId?: string;
  title: string;
  createdAt: string;
  updatedAt: string;
}

export interface SendMessageRequest {
  content: string;
  knowledgeBaseId?: string;
}
