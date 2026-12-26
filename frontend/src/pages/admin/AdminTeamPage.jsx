import React, { useState } from 'react';
import { toast } from 'sonner';
import { Copy, MailPlus, Trash2, Users } from 'lucide-react';
import { api } from '../../api';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';
import { formatDate } from '../../utils/badges';

export default function AdminTeamPage() {
  const { selectedBoard, members, pendingInvites, addSentInvite, loadBoardData } = useAdminWorkspace();
  const [email, setEmail] = useState('');
  const [role, setRole] = useState('MEMBER');
  const [sending, setSending] = useState(false);

  const handleInvite = async (e) => {
    e.preventDefault();
    if (!selectedBoard) return;
    setSending(true);
    try {
      const invite = await api.inviteMember({
        boardId: selectedBoard.id,
        email,
        role,
      });
      addSentInvite(invite);
      toast.success(`Invitation email sent to ${invite.email}!`);
      setEmail('');
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSending(false);
    }
  };

  const handleRemove = async (member) => {
    try {
      await api.removeMember(member.userId, selectedBoard.id);
      toast.success(`Removed ${member.email} from ${selectedBoard.name}`);
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const copyInviteLink = async (token) => {
    const url = `${window.location.origin}/accept-invite?token=${token}`;
    try {
      await navigator.clipboard.writeText(url);
      toast.success('Invite link copied!');
    } catch {
      toast.error('Copy failed.');
    }
  };

  return (
    <div className="space-y-6 animate-fade-in-up">
      <div>
        <span className="rr-micro">Access Control</span>
        <h1 className="mt-1 font-display text-2xl font-bold text-zinc-900 dark:text-white">
          Team Members & Invites
        </h1>
      </div>

      {/* Invite Form */}
      <div className="rr-surface p-5">
        <h2 className="font-display text-sm font-bold mb-3">Invite a Teammate</h2>
        <form onSubmit={handleInvite} className="grid gap-3 sm:grid-cols-12 items-end">
          <div className="sm:col-span-6">
            <label className="mb-1 block text-xs font-medium" htmlFor="invite-email">
              Email address
            </label>
            <input
              id="invite-email"
              type="email"
              className="rr-input"
              required
              placeholder="teammate@company.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>
          <div className="sm:col-span-3">
            <label className="mb-1 block text-xs font-medium" htmlFor="invite-role">
              Role
            </label>
            <select
              id="invite-role"
              className="rr-input"
              value={role}
              onChange={(e) => setRole(e.target.value)}
            >
              <option value="MEMBER">MEMBER</option>
              <option value="ADMIN">ADMIN</option>
            </select>
          </div>
          <div className="sm:col-span-3">
            <button type="submit" className="rr-btn-primary w-full py-2" disabled={sending}>
              <MailPlus className="h-4 w-4" />
              {sending ? 'Sending...' : 'Send Invite'}
            </button>
          </div>
        </form>
        <p className="mt-2.5 text-xs text-zinc-500">
          Emails are delivered via local Mailpit (<span className="font-mono">http://localhost:8025</span>).
        </p>
      </div>

      {/* Pending Invites (sent in current session) */}
      {pendingInvites.length > 0 && (
        <div className="rr-surface overflow-hidden">
          <div className="border-b border-zinc-200/80 dark:border-white/[0.06] px-5 py-3">
            <h2 className="font-display text-sm font-bold">Recently Sent Invites</h2>
          </div>
          <div className="divide-y divide-zinc-200/60 dark:divide-white/[0.05]">
            {pendingInvites.map((inv) => (
              <div key={inv.id} className="flex flex-wrap items-center justify-between gap-2 px-5 py-3 text-sm">
                <div>
                  <span className="font-medium text-zinc-900 dark:text-zinc-100">{inv.email}</span>
                  <span className="ml-2 rounded bg-amber-500/10 px-2 py-0.5 font-mono text-[10px] font-semibold text-amber-500">
                    {inv.status}
                  </span>
                  <span className="ml-2 rounded bg-zinc-500/10 px-2 py-0.5 font-mono text-[10px]">
                    {inv.role}
                  </span>
                </div>
                <button type="button" className="rr-btn-secondary py-1 px-2.5 text-xs" onClick={() => copyInviteLink(inv.token)}>
                  <Copy className="h-3.5 w-3.5" />
                  Copy Link
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Active Board Members */}
      <div className="rr-surface overflow-hidden">
        <div className="flex items-center gap-2 border-b border-zinc-200/80 dark:border-white/[0.06] px-5 py-3.5">
          <Users className="h-4 w-4 text-[#6E56CF]" />
          <h2 className="font-display text-sm font-bold">Active Members ({members.length})</h2>
        </div>
        <div className="divide-y divide-zinc-200/60 dark:divide-white/[0.05]">
          {members.map((m) => (
            <div key={m.id} className="flex items-center justify-between gap-3 px-5 py-3.5">
              <div className="min-w-0">
                <p className="font-medium text-sm text-zinc-900 dark:text-zinc-100 truncate">{m.name}</p>
                <p className="font-mono text-[11px] text-zinc-500 truncate">
                  {m.email} · joined {formatDate(m.joinedAt)}
                </p>
              </div>
              <div className="flex items-center gap-2">
                <span className="rounded-full bg-[#6E56CF]/12 px-2.5 py-0.5 font-mono text-[10px] font-semibold text-[#6E56CF] dark:text-[#C5B9FF]">
                  {m.role}
                </span>
                <button
                  type="button"
                  onClick={() => handleRemove(m)}
                  title="Remove member"
                  className="rounded-md p-1.5 text-zinc-400 hover:bg-red-500/15 hover:text-red-500 transition"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
          {members.length === 0 && (
            <p className="py-10 text-center text-sm text-zinc-500">No members assigned to this board yet.</p>
          )}
        </div>
      </div>
    </div>
  );
}
