import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import { ROUTES } from '@/utils/constants';
import {
  AuthLayout,
  AuthTabs,
  RegisterForm,
  extractAuthErrorMessage,
} from '@/components/auth';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  const handleRegister = async (
    email: string,
    password: string,
    fullName: string,
    legal: { ageConfirmed: boolean; termsAccepted: boolean; privacyAccepted: boolean; termsVersion: string }
  ) => {
    setError(null);
    setSuccessMessage(null);
    setIsLoading(true);
    try {
      await register(email, password, fullName, legal);
      setSuccessMessage('Account created successfully. Redirecting to Sign In…');
      navigate(ROUTES.LOGIN);
    } catch (err: unknown) {
      setError(
        extractAuthErrorMessage(
          err,
          'Registration failed. Please verify your details and try again.'
        )
      );
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <AuthLayout>
      <AuthTabs activeTab="register" />
      <RegisterForm
        onSubmit={handleRegister}
        isLoading={isLoading}
        error={error}
        successMessage={successMessage}
      />
    </AuthLayout>
  );
}
