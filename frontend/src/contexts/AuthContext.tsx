import React, { createContext, useContext, useEffect, useState } from 'react';
import type { User } from '@/api/types/auth';
import { clearTokens, getAccessToken, setTokens } from '@/api/client';
import apiClient from '@/api/client';

interface AuthCtx {
  user: User | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
  register: (
    email: string,
    password: string,
    fullName: string,
    legal?: { ageConfirmed: boolean; termsAccepted: boolean; privacyAccepted: boolean; termsVersion?: string }
  ) => Promise<void>;
}

const AuthContext = createContext<AuthCtx | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    const token = getAccessToken();
    if (token) {
      apiClient
        .get('/auth/me')
        .then(res => setUser(res.data.data))
        .catch(() => clearTokens())
        .finally(() => setIsLoading(false));
    } else {
      setIsLoading(false);
    }
  }, []);

  const login = async (email: string, password: string) => {
    const { data } = await apiClient.post('/auth/login', { email, password });
    setTokens(data.data.accessToken, data.data.refreshToken);
    setUser(data.data.user);
  };

  const logout = () => {
    clearTokens();
    setUser(null);
    window.location.href = '/login';
  };

  const register = async (
    email: string,
    password: string,
    fullName: string,
    legal?: { ageConfirmed: boolean; termsAccepted: boolean; privacyAccepted: boolean; termsVersion?: string }
  ) => {
    await apiClient.post('/auth/register', {
      email,
      password,
      fullName,
      ageConfirmed: legal?.ageConfirmed ?? false,
      termsAccepted: legal?.termsAccepted ?? false,
      privacyAccepted: legal?.privacyAccepted ?? false,
      termsVersion: legal?.termsVersion ?? '2026-12',
    });
  };

  return (
    <AuthContext.Provider value={{ user, isAuthenticated: !!user, isLoading, login, logout, register }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
};
