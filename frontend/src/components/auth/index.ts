import axios from 'axios';

export { AuthButton } from './AuthButton';
export { AuthLayout } from './AuthLayout';
export { AuthTabs } from './AuthTabs';
export { KnowledgeNetworkBackground } from './KnowledgeNetworkBackground';
export { LoginForm } from './LoginForm';
export { NexusBrandPanel } from './NexusBrandPanel';
export { PasswordInput } from './PasswordInput';
export { PasswordStrengthIndicator, isPasswordStrong } from './PasswordStrengthIndicator';
export { RegisterForm } from './RegisterForm';

export function extractAuthErrorMessage(err: unknown, fallback: string): string {
  if (axios.isAxiosError(err)) {
    const apiMsg =
      (err.response?.data as { error?: { message?: string }; message?: string } | undefined)
        ?.error?.message ??
      (err.response?.data as { message?: string } | undefined)?.message;
    if (apiMsg && apiMsg.trim().length > 0) {
      return apiMsg;
    }
  }
  if (err instanceof Error && err.message) {
    return err.message;
  }
  return fallback;
}
