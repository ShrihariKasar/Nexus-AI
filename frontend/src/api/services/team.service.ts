import apiClient from '@/api/client';

export interface TeamMember {
  id: string;
  fullName: string;
  email: string;
  role: 'OWNER' | 'ADMIN' | 'MEMBER';
  joinedAt: string;
  avatarUrl?: string;
}

export const teamService = {
  getMembers: () => apiClient.get<{ data: TeamMember[] }>('/team/members'),
  invite: (email: string, role: string) =>
    apiClient.post('/team/invite', { email, role }),
  updateRole: (memberId: string, role: string) =>
    apiClient.put(`/team/members/${memberId}/role`, { role }),
  remove: (memberId: string) => apiClient.delete(`/team/members/${memberId}`),
};
