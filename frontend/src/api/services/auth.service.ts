import apiClient from '@/api/client';
import type { AuthResponse, User } from '@/api/types/auth';

export const authService = {
  login: (email: string, password: string) =>
    apiClient.post<{ data: AuthResponse }>('/auth/login', { email, password }),
  register: (email: string, password: string, fullName: string) =>
    apiClient.post('/auth/register', { email, password, fullName }),
  refresh: (refreshToken: string) =>
    apiClient.post<{ data: AuthResponse }>('/auth/refresh', { refreshToken }),
  me: () => apiClient.get<{ data: User }>('/auth/me'),
  logout: () => apiClient.post('/auth/logout'),
};
