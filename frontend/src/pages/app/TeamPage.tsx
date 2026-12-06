import { useState, useEffect } from 'react';
import { Users, UserPlus, Shield, Trash2, Mail } from 'lucide-react';
import { teamService, type TeamMember } from '@/api/services/team.service';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { Modal } from '@/components/ui/Modal';
import { ConfirmDeleteDialog } from '@/components/ui/ConfirmDeleteDialog';
import { Avatar } from '@/components/ui/Avatar';
import { useToast } from '@/contexts/ToastContext';
import { useWorkspace } from '@/hooks/useWorkspace';
import { Badge } from '@/components/ui/Badge';
import { Skeleton } from '@/components/ui/Skeleton';
import { formatDate } from '@/utils/format';

export default function TeamPage() {
  const toast = useToast();
  const { activeWorkspace } = useWorkspace();
  const isMemberOnly = activeWorkspace?.currentUserRole === 'MEMBER';
  const [members, setMembers] = useState<TeamMember[]>([]);
  const [loading, setLoading] = useState(true);
  const [isInviteOpen, setIsInviteOpen] = useState(false);
  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState<'MEMBER' | 'ADMIN'>('MEMBER');
  const [inviting, setInviting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [memberToRemove, setMemberToRemove] = useState<TeamMember | null>(null);
  const [removing, setRemoving] = useState(false);

  const fetchMembers = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await teamService.getMembers();
      setMembers(res.data.data || []);
    } catch {
      setError('Failed to fetch team members.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!isMemberOnly) {
      fetchMembers();
    } else {
      setLoading(false);
    }
  }, [isMemberOnly]);

  if (isMemberOnly) {
    return (
      <div className="max-w-2xl mx-auto mt-12 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card p-8 text-center space-y-3">
        <Shield className="w-10 h-10 text-primary mx-auto" />
        <h1 className="text-xl font-bold text-light-text dark:text-dark-text">
          Workspace Admin Access Required
        </h1>
        <p className="text-sm text-light-muted dark:text-dark-muted">
          Only workspace Owners and Admins can view and manage team members.
        </p>
      </div>
    );
  }

  const handleInvite = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!inviteEmail) return;

    try {
      setInviting(true);
      await teamService.invite(inviteEmail, inviteRole);
      setIsInviteOpen(false);
      toast.success('Collaborator added', `${inviteEmail} was added as ${inviteRole}.`);
      setInviteEmail('');
      fetchMembers();
    } catch (err: unknown) {
      const apiMsg = (err as { response?: { data?: { error?: { message?: string } } } })
        ?.response?.data?.error?.message;
      toast.error(
        'Invitation failed',
        apiMsg || 'Ensure the user is registered and backend is reachable.'
      );
    } finally {
      setInviting(false);
    }
  };

  const handleRoleChange = async (memberId: string, newRole: string) => {
    try {
      await teamService.updateRole(memberId, newRole);
      setMembers((prev) =>
        prev.map((m) =>
          m.id === memberId ? { ...m, role: newRole as 'OWNER' | 'ADMIN' | 'MEMBER' } : m
        )
      );
      toast.success('Role updated', `Member role changed to ${newRole}.`);
    } catch (err: unknown) {
      const apiMsg = (err as { response?: { data?: { error?: { message?: string } } } })
        ?.response?.data?.error?.message;
      toast.error('Role update failed', apiMsg || 'Failed to update member role.');
    }
  };

  const handleConfirmRemove = async () => {
    if (!memberToRemove || removing) return;
    const removedEmail = memberToRemove.email;
    try {
      setRemoving(true);
      await teamService.remove(memberToRemove.id);
      setMembers((prev) => prev.filter((m) => m.id !== memberToRemove.id));
      setMemberToRemove(null);
      toast.success('Member removed', `${removedEmail} no longer has workspace access.`);
    } catch {
      setError('Failed to remove team member.');
      toast.error('Removal failed', `Unable to remove ${removedEmail}.`);
      setMemberToRemove(null);
    } finally {
      setRemoving(false);
    }
  };

  const getRoleBadge = (role: string) => {
    switch (role) {
      case 'OWNER':
        return <Badge variant="info">Owner</Badge>;
      case 'ADMIN':
        return <Badge variant="warning">Admin</Badge>;
      default:
        return <Badge variant="default">Member</Badge>;
    }
  };

  return (
    <div className="space-y-6 max-w-5xl mx-auto">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-light-text dark:text-dark-text">
            Team & Permissions
          </h1>
          <p className="text-sm text-light-muted dark:text-dark-muted mt-1">
            Manage authorized workspace collaborators and configure role boundaries
          </p>
        </div>
        <Button onClick={() => setIsInviteOpen(true)} className="shrink-0">
          <UserPlus className="h-4 w-4 mr-1.5" /> Invite Member
        </Button>
      </div>

      {/* Member Table */}
      {loading ? (
        <div className="space-y-3">
          {[1, 2, 3].map((i) => (
            <Skeleton key={i} className="h-16 w-full rounded-xl" />
          ))}
        </div>
      ) : error && members.length === 0 ? (
        <div className="p-8 rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card text-center space-y-3">
          <Users className="h-10 w-10 text-light-muted dark:text-dark-muted mx-auto" />
          <h3 className="text-base font-bold text-light-text dark:text-dark-text">
            Team data unavailable
          </h3>
          <p className="text-xs text-light-muted dark:text-dark-muted max-w-sm mx-auto">
            {error}
          </p>
          <Button onClick={fetchMembers} size="sm" variant="outline">
            Retry
          </Button>
        </div>
      ) : (
        <div className="rounded-2xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card overflow-hidden shadow-sm">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs sm:text-sm">
              <thead>
                <tr className="border-b border-light-border dark:border-dark-border bg-light-elevated/50 dark:bg-dark-elevated/50 text-light-muted dark:text-dark-muted font-semibold uppercase tracking-wider text-[11px]">
                  <th className="py-3.5 px-4">Member</th>
                  <th className="py-3.5 px-4">Role</th>
                  <th className="py-3.5 px-4">Date Joined</th>
                  <th className="py-3.5 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-light-border dark:border-dark-border">
                {members.map((member) => (
                  <tr
                    key={member.id}
                    className="hover:bg-light-elevated/40 dark:hover:bg-dark-elevated/40 transition-colors"
                  >
                    <td className="py-3.5 px-4">
                      <div className="flex items-center gap-3">
                        <Avatar name={member.fullName} size="sm" />
                        <div>
                          <span className="font-semibold text-light-text dark:text-dark-text block">
                            {member.fullName}
                          </span>
                          <span className="text-xs text-light-muted dark:text-dark-muted">
                            {member.email}
                          </span>
                        </div>
                      </div>
                    </td>
                    <td className="py-3.5 px-4">{getRoleBadge(member.role)}</td>
                    <td className="py-3.5 px-4 text-light-muted dark:text-dark-muted">
                      {formatDate(member.joinedAt)}
                    </td>
                    <td className="py-3.5 px-4 text-right">
                      {member.role !== 'OWNER' && (
                        <div className="inline-flex items-center gap-2">
                          <select
                            value={member.role}
                            onChange={(e) => handleRoleChange(member.id, e.target.value)}
                            className="text-xs rounded-lg border border-light-border dark:border-dark-border bg-light-elevated dark:bg-dark-elevated px-2 py-1 text-light-text dark:text-dark-text focus:outline-none"
                          >
                            <option value="MEMBER">Member</option>
                            <option value="ADMIN">Admin</option>
                          </select>
                          <button
                            onClick={() => setMemberToRemove(member)}
                            className="p-1 rounded-md text-light-muted dark:text-dark-muted hover:text-red-500 hover:bg-light-elevated dark:hover:bg-dark-elevated transition-colors"
                            title="Remove Member"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Invite Modal */}
      <Modal
        open={isInviteOpen}
        onClose={() => setIsInviteOpen(false)}
        title="Invite New Collaborator"
      >
        <form onSubmit={handleInvite} className="space-y-4 pt-2">
          <div>
            <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
              Email Address *
            </label>
            <div className="relative">
              <Mail className="absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-light-muted dark:text-dark-muted" />
              <Input
                type="email"
                placeholder="colleague@company.com"
                value={inviteEmail}
                onChange={(e) => setInviteEmail(e.target.value)}
                className="pl-10"
                required
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-light-text dark:text-dark-text uppercase tracking-wider mb-2">
              Workspace Role
            </label>
            <div className="relative">
              <Shield className="absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-light-muted dark:text-dark-muted" />
              <select
                value={inviteRole}
                onChange={(e) => setInviteRole(e.target.value as 'MEMBER' | 'ADMIN')}
                className="w-full text-xs rounded-xl border border-light-border dark:border-dark-border bg-light-card dark:bg-dark-card pl-10 pr-3 py-2.5 text-light-text dark:text-dark-text focus:outline-none"
              >
                <option value="MEMBER">Member (Upload docs & ask AI questions)</option>
                <option value="ADMIN">Admin (Manage members & knowledge bases)</option>
              </select>
            </div>
          </div>

          <div className="flex justify-end gap-3 pt-3">
            <Button type="button" variant="outline" onClick={() => setIsInviteOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" isLoading={inviting}>
              Send Invitation
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDeleteDialog
        open={memberToRemove !== null}
        onClose={() => setMemberToRemove(null)}
        onConfirm={handleConfirmRemove}
        title={`Remove "${memberToRemove?.fullName || memberToRemove?.email || 'Member'}"?`}
        description="This immediately revokes the user's access to this workspace."
        impacts={[
          `Member: ${memberToRemove?.email ?? ''}`,
          `Role "${memberToRemove?.role ?? ''}" access will be revoked`,
        ]}
        acknowledgeLabel="I understand this user will lose workspace access immediately."
        confirmButtonLabel="Remove Member"
        isLoading={removing}
      />
    </div>
  );
}
