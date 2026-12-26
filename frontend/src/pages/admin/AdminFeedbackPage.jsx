import React, { useState } from 'react';
import { toast } from 'sonner';
import { Merge, ShieldAlert, Trash2 } from 'lucide-react';
import { api } from '../../api';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';
import Modal from '../../components/Modal';
import {
  MODERATABLE_STATUS_OPTIONS,
  STATUS_OPTIONS,
  sentimentBadgeClass,
  statusBadgeClass,
} from '../../utils/badges';

export default function AdminFeedbackPage() {
  const { items, loadBoardData } = useAdminWorkspace();
  const [mergeSource, setMergeSource] = useState(null);
  const [mergeTargetId, setMergeTargetId] = useState('');
  const [busyId, setBusyId] = useState(null);

  const handleStatusChange = async (itemId, status) => {
    setBusyId(itemId);
    try {
      await api.updateFeedbackStatus(itemId, { status });
      toast.success(`Status updated to ${status}`);
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusyId(null);
    }
  };

  const handleSpamToggle = async (item) => {
    setBusyId(item.id);
    try {
      await api.toggleSpam(item.id, !item.spam);
      toast.success(item.spam ? 'Removed spam flag' : 'Marked as spam & hidden');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (item) => {
    setBusyId(item.id);
    try {
      await api.deleteFeedback(item.id);
      toast.success(`Permanently deleted "${item.title}"`);
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusyId(null);
    }
  };

  const openMerge = (source) => {
    setMergeSource(source);
    const candidate = items.find((i) => i.id !== source.id && i.status !== 'MERGED');
    setMergeTargetId(candidate ? candidate.id : '');
  };

  const confirmMerge = async () => {
    if (!mergeSource || !mergeTargetId) return;
    setBusyId(mergeSource.id);
    try {
      const res = await api.mergeFeedback(mergeSource.id, mergeTargetId);
      toast.success(
        `Merged! ${res.transferredVotes} votes transferred (${res.deduplicatedVotes} dupes removed), ${res.transferredComments} comments moved.`
      );
      setMergeSource(null);
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusyId(null);
    }
  };

  const mergeCandidates = mergeSource
    ? items.filter((i) => i.id !== mergeSource.id && i.status !== 'MERGED')
    : [];

  return (
    <div className="space-y-5 animate-fade-in-up">
      <div className="flex flex-wrap items-end justify-between gap-2">
        <div>
          <span className="rr-micro">Moderation</span>
          <h1 className="mt-1 font-display text-2xl font-bold text-zinc-900 dark:text-white">
            Feedback Queue ({items.length})
          </h1>
        </div>
      </div>

      <div className="rr-surface overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-zinc-200/80 dark:border-white/[0.06] bg-[#F4F5F8] dark:bg-[#111317]">
              <tr>
                <th className="px-4 py-3 rr-micro">Feedback</th>
                <th className="px-3 py-3 rr-micro">Category</th>
                <th className="px-3 py-3 rr-micro">Sentiment</th>
                <th className="px-3 py-3 rr-micro text-center">Votes</th>
                <th className="px-3 py-3 rr-micro">Status</th>
                <th className="px-4 py-3 rr-micro text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-200/60 dark:divide-white/[0.05]">
              {items.map((item) => (
                <tr
                  key={item.id}
                  className={
                    item.spam
                      ? 'bg-red-500/5'
                      : item.status === 'MERGED'
                      ? 'opacity-60'
                      : 'hover:bg-zinc-50 dark:hover:bg-white/[0.02]'
                  }
                >
                  <td className="px-4 py-3 max-w-xs">
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-zinc-900 dark:text-zinc-100 truncate">{item.title}</span>
                      {item.spam && (
                        <span className="rounded bg-red-500/15 px-1.5 py-0.5 font-mono text-[10px] font-semibold text-red-500">
                          SPAM
                        </span>
                      )}
                    </div>
                    <p className="truncate text-xs text-zinc-500 mt-0.5">{item.description}</p>
                  </td>
                  <td className="px-3 py-3">
                    <span className="rounded border border-zinc-200 dark:border-white/[0.08] bg-zinc-50 dark:bg-white/[0.03] px-2 py-0.5 text-xs text-zinc-600 dark:text-zinc-300">
                      {item.category}
                    </span>
                  </td>
                  <td className="px-3 py-3">
                    <span className={`rounded-full px-2 py-0.5 font-mono text-[10px] font-medium whitespace-nowrap ${sentimentBadgeClass(item.sentimentTag)}`}>
                      {item.sentimentTag || 'NEUTRAL'}
                    </span>
                  </td>
                  <td className="px-3 py-3 text-center font-mono font-semibold">{item.voteCount}</td>
                  <td className="px-3 py-3">
                    <select
                      aria-label={`Status for ${item.title}`}
                      disabled={busyId === item.id || item.status === 'MERGED'}
                      value={item.status}
                      onChange={(e) => handleStatusChange(item.id, e.target.value)}
                      className={`rounded-md px-2 py-1 font-mono text-[11px] font-medium focus:outline-none focus:ring-2 focus:ring-[#6E56CF]/40 ${statusBadgeClass(item.status)}`}
                    >
                      {(item.status === 'MERGED' ? STATUS_OPTIONS : MODERATABLE_STATUS_OPTIONS).map((s) => (
                        <option key={s} value={s} className="bg-white dark:bg-[#16181D] text-zinc-900 dark:text-zinc-100">
                          {s}
                        </option>
                      ))}
                    </select>
                  </td>
                  <td className="px-4 py-3 text-right whitespace-nowrap">
                    <div className="inline-flex items-center gap-1">
                      <button
                        type="button"
                        disabled={busyId === item.id}
                        onClick={() => handleSpamToggle(item)}
                        title={item.spam ? 'Unmark Spam' : 'Mark Spam'}
                        className="rounded-md p-1.5 text-zinc-400 hover:bg-amber-500/10 hover:text-amber-500 transition"
                      >
                        <ShieldAlert className="h-4 w-4" />
                      </button>
                      <button
                        type="button"
                        disabled={busyId === item.id || item.status === 'MERGED' || items.length < 2}
                        onClick={() => openMerge(item)}
                        title="Merge Duplicate"
                        className="rounded-md p-1.5 text-zinc-400 hover:bg-[#6E56CF]/15 hover:text-[#6E56CF] transition disabled:opacity-40"
                      >
                        <Merge className="h-4 w-4" />
                      </button>
                      <button
                        type="button"
                        disabled={busyId === item.id}
                        onClick={() => handleDelete(item)}
                        title="Permanently Delete"
                        className="rounded-md p-1.5 text-zinc-400 hover:bg-red-500/15 hover:text-red-500 transition"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
              {items.length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-12 text-center text-zinc-500">
                    No feedback items yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {mergeSource && (
        <Modal
          title="Merge Duplicate Feedback"
          onClose={() => setMergeSource(null)}
          footer={
            <>
              <button type="button" className="rr-btn-secondary" onClick={() => setMergeSource(null)}>
                Cancel
              </button>
              <button
                type="button"
                className="rr-btn-primary"
                disabled={!mergeTargetId || busyId === mergeSource.id}
                onClick={confirmMerge}
              >
                Confirm Merge
              </button>
            </>
          }
        >
          <p className="mb-4 text-xs text-zinc-500 dark:text-zinc-400">
            Non-duplicate votes and all comments transfer atomically to the target item. Source is marked MERGED.
          </p>
          <div className="space-y-3">
            <div>
              <label className="mb-1 block text-xs font-medium">Source</label>
              <input className="rr-input opacity-70" value={mergeSource.title} disabled />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium" htmlFor="merge-target">
                Target
              </label>
              <select
                id="merge-target"
                className="rr-input"
                value={mergeTargetId}
                onChange={(e) => setMergeTargetId(e.target.value)}
              >
                {mergeCandidates.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.title} ({c.voteCount} votes · {c.status})
                  </option>
                ))}
              </select>
            </div>
          </div>
        </Modal>
      )}
    </div>
  );
}
