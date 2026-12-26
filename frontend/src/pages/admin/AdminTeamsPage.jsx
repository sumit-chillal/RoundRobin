import React, { useState } from 'react';
import { toast } from 'sonner';
import { Bell, Loader2, Mail, Plus, Send, Trash2, Users } from 'lucide-react';
import { api } from '../../api';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';

export default function AdminTeamsPage() {
  const { selectedBoard, teams, members, loadBoardData } = useAdminWorkspace();

  const [name, setName] = useState('');
  const [discordWebhookUrl, setDiscordWebhookUrl] = useState('');
  const [memberEmails, setMemberEmails] = useState('');
  const [creating, setCreating] = useState(false);
  const [testingTeamId, setTestingTeamId] = useState('');

  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState('MEMBER');
  const [inviting, setInviting] = useState(false);

  async function handleCreateTeam(e) {
    e.preventDefault();
    if (!selectedBoard || !name.trim()) return;
    setCreating(true);
    try {
      await api.createTeam(selectedBoard.id, {
        name: name.trim(),
        discordWebhookUrl: discordWebhookUrl.trim() || null,
        memberEmails: memberEmails.trim() || null,
      });
      setName('');
      setDiscordWebhookUrl('');
      setMemberEmails('');
      toast.success('Resolving team created!');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setCreating(false);
    }
  }

  async function handleDeleteTeam(teamId) {
    if (!selectedBoard) return;
    if (!window.confirm('Delete this team? Assigned issues will become unassigned.')) return;
    try {
      await api.deleteTeam(selectedBoard.id, teamId);
      toast.success('Team deleted');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function handleTestBroadcast(team) {
    if (!team.discordWebhookUrl) {
      toast.info(`No Discord webhook URL configured for "${team.name}". Emails will still send to: ${team.memberEmails || 'none'}.`);
      return;
    }
    setTestingTeamId(team.id);
    try {
      // Create a temporary webhook, test it, then clean up — exercises the exact backend Discord delivery path
      const wh = await api.createWebhook(selectedBoard.id, {
        name: `Test: ${team.name}`,
        targetUrl: team.discordWebhookUrl,
        channelType: 'DISCORD',
        events: 'STATUS_CHANGED',
      });
      const res = await api.testWebhook(wh.id);
      await api.deleteWebhook(wh.id);
      if (res.delivered) {
        toast.success(`Broadcast test succeeded (HTTP ${res.statusCode})`);
      } else {
        toast.error(`Broadcast test failed: ${res.message}`);
      }
    } catch (err) {
      toast.error(err.message);
    } finally {
      setTestingTeamId('');
    }
  }

  async function handleInvite(e) {
    e.preventDefault();
    if (!selectedBoard || !inviteEmail.trim()) return;
    setInviting(true);
    try {
      await api.inviteMember({
        boardId: selectedBoard.id,
        email: inviteEmail.trim(),
        role: inviteRole,
      });
      setInviteEmail('');
      toast.success('Invite email sent via Mailpit!');
    } catch (err) {
      toast.error(err.message);
    } finally {
      setInviting(false);
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <span className="rr-micro text-[#0D9488]">Resolution Broadcasts & Collaborators</span>
        <h1 className="mt-1 font-display text-2xl sm:text-3xl font-extrabold text-[#0F172A]">Teams</h1>
      </div>

      {/* Create Resolving Team */}
      <section className="rounded-3xl border border-[#E2E8F0] bg-white p-6 shadow-soft">
        <h2 className="font-display text-lg font-bold text-[#0F172A] mb-1 flex items-center gap-2">
          <Bell className="h-4 w-4 text-[#14B8A6]" /> Add Resolving Team
        </h2>
        <p className="text-xs text-[#64748B] mb-4">
          When an issue assigned to a team transitions to <strong className="text-emerald-700">DONE</strong>, RoundRobin broadcasts an emerald-green Discord embed and emails every member + voter.
        </p>

        <form onSubmit={handleCreateTeam} className="grid gap-3 md:grid-cols-12">
          <input
            type="text"
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Team name (e.g. Frontend, Platform)"
            className="rr-input md:col-span-3"
          />
          <input
            type="url"
            value={discordWebhookUrl}
            onChange={(e) => setDiscordWebhookUrl(e.target.value)}
            placeholder="Discord webhook URL (optional)"
            className="rr-input md:col-span-4"
          />
          <input
            type="text"
            value={memberEmails}
            onChange={(e) => setMemberEmails(e.target.value)}
            placeholder="Member emails (comma-separated)"
            className="rr-input md:col-span-3"
          />
          <button type="submit" disabled={creating} className="rr-btn-primary md:col-span-2">
            {creating ? <Loader2 className="h-4 w-4 animate-spin" /> : <Plus className="h-4 w-4" />}
            Add Team
          </button>
        </form>
      </section>

      {/* Team Cards */}
      <section className="grid gap-4 md:grid-cols-2">
        {teams.length === 0 ? (
          <div className="md:col-span-2 rounded-2xl border border-dashed border-[#CBD5E1] bg-white p-10 text-center text-sm text-[#94A3B8]">
            No resolving teams yet. Create one above to route resolution broadcasts.
          </div>
        ) : (
          teams.map((team) => (
            <div key={team.id} className="rounded-2xl border border-[#E2E8F0] bg-white p-5 shadow-soft flex flex-col justify-between gap-4">
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2.5">
                    <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[#F0FDFA] text-[#0D9488] font-bold text-sm">
                      {team.name.slice(0, 2).toUpperCase()}
                    </span>
                    <div>
                      <h3 className="font-display text-base font-bold text-[#0F172A]">{team.name}</h3>
                      <span className="font-mono text-[10px] text-[#94A3B8]">
                        {team.discordWebhookUrl ? 'Discord Connected' : 'Email Only'}
                      </span>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleDeleteTeam(team.id)}
                    className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600 transition"
                    title="Delete team"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>

                {team.discordWebhookUrl && (
                  <div className="mt-3 rounded-lg bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 py-1.5 font-mono text-[10px] text-[#64748B] truncate">
                    {team.discordWebhookUrl}
                  </div>
                )}

                <div className="mt-3 flex items-center gap-1.5 text-xs text-[#64748B]">
                  <Mail className="h-3.5 w-3.5 text-[#14B8A6] shrink-0" />
                  <span className="truncate">{team.memberEmails || 'No member emails configured'}</span>
                </div>
              </div>

              <button
                type="button"
                disabled={testingTeamId === team.id}
                onClick={() => handleTestBroadcast(team)}
                className="rr-btn-secondary w-full !py-2 !text-xs"
              >
                {testingTeamId === team.id ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Send className="h-3.5 w-3.5 text-[#14B8A6]" />}
                Test Team Broadcast
              </button>
            </div>
          ))
        )}
      </section>

      {/* Workspace Collaborator Invites */}
      <section className="rounded-3xl border border-[#E2E8F0] bg-white p-6 shadow-soft">
        <h2 className="font-display text-lg font-bold text-[#0F172A] mb-3 flex items-center gap-2">
          <Users className="h-4 w-4 text-[#0EA5E9]" /> Invite Board Collaborator
        </h2>
        <form onSubmit={handleInvite} className="flex flex-wrap gap-2.5 mb-5">
          <input
            type="email"
            required
            value={inviteEmail}
            onChange={(e) => setInviteEmail(e.target.value)}
            placeholder="teammate@company.com"
            className="rr-input flex-1 min-w-[220px]"
          />
          <select value={inviteRole} onChange={(e) => setInviteRole(e.target.value)} className="rr-input w-36">
            <option value="MEMBER">MEMBER</option>
            <option value="ADMIN">ADMIN</option>
          </select>
          <button type="submit" disabled={inviting} className="rr-btn-primary">
            {inviting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Mail className="h-4 w-4" />}
            Send Invite
          </button>
        </form>

        <div className="divide-y divide-[#F1F5F9] rounded-xl border border-[#E2E8F0]">
          {members.length === 0 ? (
            <div className="px-4 py-6 text-center text-xs text-[#94A3B8]">No board members listed yet.</div>
          ) : (
            members.map((m) => (
              <div key={m.userId} className="flex items-center justify-between px-4 py-3 text-xs">
                <div>
                  <div className="font-semibold text-[#0F172A]">{m.name}</div>
                  <div className="font-mono text-[10px] text-[#94A3B8]">{m.email}</div>
                </div>
                <span className="rounded-full bg-[#EFF6FF] border border-sky-200 px-2.5 py-0.5 font-mono text-[10px] font-bold text-sky-700">
                  {m.role}
                </span>
              </div>
            ))
          )}
        </div>
      </section>
    </div>
  );
}
