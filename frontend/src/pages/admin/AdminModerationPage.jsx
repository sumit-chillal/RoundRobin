import React, { useState } from 'react';
import { toast } from 'sonner';
import { Check, Download, Eye, EyeOff, GitMerge, ShieldAlert, Trash2, X } from 'lucide-react';
import { api } from '../../api';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';
import Modal from '../../components/Modal';
import { MODERATABLE_STATUS_OPTIONS, statusBadgeClass, statusEmoji, statusLabel, stripHtml } from '../../utils/badges';

export default function AdminModerationPage() {
  const { selectedBoard, items, moderationQueue, loadBoardData } = useAdminWorkspace();
  const [mergeSource, setMergeSource] = useState(null);
  const [mergeTargetId, setMergeTargetId] = useState('');

  async function handleApprove(id) {
    try {
      await api.approveFeedback(id);
      toast.success('Approved and published to public board');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function handleDelete(id) {
    if (!window.confirm('Permanently delete this feedback item?')) return;
    try {
      await api.deleteFeedback(id);
      toast.success('Feedback deleted');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function handleToggleVisibility(item) {
    try {
      const next = item.visibleOnRoadmap === false;
      await api.updateVisibility(item.id, next);
      toast.success(next ? 'Shown on public roadmap' : 'Hidden from public roadmap');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function handleToggleSpam(item) {
    try {
      await api.toggleSpam(item.id, !item.spam);
      toast.success(item.spam ? 'Unmarked as spam' : 'Marked as spam');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function handleStatusChange(id, status) {
    try {
      await api.updateFeedbackStatus(id, { status });
      toast.success(`Updated to ${statusLabel(status)}`);
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function handleMerge(e) {
    e.preventDefault();
    if (!mergeSource || !mergeTargetId) return;
    try {
      const res = await api.mergeFeedback(mergeSource.id, mergeTargetId);
      toast.success(`Merged! Transferred ${res.transferredVotes} vote(s), deduplicated ${res.deduplicatedVotes}.`);
      setMergeSource(null);
      setMergeTargetId('');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <span className="rr-micro text-[#0D9488]">FeedBear Moderation</span>
          <h1 className="mt-1 font-display text-2xl sm:text-3xl font-extrabold text-[#0F172A]">Moderation Queue & Ideas</h1>
        </div>
        {selectedBoard && (
          <button
            type="button"
            onClick={() => api.downloadCsv(selectedBoard.id, selectedBoard.slug).then(() => toast.success('CSV exported')).catch((e) => toast.error(e.message))}
            className="rr-btn-secondary !py-2 !px-3.5 !text-xs"
          >
            <Download className="h-3.5 w-3.5" /> Export CSV
          </button>
        )}
      </div>

      {/* Pending Approval Queue */}
      <section className="rounded-2xl border border-[#E2E8F0] bg-white p-5 shadow-soft">
        <div className="flex items-center justify-between mb-4">
          <h2 className="font-display text-base font-bold text-[#0F172A]">
            Pending Approval ({moderationQueue.length})
          </h2>
          <span className="font-mono text-[10px] text-[#64748B]">
            requireApproval: {selectedBoard?.requireApproval ? 'ON' : 'OFF'}
          </span>
        </div>

        {moderationQueue.length === 0 ? (
          <div className="rounded-xl border border-dashed border-[#CBD5E1] py-8 text-center text-sm text-[#94A3B8]">
            Queue is clear — all submissions are reviewed.
          </div>
        ) : (
          <div className="space-y-2.5">
            {moderationQueue.map((item) => (
              <div key={item.id} className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-amber-200 bg-amber-50/50 p-4">
                <div className="min-w-0 flex-1">
                  <div className="font-semibold text-[#0F172A]">{item.title}</div>
                  <p className="mt-0.5 line-clamp-1 text-xs text-[#64748B]">{stripHtml(item.description)}</p>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => handleApprove(item.id)}
                    className="inline-flex items-center gap-1 rounded-xl bg-emerald-600 hover:bg-emerald-700 px-3 py-1.5 text-xs font-semibold text-white transition"
                    title="Approve"
                  >
                    <Check className="h-3.5 w-3.5" /> Approve
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDelete(item.id)}
                    className="inline-flex items-center gap-1 rounded-xl border border-rose-200 bg-rose-50 hover:bg-rose-100 px-3 py-1.5 text-xs font-semibold text-rose-700 transition"
                    title="Reject & Delete"
                  >
                    <X className="h-3.5 w-3.5" /> Reject
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* All Ideas Table */}
      <section className="overflow-hidden rounded-2xl border border-[#E2E8F0] bg-white shadow-soft">
        <div className="overflow-x-auto">
          <table className="w-full min-w-[820px] text-left text-xs">
            <thead>
              <tr className="border-b border-[#E2E8F0] bg-[#F8FAFC] font-mono text-[10px] uppercase tracking-wider text-[#64748B]">
                <th className="px-4 py-3">Idea</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-center">Votes</th>
                <th className="px-4 py-3 text-center">Roadmap</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#F1F5F9]">
              {items.map((item) => (
                <tr key={item.id} className={item.spam ? 'bg-rose-50/40' : 'hover:bg-[#F8FAFC]'}>
                  <td className="px-4 py-3">
                    <div className="font-semibold text-[#0F172A]">{item.title}</div>
                    <div className="font-mono text-[10px] text-[#94A3B8]">
                      {item.category} • {item.sentimentTag}
                      {item.spam && ' • SPAM'}
                    </div>
                  </td>
                  <td className="px-4 py-3">
                    <select
                      disabled={item.status === 'MERGED'}
                      value={item.status}
                      onChange={(e) => handleStatusChange(item.id, e.target.value)}
                      className={`rounded-full px-2.5 py-1 text-[11px] font-semibold focus:outline-none ${statusBadgeClass(item.status)}`}
                    >
                      {item.status === 'MERGED' && <option value="MERGED">🔀 Merged</option>}
                      {MODERATABLE_STATUS_OPTIONS.map((s) => (
                        <option key={s} value={s}>{statusEmoji(s)} {statusLabel(s)}</option>
                      ))}
                    </select>
                  </td>
                  <td className="px-4 py-3 text-center font-mono font-bold text-[#0F172A]">{item.voteCount}</td>
                  <td className="px-4 py-3 text-center">
                    <button
                      type="button"
                      onClick={() => handleToggleVisibility(item)}
                      className={`inline-flex items-center gap-1 rounded-lg border px-2 py-1 text-[11px] font-semibold transition ${
                        item.visibleOnRoadmap !== false
                          ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                          : 'border-slate-200 bg-slate-100 text-slate-500'
                      }`}
                    >
                      {item.visibleOnRoadmap !== false ? <Eye className="h-3 w-3" /> : <EyeOff className="h-3 w-3" />}
                      {item.visibleOnRoadmap !== false ? 'Visible' : 'Hidden'}
                    </button>
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex items-center justify-end gap-1.5">
                      {item.status !== 'MERGED' && (
                        <button
                          type="button"
                          onClick={() => { setMergeSource(item); setMergeTargetId(''); }}
                          className="rounded-lg border border-[#E2E8F0] bg-white hover:bg-slate-50 p-1.5 text-[#475569]"
                          title="Merge duplicate"
                        >
                          <GitMerge className="h-3.5 w-3.5" />
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => handleToggleSpam(item)}
                        className="rounded-lg border border-[#E2E8F0] bg-white hover:bg-amber-50 p-1.5 text-amber-600"
                        title={item.spam ? 'Unmark spam' : 'Mark spam'}
                      >
                        <ShieldAlert className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDelete(item.id)}
                        className="rounded-lg border border-rose-200 bg-rose-50 hover:bg-rose-100 p-1.5 text-rose-600"
                        title="Delete permanently"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <Modal open={!!mergeSource} onClose={() => setMergeSource(null)} title="Merge Duplicate Ideas">
        {mergeSource && (
          <form onSubmit={handleMerge} className="space-y-4">
            <p className="text-sm text-[#64748B]">
              Merging <strong className="text-[#0F172A]">{mergeSource.title}</strong> transfers non-duplicate votes, comments, and re-parents any sub-issues to the selected target.
            </p>
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#334155]">Target Idea</label>
              <select required value={mergeTargetId} onChange={(e) => setMergeTargetId(e.target.value)} className="rr-input">
                <option value="">Choose target idea...</option>
                {items
                  .filter((i) => i.id !== mergeSource.id && i.status !== 'MERGED')
                  .map((i) => (
                    <option key={i.id} value={i.id}>{i.title} ({i.voteCount} votes)</option>
                  ))}
              </select>
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setMergeSource(null)} className="rr-btn-secondary">Cancel</button>
              <button type="submit" className="rr-btn-primary">Confirm Merge</button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  );
}
