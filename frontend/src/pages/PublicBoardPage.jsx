import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { toast } from 'sonner';
import { GitFork, Loader2, Plus, Search, SlidersHorizontal } from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';
import PublicLayout from '../components/PublicLayout';
import Modal from '../components/Modal';
import TiptapEditor from '../components/TiptapEditor';
import UpvoteButton from '../components/UpvoteButton';
import {
  CATEGORY_OPTIONS,
  FEEDBEAR_STATUS_FILTER_OPTIONS,
  issueLabelClass,
  parseLabels,
  sentimentBadgeClass,
  statusBadgeClass,
  statusEmoji,
  statusLabel,
  stripHtml,
} from '../utils/badges';

export default function PublicBoardPage() {
  const { slug } = useParams();
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();

  const [board, setBoard] = useState(null);
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [sort, setSort] = useState('votes');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [tagFilter, setTagFilter] = useState('ALL');
  const [search, setSearch] = useState('');

  const [submitOpen, setSubmitOpen] = useState(false);
  const [newTitle, setNewTitle] = useState('');
  const [newDescription, setNewDescription] = useState('');
  const [newCategory, setNewCategory] = useState('Feature');
  const [submitting, setSubmitting] = useState(false);
  const [votingId, setVotingId] = useState('');

  const loadBoard = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const apiStatus = statusFilter !== 'ALL' && statusFilter !== 'NOT_DONE' ? statusFilter : undefined;
      const res = await api.getBoard(slug, {
        sort,
        status: apiStatus,
        category: tagFilter !== 'ALL' && CATEGORY_OPTIONS.includes(tagFilter) ? tagFilter : undefined,
        q: search.trim() || undefined,
        size: 50,
      });
      setBoard(res.board);
      let list = res.feedback?.content || [];
      if (statusFilter === 'NOT_DONE') {
        list = list.filter((i) => i.status !== 'DONE' && i.status !== 'MERGED');
      }
      setItems(list);
    } catch (err) {
      setError(err.message || t('board.notFound'));
    } finally {
      setLoading(false);
    }
  }, [slug, sort, statusFilter, tagFilter, search, t]);

  useEffect(() => {
    const timer = setTimeout(loadBoard, search ? 220 : 0);
    return () => clearTimeout(timer);
  }, [loadBoard, search]);

  const availableTags = useMemo(() => {
    const set = new Set(CATEGORY_OPTIONS);
    items.forEach((i) => parseLabels(i.labels).forEach((lbl) => set.add(lbl)));
    return [...set];
  }, [items]);

  const filteredItems = useMemo(() => {
    if (tagFilter === 'ALL' || CATEGORY_OPTIONS.includes(tagFilter)) return items;
    return items.filter((i) => parseLabels(i.labels).some((l) => l.toLowerCase() === tagFilter.toLowerCase()));
  }, [items, tagFilter]);

  async function handleVote(itemId) {
    const target = items.find((i) => i.id === itemId);
    if (!target) return;
    const prevVoted = Boolean(target.votedByCurrentUser);
    const prevCount = target.voteCount;
    // Instant optimistic toggle
    setItems((prev) =>
      prev.map((item) =>
        item.id === itemId
          ? { ...item, votedByCurrentUser: !prevVoted, voteCount: Math.max(0, prevCount + (prevVoted ? -1 : 1)) }
          : item
      )
    );
    setVotingId(itemId);
    try {
      const res = await api.toggleVote(itemId);
      setItems((prev) =>
        prev.map((item) =>
          item.id === itemId
            ? { ...item, votedByCurrentUser: Boolean(res.voted), voteCount: res.voteCount }
            : item
        )
      );
      toast.success(res.voted ? 'Upvoted!' : 'Vote removed');
    } catch (err) {
      // Rollback on failure
      setItems((prev) =>
        prev.map((item) =>
          item.id === itemId
            ? { ...item, votedByCurrentUser: prevVoted, voteCount: prevCount }
            : item
        )
      );
      toast.error(err.message);
    } finally {
      setVotingId('');
    }
  }

  async function handleSubmitIdea(e) {
    e.preventDefault();
    const plain = stripHtml(newDescription);
    if (!newTitle.trim() || !plain) {
      toast.error('Please enter both a title and description.');
      return;
    }
    setSubmitting(true);
    try {
      const created = await api.submitFeedback({
        boardSlug: slug,
        title: newTitle.trim(),
        description: newDescription,
        category: newCategory,
      });
      setSubmitOpen(false);
      setNewTitle('');
      setNewDescription('');
      setNewCategory('Feature');
      if (created.approved === false) {
        toast.success('Submitted! Your idea is awaiting admin approval.');
      } else {
        toast.success(t('board.submittedSuccess'));
      }
      await loadBoard();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSubmitting(false);
    }
  }

  const canSubmit = board?.allowAnonymous || isAuthenticated;

  return (
    <PublicLayout board={board}>
      <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
        {/* Minimalist FeedBear Hero */}
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-8">
          <div>
            <span className="rr-micro text-[#0D9488]">Public Feedback Portal</span>
            <h1 className="mt-1 font-display text-3xl font-extrabold text-[#0F172A]">
              {board?.name || slug} Ideas
            </h1>
            <p className="mt-1 text-sm text-[#64748B]">
              Vote on features, track progress, and share what you need next.
            </p>
          </div>
          <button
            type="button"
            disabled={!canSubmit}
            onClick={() => setSubmitOpen(true)}
            className="rr-btn-primary shrink-0"
          >
            <Plus className="h-4 w-4" />
            {t('board.submitIdea')}
          </button>
        </div>

        {!canSubmit && board && (
          <div className="mb-5 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
            {t('board.anonymousDisabled')}
          </div>
        )}

        {/* FeedBear Filter & Sort Bar */}
        <div className="mb-6 flex flex-wrap items-center gap-2.5 rounded-2xl border border-[#E2E8F0] bg-white p-3 shadow-soft">
          <div className="relative flex-1 min-w-[200px]">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#94A3B8]" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder={t('board.searchPlaceholder')}
              className="w-full rounded-xl border border-[#E2E8F0] bg-[#F8FAFC] pl-9 pr-3 py-2 text-sm text-[#0F172A] placeholder:text-[#94A3B8] focus:bg-white focus:border-[#14B8A6] focus:outline-none transition"
            />
          </div>

          <div className="flex items-center gap-1.5">
            <SlidersHorizontal className="h-3.5 w-3.5 text-[#94A3B8] hidden sm:block" />
            <select
              aria-label="Sort feedback"
              value={sort}
              onChange={(e) => setSort(e.target.value)}
              className="rounded-xl border border-[#E2E8F0] bg-white px-3 py-2 text-xs font-semibold text-[#0F172A] focus:border-[#14B8A6] focus:outline-none"
            >
              <option value="votes">Most votes</option>
              <option value="trending">Trending</option>
              <option value="newest">Newest</option>
            </select>
          </div>

          <select
            aria-label="Filter by status"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="rounded-xl border border-[#E2E8F0] bg-white px-3 py-2 text-xs font-semibold text-[#0F172A] focus:border-[#14B8A6] focus:outline-none"
          >
            {FEEDBEAR_STATUS_FILTER_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.emoji ? `${opt.label} ${opt.emoji}` : opt.label}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by tag"
            value={tagFilter}
            onChange={(e) => setTagFilter(e.target.value)}
            className="rounded-xl border border-[#E2E8F0] bg-white px-3 py-2 text-xs font-semibold text-[#0F172A] focus:border-[#14B8A6] focus:outline-none"
          >
            <option value="ALL">All Tags</option>
            {availableTags.map((tag) => (
              <option key={tag} value={tag}>{tag}</option>
            ))}
          </select>
        </div>

        {/* Feedback Cards */}
        {loading ? (
          <div className="flex items-center justify-center py-20 text-sm text-[#64748B]">
            <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#14B8A6]" />
            {t('board.loading')}
          </div>
        ) : error ? (
          <div className="rounded-2xl border border-rose-200 bg-rose-50 px-5 py-6 text-center text-sm text-rose-700">
            {error}
          </div>
        ) : filteredItems.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-[#CBD5E1] bg-white px-6 py-14 text-center text-sm text-[#64748B]">
            <img src="/brand/icon-dark.png" alt="" className="mx-auto mb-3 h-10 w-10 object-contain opacity-30" />
            {t('board.empty')}
          </div>
        ) : (
          <div className="space-y-3">
            {filteredItems.map((item) => {
              const labels = parseLabels(item.labels);
              return (
                <article
                  key={item.id}
                  className="group flex items-start gap-4 rounded-2xl border border-[#E2E8F0] bg-white p-5 shadow-soft hover:border-[#CBD5E1] hover:shadow-card transition"
                >
                  <UpvoteButton
                    count={item.voteCount}
                    voted={Boolean(item.votedByCurrentUser)}
                    disabled={votingId === item.id}
                    onClick={() => handleVote(item.id)}
                  />

                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <Link
                        to={`/b/${slug}/item/${item.slug}`}
                        className="font-display text-base font-bold text-[#0F172A] group-hover:text-[#0D9488] transition"
                      >
                        {item.title}
                      </Link>
                      <span className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${statusBadgeClass(item.status)}`}>
                        <span>{statusEmoji(item.status)}</span>
                        <span>{statusLabel(item.status)}</span>
                      </span>
                    </div>

                    <p className="mt-1.5 line-clamp-2 text-sm text-[#64748B]">
                      {stripHtml(item.description)}
                    </p>

                    <div className="mt-3 flex flex-wrap items-center gap-2">
                      <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-[10px] font-semibold text-slate-600">
                        {item.category}
                      </span>
                      {item.sentimentTag && (
                        <span className={`rounded-md px-2 py-0.5 font-mono text-[10px] font-semibold ${sentimentBadgeClass(item.sentimentTag)}`}>
                          {item.sentimentTag}
                        </span>
                      )}
                      {labels.map((lbl) => (
                        <span key={lbl} className={`rounded-md px-2 py-0.5 font-mono text-[10px] font-semibold ${issueLabelClass(lbl)}`}>
                          {lbl}
                        </span>
                      ))}
                      {item.subIssueCount > 0 && (
                        <span className="inline-flex items-center gap-1 rounded-md border border-teal-200 bg-[#F0FDFA] px-2 py-0.5 font-mono text-[10px] font-semibold text-teal-700">
                          <GitFork className="h-3 w-3" /> {item.subIssueCount} sub-issue{item.subIssueCount === 1 ? '' : 's'}
                        </span>
                      )}
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </div>

      {/* Submit Idea Modal with Tiptap */}
      <Modal open={submitOpen} onClose={() => setSubmitOpen(false)} title={t('board.submitIdea')} maxWidth="max-w-2xl">
        <form onSubmit={handleSubmitIdea} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">{t('board.titleLabel')}</label>
            <input
              type="text"
              required
              value={newTitle}
              onChange={(e) => setNewTitle(e.target.value)}
              placeholder={t('board.titlePlaceholder')}
              className="rr-input"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">{t('board.categoryLabel')}</label>
            <select value={newCategory} onChange={(e) => setNewCategory(e.target.value)} className="rr-input">
              {CATEGORY_OPTIONS.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">{t('board.descriptionLabel')}</label>
            <TiptapEditor
              value={newDescription}
              onChange={setNewDescription}
              placeholder={t('board.descriptionPlaceholder')}
              minHeight="160px"
            />
          </div>
          <div className="flex items-center justify-end gap-2 pt-2">
            <button type="button" onClick={() => setSubmitOpen(false)} className="rr-btn-secondary">
              {t('board.cancel')}
            </button>
            <button type="submit" disabled={submitting} className="rr-btn-primary">
              {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
              {submitting ? t('board.submitting') : t('board.submit')}
            </button>
          </div>
        </form>
      </Modal>
    </PublicLayout>
  );
}
