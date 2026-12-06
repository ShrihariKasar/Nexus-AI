export const ROUTES = {
  HOME: '/',
  LOGIN: '/login',
  REGISTER: '/register',
  DOCS: '/docs',
  PRIVACY: '/privacy',
  TERMS: '/terms',
  COOKIES: '/cookies',
  AUP: '/acceptable-use',
  DASHBOARD: '/app/dashboard',
  CHAT: '/app/chat',
  KNOWLEDGE_BASES: '/app/knowledge-bases',
  DOCUMENTS: '/app/documents',
  SEARCH: '/app/search',
  ANALYTICS: '/app/analytics',
  TEAM: '/app/team',
  SETTINGS: '/app/settings',
  BILLING: '/app/billing',
} as const;

export const API_BASE = '/api/v1';

export const PLAN_LIMITS = {
  FREE:       { workspaces: 1,  documents: 10,   storageBytes: 52_428_800,     queries: 100   },
  PRO:        { workspaces: 5,  documents: 250,  storageBytes: 2_147_483_648,  queries: 2500  },
  ENTERPRISE: { workspaces: 50, documents: 5000, storageBytes: 53_687_091_200, queries: 50000 },
} as const;
