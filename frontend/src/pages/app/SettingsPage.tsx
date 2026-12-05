import { useState, useEffect } from 'react';
import { User, Building, Lock, Palette, CheckCircle2, AlertCircle } from 'lucide-react';
import { useAuth } from '@/hooks/useAuth';
import { useWorkspace } from '@/hooks/useWorkspace';
import { useTheme } from '@/hooks/useTheme';
import { useToast } from '@/contexts/ToastContext';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Textarea } from '@/components/ui/Textarea';
import apiClient from '@/api/client';
import { workspaceService } from '@/api/services/workspace.service';

export default function SettingsPage() {
  const { user } = useAuth();
  const { activeWorkspace, refresh: refreshWorkspaces } = useWorkspace();
  const { theme, setTheme } = useTheme();
  const toast = useToast();

  const [tab, setTab] = useState<'profile' | 'workspace' | 'security' | 'preferences'>('profile');

  // Profile form state
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [profileSaving, setProfileSaving] = useState(false);
  const [profileSuccess, setProfileSuccess] = useState(false);

  // Workspace form state
  const [wsName, setWsName] = useState(activeWorkspace?.name || '');
  const [wsDesc, setWsDesc] = useState(activeWorkspace?.description || '');
  const [wsSaving, setWsSaving] = useState(false);
  const [wsSuccess, setWsSuccess] = useState(false);

  // Security form state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [secSaving, setSecSaving] = useState(false);
  const [secError, setSecError] = useState<string | null>(null);
  const [secSuccess, setSecSuccess] = useState(false);

  useEffect(() => {
    if (user) setFullName(user.fullName);
  }, [user]);

  useEffect(() => {
    if (activeWorkspace) {
      setWsName(activeWorkspace.name);
      setWsDesc(activeWorkspace.description || '');
    }
  }, [activeWorkspace]);

  const handleProfileSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setProfileSaving(true);
    setProfileSuccess(false);
    try {
      await apiClient.put('/users/me', { fullName });
      setProfileSuccess(true);
      toast.success('Profile updated', 'Your display name has been saved.');
      setTimeout(() => setProfileSuccess(false), 3000);
    } catch {
      toast.error('Update failed', 'Could not update profile information.');
    } finally {
      setProfileSaving(false);
    }
  };

  const handleWorkspaceSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeWorkspace) return;
    setWsSaving(true);
    setWsSuccess(false);
    try {
      await workspaceService.update(activeWorkspace.id, { name: wsName, description: wsDesc });
      setWsSuccess(true);
      refreshWorkspaces();
      toast.success('Workspace updated', 'Workspace details have been saved.');
      setTimeout(() => setWsSuccess(false), 3000);
    } catch {
      toast.error('Update failed', 'Could not update workspace.');
    } finally {
      setWsSaving(false);
    }
  };

  const handlePasswordChange = async (e: React.FormEvent) => {
    e.preventDefault();
    setSecError(null);
    setSecSuccess(false);

    if (newPassword !== confirmPassword) {
      setSecError('New passwords do not match.');
      return;
    }
    if (newPassword.length < 8) {
      setSecError('New password must be at least 8 characters long.');
      return;
    }

    setSecSaving(true);
    try {
      await apiClient.post('/auth/change-password', { currentPassword, newPassword });
      setSecSuccess(true);
      toast.success('Password changed', 'Your account password has been updated.');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setTimeout(() => setSecSuccess(false), 3000);
    } catch {
      const msg = 'Failed to change password. Please verify your current password.';
      setSecError(msg);
      toast.error('Password update failed', msg);
    } finally {
      setSecSaving(false);
    }
  };

  const tabs = [
    { id: 'profile', label: 'My Profile', icon: User },
    { id: 'workspace', label: 'Workspace Details', icon: Building },
    { id: 'security', label: 'Security & Auth', icon: Lock },
    { id: 'preferences', label: 'Preferences', icon: Palette },
  ] as const;

  return (
    <div className="space-y-6 max-w-4xl mx-auto">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-light-text dark:text-dark-text">
          Settings
        </h1>
        <p className="text-sm text-light-muted dark:text-dark-muted mt-1">
          Manage your personal credentials, workspace metadata, and interface configuration
        </p>
      </div>

      {/* Tabs list */}
      <div className="flex border-b border-light-border dark:border-dark-border gap-2 overflow-x-auto">
        {tabs.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            onClick={() => setTab(id)}
            className={`flex items-center gap-2 px-4 py-3 text-xs sm:text-sm font-semibold border-b-2 transition-colors whitespace-nowrap ${
              tab === id
                ? 'border-primary text-primary'
                : 'border-transparent text-light-muted dark:text-dark-muted hover:text-light-text dark:hover:text-dark-text'
            }`}
          >
            <Icon className="h-4 w-4" />
            <span>{label}</span>
          </button>
        ))}
      </div>

      {/* Tab Panels */}
      <div className="rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-6 sm:p-8 shadow-sm">
        {tab === 'profile' && (
          <form onSubmit={handleProfileSave} className="space-y-5 max-w-lg">
            <div>
              <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
                Full Name
              </label>
              <Input
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                required
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
                Email Address
              </label>
              <Input value={user?.email || ''} disabled className="opacity-70 cursor-not-allowed" />
              <p className="text-[11px] text-light-muted dark:text-dark-muted mt-1">
                Email is tied to your organization identity and cannot be changed directly.
              </p>
            </div>

            {profileSuccess && (
              <div className="flex items-center gap-2 text-xs text-success">
                <CheckCircle2 className="h-4 w-4" />
                <span>Profile updated successfully!</span>
              </div>
            )}

            <Button type="submit" isLoading={profileSaving}>
              Save Profile Changes
            </Button>
          </form>
        )}

        {tab === 'workspace' && (
          <form onSubmit={handleWorkspaceSave} className="space-y-5 max-w-lg">
            <div>
              <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
                Workspace Name
              </label>
              <Input
                value={wsName}
                onChange={(e) => setWsName(e.target.value)}
                required
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
                Description
              </label>
              <Textarea
                value={wsDesc}
                onChange={(e) => setWsDesc(e.target.value)}
                rows={3}
                placeholder="Brief summary of this workspace purpose..."
              />
            </div>

            {wsSuccess && (
              <div className="flex items-center gap-2 text-xs text-success">
                <CheckCircle2 className="h-4 w-4" />
                <span>Workspace saved successfully!</span>
              </div>
            )}

            <Button type="submit" isLoading={wsSaving}>
              Update Workspace
            </Button>
          </form>
        )}

        {tab === 'security' && (
          <form onSubmit={handlePasswordChange} className="space-y-5 max-w-lg">
            {secError && (
              <div className="flex items-center gap-2 p-3 rounded-xl bg-red-500/10 text-red-500 text-xs">
                <AlertCircle className="h-4 w-4 shrink-0" />
                <span>{secError}</span>
              </div>
            )}

            {secSuccess && (
              <div className="flex items-center gap-2 text-xs text-success">
                <CheckCircle2 className="h-4 w-4" />
                <span>Password changed successfully!</span>
              </div>
            )}

            <div>
              <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
                Current Password
              </label>
              <Input
                type="password"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                required
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
                New Password
              </label>
              <Input
                type="password"
                placeholder="Min. 8 characters"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
                Confirm New Password
              </label>
              <Input
                type="password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required
              />
            </div>

            <Button type="submit" isLoading={secSaving}>
              Change Password
            </Button>
          </form>
        )}

        {tab === 'preferences' && (
          <div className="space-y-6 max-w-lg">
            <div>
              <h3 className="text-sm font-bold text-light-text dark:text-dark-text mb-1">
                Visual Theme
              </h3>
              <p className="text-xs text-light-muted dark:text-dark-muted mb-4">
                Choose how Nexus appears on your workstation.
              </p>

              <div className="grid grid-cols-3 gap-3">
                {[
                  { id: 'light', label: 'Light' },
                  { id: 'dark', label: 'Dark' },
                  { id: 'system', label: 'System' },
                ].map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setTheme(item.id as 'light' | 'dark' | 'system')}
                    className={`p-3 rounded-xl border text-xs font-semibold transition-all ${
                      theme === item.id
                        ? 'border-primary bg-primary/10 text-primary'
                        : 'border-light-border dark:border-dark-border text-light-muted dark:text-dark-muted hover:border-primary/50'
                    }`}
                  >
                    {item.label}
                  </button>
                ))}
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
