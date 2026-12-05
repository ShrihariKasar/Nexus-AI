import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import { ROUTES } from '@/utils/constants';
import { RadarPulseLoader } from '@/components/ui/loaders';
import {
  AuthLayout,
  AuthTabs,
  LoginForm,
  extractAuthErrorMessage,
} from '@/components/auth';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();

  const [isLoading, setIsLoading] = useState(false);
  const [isConnecting, setIsConnecting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleLogin = async (email: string, password: string) => {
    setError(null);
    setIsLoading(true);
    try {
      await login(email, password);
      setIsConnecting(true);
      await new Promise((resolve) => setTimeout(resolve, 700));
      navigate(ROUTES.DASHBOARD);
    } catch (err: unknown) {
      setIsConnecting(false);
      setError(
        extractAuthErrorMessage(
          err,
          'Unable to sign in. Please verify your credentials.'
        )
      );
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <>
      {isConnecting && (
        <RadarPulseLoader
          fullScreen
          message="Connecting Nexus..."
          subMessage="Signing you into your workspace"
        />
      )}
      <AuthLayout>
        <AuthTabs activeTab="login" />
        <LoginForm onSubmit={handleLogin} isLoading={isLoading} error={error} />
      </AuthLayout>
    </>
  );
}
