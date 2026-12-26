import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { toast } from 'sonner';
import {
  ExternalLink,
  ImagePlus,
  Loader2,
  Plus,
  Trash2,
  X,
  Zap,
} from 'lucide-react';
import { api } from '../api';
import UpvoteButton from '../components/UpvoteButton';
import {
  CATEGORY_OPTIONS,
  changelogLabelClass,
  formatDate,
  parseLabels,
  resolveUploadUrl,
  statusBadgeClass,
  statusEmoji,
  statusLabel,
  stripHtml,
} from '../utils/badges';

export default function EmbedPage() {
  const { slug } = useParams();
  const { t } = useTranslation();
  const fileInputRef = useRef(null);

  const [tab, setTab] = useState('feedback');
  const [board, setBoard] = useState(null);
  const [items, setItems] = useState([]);
  const [roadmap, setRoadmap] = useState({ planned: [], inProgress: [], completed: [] });
  const [announcements, setAnnouncements] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [showForm, setShowForm] = useState(false);
  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('Feature');
  const [description, setDescription] = useState('');
  const [attachments, setAttachments] = useState([]);
  const [uploading, setUploading] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [boardRes, roadmapRes, annRes] = await Promise.all([
        api.getBoard(slug, { sort: 'newest', size: 30 }),
        api.getRoadmap(slug),
        api.getAnnouncements(slug),
      ]);
      setBoard(boardRes.board);
      setItems(boardRes.feedback?.content || []);
      setRoadmap(roadmapRes || { planned: [], inProgress: [], completed: [] });
      setAnnouncements(annRes || []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [slug]);

  useEffect(() => {
    document.documentElement.classList.remove('dark');
    loadAll();
  }, [loadAll]);

  const handleVote = async (itemId) => {
    const target = items.find((i) => i.id === itemId);
    if (!target) return;
    const prevVoted = Boolean(target.votedByCurrentUser);
    const prevCount = target.voteCount;
    setItems((prev) =>
      prev.map((item) =>
        item.id === itemId
          ? { ...item, votedByCurrentUser: !prevVoted, voteCount: Math.max(0, prevCount + (prevVoted ? -1 : 1)) }
          : item
      )
    );
    try {
      const res = await api.toggleVote(itemId);
      setItems((prev) =>
        prev.map((item) =>
          item.id === itemId ? { ...item, votedByCurrentUser: Boolean(res.voted), voteCount: res.voteCount } : item
        )
      );
    } catch (err) {
      setItems((prev) =>
        prev.map((item) =>
          item.id === itemId ? { ...item, votedByCurrentUser: prevVoted, voteCount: prevCount } : item
        )
      );
      toast.error(err.message);
    }
  };

  const handleAttachImage = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setUploading(true);
    try {
      const uploaded = await api.uploadImage(file);
      const absoluteUrl = resolveUploadUrl(uploaded.url);
      setAttachments((prev) => [...prev, { name: file.name, url: absoluteUrl }]);
      toast.success('Image attached!');
    } catch (err) {
      toast.error(err.message);
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!title.trim() || !description.trim()) return;
    setSubmitting(true);
    try {
      const safeText = `<p>${description.trim().replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/\n/g, '<br/>')}</p>`;
      const imgHtml = attachments
        .map((a) => `<p><img src="${a.url}" alt="${a.name.replace(/"/g, '&quot;')}" /></p>`)
        .join('');
      await api.submitFeedback({
        boardSlug: slug,
        title: title.trim(),
        category,
        description: `${safeText}${imgHtml}`,
      });
      setTitle('');
      setDescription('');
      setCategory('Feature');
      setAttachments([]);
      setShowForm(false);
      toast.success('Feedback submitted!');
      await loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const brandColor = board?.brandColor && board.brandColor !== '#4F46E5' ? board.brandColor : '#00BFA6';

  return (
    <div className="flex h-screen flex-col bg-white text-[#0F172A] overflow-hidden text-sm">
      {/* Crisp SurveySparrow Header */}
      <div className="flex items-center justify-between border-b border-[#E2E8F0] bg-[#111827] px-4 py-3 text-white shrink-0">
        <div className="flex items-center gap-2.5 min-w-0">
          {board?.logoUrl ? (
            <img src={board.logoUrl} alt="" className="h-7 w-7 rounded-lg bg-white object-contain" />
          ) : (
            <span
              className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-xs font-extrabold text-white shadow-sm"
              style={{ backgroundColor: brandColor }}
            >
              <Zap className="h-3.5 w-3.5" />
            </span>
          )}
          <div className="min-w-0">
            <div className="truncate font-display text-sm font-bold leading-tight">{board?.name || slug}</div>
            <div className="font-mono text-[9px] uppercase tracking-wider text-teal-300">Feedback Widget</div>
          </div>
        </div>
        <a
          href={`${window.location.origin}/b/${slug}`}
          target="_blank"
          rel="noreferrer"
          className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-slate-300 hover:bg-white/10 hover:text-white transition"
          title="Open full board"
        >
          <ExternalLink className="h-3.5 w-3.5" />
        </a>
      </div>

      {/* Compact Tab Bar */}
      <div className="grid grid-cols-3 gap-1 border-b border-[#E2E8F0] bg-[#F8FAFC] p-1.5 text-xs font-semibold shrink-0">
        {[
          ['feedback', t('nav.feedback')],
          ['roadmap', t('nav.roadmap')],
          ['changelog', t('nav.changelog')],
        ].map(([key, label]) => (
          <button
            key={key}
            type="button"
            onClick={() => setTab(key)}
            className={`rounded-lg py-1.5 transition ${
              tab === key
                ? 'bg-white text-[#0F172A] shadow-sm border border-[#E2E8F0]'
                : 'text-[#64748B] hover:text-[#0F172A]'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {/* Body */}
      <div className="flex-1 overflow-y-auto p-3.5 space-y-2.5 bg-[#F8FAFC]">
        {loading && (
          <div className="flex items-center justify-center py-12 text-xs text-[#64748B]">
            <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#00BFA6]" />
            {t('board.loading')}
          </div>
        )}
        {!loading && error && (
          <p className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">{error}</p>
        )}

        {!loading && !error && tab === 'feedback' && (
          <>
            <div className="flex items-center justify-between px-0.5">
              <span className="font-mono text-[10px] font-semibold uppercase tracking-wider text-[#64748B]">
                {items.length} ideas
              </span>
              <button
                type="button"
                onClick={() => setShowForm((v) => !v)}
                className={`inline-flex items-center gap-1 rounded-xl px-3 py-1.5 text-xs font-semibold transition ${
                  showForm
                    ? 'border border-[#CBD5E1] bg-white text-[#0F172A]'
                    : 'bg-[#111827] text-white hover:bg-slate-800 shadow-sm'
                }`}
              >
                {showForm ? <X className="h-3.5 w-3.5" /> : <Plus className="h-3.5 w-3.5 text-[#14B8A6]" />}
                {showForm ? t('board.cancel') : t('board.submitIdea')}
              </button>
            </div>

            {showForm && (
              <form
                onSubmit={handleSubmit}
                className="space-y-2.5 rounded-2xl border border-[#E2E8F0] bg-white p-3.5 shadow-soft animate-fade-in-up"
              >
                <input
                  type="text"
                  required
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="Short, clear title..."
                  className="w-full rounded-xl border border-[#CBD5E1] bg-white px-3 py-2 text-xs text-[#0F172A] placeholder:text-[#94A3B8] focus:border-[#00BFA6] focus:outline-none"
                />
                <select
                  value={category}
                  onChange={(e) => setCategory(e.target.value)}
                  className="w-full rounded-xl border border-[#CBD5E1] bg-white px-3 py-2 text-xs font-medium text-[#0F172A] focus:border-[#00BFA6] focus:outline-none"
                >
                  {CATEGORY_OPTIONS.map((c) => (
                    <option key={c} value={c}>{c}</option>
                  ))}
                </select>
                <textarea
                  required
                  rows={3}
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="Describe the idea or bug..."
                  className="w-full rounded-xl border border-[#CBD5E1] bg-white px-3 py-2 text-xs text-[#0F172A] placeholder:text-[#94A3B8] focus:border-[#00BFA6] focus:outline-none resize-none"
                />

                {/* Attach Images (FeedBear style) */}
                <div className="space-y-2">
                  <div className="flex items-center justify-between gap-2">
                    <button
                      type="button"
                      disabled={uploading}
                      onClick={() => fileInputRef.current?.click()}
                      className="inline-flex items-center gap-1.5 rounded-xl border border-dashed border-[#CBD5E1] bg-[#F8FAFC] hover:border-[#00BFA6] hover:bg-[#F0FDFA] px-3 py-1.5 text-[11px] font-semibold text-[#475569] hover:text-[#0D9488] transition disabled:opacity-50"
                    >
                      {uploading ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <ImagePlus className="h-3.5 w-3.5 text-[#00BFA6]" />}
                      {uploading ? 'Uploading...' : 'Attach Images'}
                    </button>
                    <span className="font-mono text-[9px] text-[#94A3B8]">PNG/JPG/WEBP • 5MB</span>
                    <input
                      ref={fileInputRef}
                      type="file"
                      accept="image/png,image/jpeg,image/webp"
                      className="hidden"
                      onChange={handleAttachImage}
                    />
                  </div>

                  {attachments.length > 0 && (
                    <div className="flex flex-wrap gap-2">
                      {attachments.map((att, idx) => (
                        <div key={`${att.url}-${idx}`} className="relative group overflow-hidden rounded-lg border border-[#E2E8F0]">
                          <img src={att.url} alt={att.name} className="h-12 w-12 object-cover" />
                          <button
                            type="button"
                            onClick={() => setAttachments((prev) => prev.filter((_, i) => i !== idx))}
                            className="absolute right-0.5 top-0.5 rounded bg-[#111827]/80 p-0.5 text-white opacity-90 hover:bg-rose-600"
                            aria-label="Remove image"
                          >
                            <Trash2 className="h-2.5 w-2.5" />
                          </button>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <button
                  type="submit"
                  disabled={submitting || uploading}
                  className="w-full rounded-xl bg-[#00BFA6] hover:bg-[#0D9488] py-2 text-xs font-bold text-white shadow-sm transition disabled:opacity-50"
                >
                  {submitting ? 'Submitting...' : 'Submit Feedback'}
                </button>
              </form>
            )}

            <div className="space-y-2">
              {items.map((item) => (
                <div
                  key={item.id}
                  className="flex items-start gap-2.5 rounded-2xl border border-[#E2E8F0] bg-white p-3 shadow-soft hover:border-[#CBD5E1] transition"
                >
                  <UpvoteButton
                    size="sm"
                    count={item.voteCount}
                    voted={Boolean(item.votedByCurrentUser)}
                    onClick={() => handleVote(item.id)}
                  />
                    <div className="min-w-0 flex-1">
                      <a
                        href={`${window.location.origin}/b/${slug}/item/${item.slug}`}
                        target="_blank"
                        rel="noreferrer"
                        className="block truncate text-xs font-bold text-[#0F172A] hover:text-[#0D9488]"
                      >
                        {item.title}
                      </a>
                      <p className="mt-0.5 line-clamp-1 text-[11px] text-[#64748B]">
                        {stripHtml(item.description)}
                      </p>
                      <div className="mt-1.5 flex flex-wrap items-center gap-1.5">
                        <span className={`inline-flex items-center gap-0.5 rounded-full px-2 py-0.5 text-[9px] font-semibold ${statusBadgeClass(item.status)}`}>
                          {statusEmoji(item.status)} {statusLabel(item.status)}
                        </span>
                        <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[9px] font-semibold text-slate-600">
                          {item.category}
                        </span>
                      </div>
                    </div>
                  </div>
              ))}
            </div>
          </>
        )}

        {!loading && !error && tab === 'roadmap' && (
          <div className="space-y-3">
            {[
              { label: 'Planned 📆', list: roadmap.planned || [], bg: 'bg-[#EFF6FF]', border: 'border-sky-200' },
              { label: 'In progress 🚀', list: roadmap.inProgress || [], bg: 'bg-amber-50', border: 'border-amber-200' },
              { label: 'Done ✅', list: roadmap.completed || [], bg: 'bg-emerald-50', border: 'border-emerald-200' },
            ].map((col) => (
              <div key={col.label} className={`rounded-2xl border ${col.border} ${col.bg} p-3`}>
                <div className="mb-2 flex items-center justify-between text-xs font-bold text-[#0F172A]">
                  <span>{col.label}</span>
                  <span className="rounded-full bg-white px-2 py-0.5 font-mono text-[10px] shadow-sm">
                    {col.list.length}
                  </span>
                </div>
                {col.list.length === 0 ? (
                  <p className="text-[11px] text-[#64748B]">Nothing here yet.</p>
                ) : (
                  <div className="space-y-1.5">
                    {col.list.slice(0, 6).map((item) => (
                      <div key={item.id} className="flex items-center justify-between gap-2 rounded-xl bg-white border border-white/80 px-2.5 py-2 text-xs shadow-sm">
                        <span className="truncate font-semibold text-[#0F172A]">{item.title}</span>
                        <span className="font-mono text-[10px] font-bold text-[#0D9488] shrink-0">▲ {item.voteCount}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>
        )}

        {!loading && !error && tab === 'changelog' && (
          <div className="space-y-2.5">
            {announcements.length === 0 ? (
              <p className="py-10 text-center text-xs text-[#64748B]">{t('changelog.empty')}</p>
            ) : (
              announcements.map((a) => (
                <div key={a.id} className="rounded-2xl border border-[#E2E8F0] bg-white p-3.5 shadow-soft">
                  <div className="flex flex-wrap items-center gap-1.5 mb-1.5">
                    {(a.versionTag || a.version) && (
                      <span className="rounded-md bg-[#111827] px-1.5 py-0.5 font-mono text-[9px] font-bold text-teal-300">
                        {a.versionTag || a.version}
                      </span>
                    )}
                    {parseLabels(a.labels).map((lbl) => (
                      <span key={lbl} className={`rounded-full px-2 py-0.5 font-mono text-[9px] font-bold ${changelogLabelClass(lbl)}`}>
                        {lbl}
                      </span>
                    ))}
                    <span className="ml-auto font-mono text-[9px] text-[#94A3B8]">{formatDate(a.publishedAt)}</span>
                  </div>
                  <div className="text-xs font-bold text-[#0F172A]">{a.title}</div>
                  <p className="mt-1 line-clamp-3 text-[11px] text-[#64748B]">{stripHtml(a.content)}</p>
                </div>
              ))
            )}
          </div>
        )}
      </div>

      {/* Footer */}
      {!board?.whiteLabelEnabled && (
        <div className="flex items-center justify-center gap-1.5 border-t border-[#E2E8F0] bg-white py-2 text-[10px] font-medium text-[#64748B] shrink-0">
          <span className="h-1.5 w-1.5 rounded-full bg-[#00BFA6]" />
          {t('footer.poweredBy')}
        </div>
      )}
    </div>
  );
}
