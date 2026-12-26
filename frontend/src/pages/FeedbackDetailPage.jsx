import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { toast } from 'sonner';
import {
  ArrowLeft,
  CheckCircle2,
  Circle,
  GitFork,
  Image as ImageIcon,
  Loader2,
  MessageSquare,
  Plus,
  ShieldCheck,
} from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';
import PublicLayout from '../components/PublicLayout';
import UpvoteButton from '../components/UpvoteButton';
import {
  extractImages,
  formatDate,
  issueLabelClass,
  parseLabels,
  sentimentBadgeClass,
  statusBadgeClass,
  statusEmoji,
  statusLabel,
} from '../utils/badges';

export default function FeedbackDetailPage() {
  const { slug, itemSlug } = useParams();
  const { t } = useTranslation();
  const { isAuthenticated, user } = useAuth();

  const [board, setBoard] = useState(null);
  const [item, setItem] = useState(null);
  const [comments, setComments] = useState([]);
  const [subIssues, setSubIssues] = useState([]);
  const [loading, setLoading] = useState(true);
  const [voting, setVoting] = useState(false);

  const [authorName, setAuthorName] = useState('');
  const [commentBody, setCommentBody] = useState('');
  const [postingComment, setPostingComment] = useState(false);

  const [subTitle, setSubTitle] = useState('');
  const [subDesc, setSubDesc] = useState('');
  const [addingSub, setAddingSub] = useState(false);
  const [showSubForm, setShowSubForm] = useState(false);

  const loadDetail = useCallback(async () => {
    setLoading(true);
    try {
      const [boardRes, itemRes] = await Promise.all([
        api.getBoard(slug, { size: 1 }),
        api.getBoardItem(slug, itemSlug),
      ]);
      setBoard(boardRes.board);
      setItem(itemRes);
      const [cmtRes, subRes] = await Promise.all([
        api.getComments(itemRes.id),
        api.getSubIssues(itemRes.id),
      ]);
      setComments(cmtRes || []);
      setSubIssues(subRes || []);
    } catch (err) {
      toast.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [slug, itemSlug]);

  useEffect(() => {
    loadDetail();
  }, [loadDetail]);

  const images = useMemo(() => extractImages(item?.description || ''), [item?.description]);
  const doneSubCount = useMemo(() => subIssues.filter((s) => s.status === 'DONE').length, [subIssues]);
  const subPct = subIssues.length ? Math.round((doneSubCount / subIssues.length) * 100) : 0;

  async function handleVote() {
    if (!item) return;
    const prevVoted = Boolean(item.votedByCurrentUser);
    const prevCount = item.voteCount;
    setItem((prev) => ({
      ...prev,
      votedByCurrentUser: !prevVoted,
      voteCount: Math.max(0, prevCount + (prevVoted ? -1 : 1)),
    }));
    setVoting(true);
    try {
      const res = await api.toggleVote(item.id);
      setItem((prev) => ({ ...prev, votedByCurrentUser: Boolean(res.voted), voteCount: res.voteCount }));
      toast.success(res.voted ? 'Upvoted!' : 'Vote removed');
    } catch (err) {
      setItem((prev) => ({ ...prev, votedByCurrentUser: prevVoted, voteCount: prevCount }));
      toast.error(err.message);
    } finally {
      setVoting(false);
    }
  }

  async function handlePostComment(e) {
    e.preventDefault();
    if (!commentBody.trim() || !item) return;
    setPostingComment(true);
    try {
      const created = await api.postComment(item.id, {
        authorName: isAuthenticated ? user?.name : authorName.trim() || 'Anonymous',
        body: commentBody.trim(),
      });
      setComments((prev) => [...prev, created]);
      setCommentBody('');
      toast.success('Comment posted');
    } catch (err) {
      toast.error(err.message);
    } finally {
      setPostingComment(false);
    }
  }

  async function handleAddSubIssue(e) {
    e.preventDefault();
    if (!subTitle.trim() || !item) return;
    setAddingSub(true);
    try {
      const created = await api.createSubIssue(item.id, {
        title: subTitle.trim(),
        description: subDesc.trim() || `Sub-issue for "${item.title}"`,
        category: item.category || 'Feature',
      });
      setSubIssues((prev) => [...prev, created]);
      setSubTitle('');
      setSubDesc('');
      setShowSubForm(false);
      toast.success('Sub-issue added');
    } catch (err) {
      toast.error(err.message);
    } finally {
      setAddingSub(false);
    }
  }

  const canInteract = board?.allowAnonymous || isAuthenticated;

  return (
    <PublicLayout board={board}>
      <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
        <Link
          to={`/b/${slug}`}
          className="mb-6 inline-flex items-center gap-1.5 text-sm font-semibold text-[#64748B] hover:text-[#0F172A] transition"
        >
          <ArrowLeft className="h-4 w-4" />
          {t('detail.backToBoard')}
        </Link>

        {loading ? (
          <div className="flex items-center justify-center py-20 text-sm text-[#64748B]">
            <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#14B8A6]" /> Loading...
          </div>
        ) : !item ? (
          <div className="rounded-2xl border border-[#E2E8F0] bg-white p-10 text-center text-sm text-[#64748B]">
            Feedback item not found.
          </div>
        ) : (
          <div className="space-y-6">
            {/* Main Feedback Card with Tiptap Rich-Text Rendering */}
            <div className="rounded-3xl border border-[#E2E8F0] bg-white p-6 sm:p-8 shadow-soft">
              <div className="flex items-start gap-4">
                <UpvoteButton
                  count={item.voteCount}
                  voted={Boolean(item.votedByCurrentUser)}
                  disabled={voting}
                  onClick={handleVote}
                  size="lg"
                />

                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2 mb-2">
                    <span className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold ${statusBadgeClass(item.status)}`}>
                      <span>{statusEmoji(item.status)}</span>
                      <span>{statusLabel(item.status)}</span>
                    </span>
                    <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-[10px] font-semibold text-slate-600">
                      {item.category}
                    </span>
                    {item.sentimentTag && (
                      <span className={`rounded-md px-2 py-0.5 font-mono text-[10px] font-semibold ${sentimentBadgeClass(item.sentimentTag)}`}>
                        {item.sentimentTag}
                      </span>
                    )}
                    {parseLabels(item.labels).map((lbl) => (
                      <span key={lbl} className={`rounded-md px-2 py-0.5 font-mono text-[10px] font-semibold ${issueLabelClass(lbl)}`}>
                        {lbl}
                      </span>
                    ))}
                  </div>

                  <h1 className="font-display text-2xl sm:text-3xl font-extrabold text-[#0F172A]">
                    {item.title}
                  </h1>
                  <div className="mt-1.5 font-mono text-[11px] text-[#94A3B8]">
                    Created {formatDate(item.createdAt)}
                    {item.assignedTeamName ? ` • Team: ${item.assignedTeamName}` : ''}
                  </div>

                  <div
                    className="rr-prose mt-5 border-t border-[#F1F5F9] pt-5"
                    dangerouslySetInnerHTML={{ __html: item.description }}
                  />
                </div>
              </div>
            </div>

            {/* Attached Image Gallery */}
            {images.length > 0 && (
              <section className="rounded-2xl border border-[#E2E8F0] bg-white p-6 shadow-soft">
                <div className="mb-3 flex items-center gap-2 font-display text-sm font-bold text-[#0F172A]">
                  <ImageIcon className="h-4 w-4 text-[#14B8A6]" /> Attachments ({images.length})
                </div>
                <div className="grid gap-3 sm:grid-cols-2">
                  {images.map((src, idx) => (
                    <a
                      key={`${src}-${idx}`}
                      href={src}
                      target="_blank"
                      rel="noreferrer"
                      className="overflow-hidden rounded-xl border border-[#E2E8F0] hover:border-[#14B8A6] transition"
                    >
                      <img src={src} alt={`Attachment ${idx + 1}`} className="h-48 w-full object-cover" />
                    </a>
                  ))}
                </div>
              </section>
            )}

            {/* Sub-Issues Section with Live Completion Progress Bar */}
            {!item.parentFeedbackId && (
              <section className="rounded-2xl border border-[#E2E8F0] bg-white p-6 shadow-soft">
                <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
                  <div className="flex items-center gap-2">
                    <GitFork className="h-4 w-4 text-[#14B8A6]" />
                    <h2 className="font-display text-lg font-bold text-[#0F172A]">Sub-issues</h2>
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 font-mono text-[11px] font-bold text-[#0F172A]">
                      {doneSubCount}/{subIssues.length} Done
                    </span>
                  </div>
                  {canInteract && (
                    <button
                      type="button"
                      onClick={() => setShowSubForm((v) => !v)}
                      className="rr-btn-secondary !px-3 !py-1.5 !text-xs"
                    >
                      <Plus className="h-3.5 w-3.5" /> Add sub-issue
                    </button>
                  )}
                </div>

                {/* Progress Bar */}
                <div className="mb-4">
                  <div className="flex items-center justify-between text-xs text-[#64748B] mb-1">
                    <span>Completion progress</span>
                    <span className="font-mono font-bold text-[#0F172A]">{subPct}%</span>
                  </div>
                  <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
                    <div
                      className="h-full rounded-full bg-gradient-to-r from-[#00BFA6] to-[#0EA5E9] transition-all duration-500"
                      style={{ width: `${subPct}%` }}
                    />
                  </div>
                </div>

                {showSubForm && (
                  <form onSubmit={handleAddSubIssue} className="mb-4 space-y-3 rounded-xl border border-teal-200 bg-[#F0FDFA] p-4">
                    <input
                      type="text"
                      required
                      value={subTitle}
                      onChange={(e) => setSubTitle(e.target.value)}
                      placeholder="Sub-issue title (e.g. Fix mobile header alignment)"
                      className="rr-input"
                    />
                    <input
                      type="text"
                      value={subDesc}
                      onChange={(e) => setSubDesc(e.target.value)}
                      placeholder="Short details (optional)"
                      className="rr-input"
                    />
                    <div className="flex justify-end gap-2">
                      <button type="button" onClick={() => setShowSubForm(false)} className="rr-btn-secondary !px-3 !py-1.5 !text-xs">
                        Cancel
                      </button>
                      <button type="submit" disabled={addingSub} className="rr-btn-teal !px-3 !py-1.5 !text-xs">
                        {addingSub && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                        Create sub-issue
                      </button>
                    </div>
                  </form>
                )}

                {subIssues.length === 0 ? (
                  <p className="text-sm text-[#94A3B8]">
                    No sub-issues yet. Break this idea or bug into actionable tasks.
                  </p>
                ) : (
                  <div className="divide-y divide-[#F1F5F9] rounded-xl border border-[#E2E8F0]">
                    {subIssues.map((sub) => (
                      <div key={sub.id} className="flex items-center justify-between gap-3 px-4 py-3">
                        <div className="flex items-center gap-2.5 min-w-0">
                          {sub.status === 'DONE' ? (
                            <CheckCircle2 className="h-4 w-4 text-emerald-500 shrink-0" />
                          ) : (
                            <Circle className="h-4 w-4 text-slate-300 shrink-0" />
                          )}
                          <div className="min-w-0">
                            <div className={`text-sm font-semibold truncate ${sub.status === 'DONE' ? 'line-through text-slate-400' : 'text-[#0F172A]'}`}>
                              {sub.title}
                            </div>
                            {sub.description && (
                              <div className="text-xs text-[#64748B] truncate">{sub.description.replace(/<[^>]+>/g, '')}</div>
                            )}
                          </div>
                        </div>
                        <span className={`shrink-0 inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[10px] font-semibold ${statusBadgeClass(sub.status)}`}>
                          {statusEmoji(sub.status)} {statusLabel(sub.status)}
                        </span>
                      </div>
                    ))}
                  </div>
                )}
              </section>
            )}

            {/* Threaded Comments */}
            <section className="rounded-2xl border border-[#E2E8F0] bg-white p-6 shadow-soft">
              <div className="mb-4 flex items-center gap-2 font-display text-lg font-bold text-[#0F172A]">
                <MessageSquare className="h-4 w-4 text-[#14B8A6]" />
                {t('detail.comments')} ({comments.length})
              </div>

              {comments.length === 0 ? (
                <p className="mb-5 text-sm text-[#94A3B8]">{t('detail.noComments')}</p>
              ) : (
                <div className="mb-6 space-y-3">
                  {comments.map((c) => (
                    <div
                      key={c.id}
                      className={`rounded-xl border p-4 ${
                        c.official ? 'border-teal-200 bg-[#F0FDFA]' : 'border-[#E2E8F0] bg-[#F8FAFC]'
                      }`}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-2">
                          <span className="text-sm font-semibold text-[#0F172A]">{c.authorName}</span>
                          {c.official && (
                            <span className="inline-flex items-center gap-1 rounded-full bg-[#111827] px-2 py-0.5 text-[10px] font-semibold text-teal-300">
                              <ShieldCheck className="h-3 w-3" /> {t('detail.official')}
                            </span>
                          )}
                        </div>
                        <span className="font-mono text-[10px] text-[#94A3B8]">{formatDate(c.createdAt)}</span>
                      </div>
                      <p className="mt-2 whitespace-pre-wrap text-sm text-[#334155]">{c.body}</p>
                    </div>
                  ))}
                </div>
              )}

              {canInteract ? (
                <form onSubmit={handlePostComment} className="space-y-3 border-t border-[#F1F5F9] pt-4">
                  {!isAuthenticated && (
                    <input
                      type="text"
                      value={authorName}
                      onChange={(e) => setAuthorName(e.target.value)}
                      placeholder={t('detail.yourName')}
                      className="rr-input max-w-xs"
                    />
                  )}
                  <textarea
                    rows={3}
                    required
                    value={commentBody}
                    onChange={(e) => setCommentBody(e.target.value)}
                    placeholder={t('detail.commentPlaceholder')}
                    className="rr-input"
                  />
                  <div className="flex justify-end">
                    <button type="submit" disabled={postingComment} className="rr-btn-primary">
                      {postingComment && <Loader2 className="h-4 w-4 animate-spin" />}
                      {postingComment ? t('detail.posting') : t('detail.postComment')}
                    </button>
                  </div>
                </form>
              ) : (
                <p className="text-sm text-[#64748B]">{t('detail.anonymousCommentDisabled')}</p>
              )}
            </section>
          </div>
        )}
      </div>
    </PublicLayout>
  );
}
