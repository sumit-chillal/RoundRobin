import React, { useState } from 'react';
import { toast } from 'sonner';
import { CalendarClock, Loader2, Save, Send, Sparkles } from 'lucide-react';
import { api } from '../../api';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';
import TiptapEditor from '../../components/TiptapEditor';
import { CHANGELOG_LABEL_OPTIONS, changelogLabelClass, formatDate, parseLabels } from '../../utils/badges';

export default function AdminChangelogPage() {
  const { selectedBoard, announcements, localDraftAnnouncements, addLocalDraftAnnouncement, loadBoardData } = useAdminWorkspace();

  const [title, setTitle] = useState('');
  const [versionTag, setVersionTag] = useState('');
  const [content, setContent] = useState('');
  const [selectedLabels, setSelectedLabels] = useState(['NEW-IN']);
  const [scheduledAt, setScheduledAt] = useState('');
  const [editorKey, setEditorKey] = useState(0);
  const [saving, setSaving] = useState('');

  function toggleLabel(lbl) {
    setSelectedLabels((prev) =>
      prev.includes(lbl) ? prev.filter((l) => l !== lbl) : [...prev, lbl]
    );
  }

  async function submitWithStatus(status) {
    if (!selectedBoard) return;
    if (!title.trim() || !content.replace(/<[^>]+>/g, '').trim()) {
      toast.error('Title and release notes content are required.');
      return;
    }
    if (status === 'SCHEDULED' && !scheduledAt) {
      toast.error('Pick a date & time for scheduled publishing.');
      return;
    }
    setSaving(status);
    try {
      const created = await api.createAnnouncement({
        boardId: selectedBoard.id,
        title: title.trim(),
        content,
        version: versionTag.trim() || null,
        versionTag: versionTag.trim() || null,
        status,
        scheduledAt: status === 'SCHEDULED' ? new Date(scheduledAt).toISOString() : null,
        labels: selectedLabels.join(','),
      });
      if (status !== 'PUBLISHED') {
        addLocalDraftAnnouncement(created);
      }
      setTitle('');
      setVersionTag('');
      setContent('');
      setScheduledAt('');
      setEditorKey((k) => k + 1);
      toast.success(
        status === 'DRAFT'
          ? 'Saved as draft!'
          : status === 'SCHEDULED'
            ? 'Changelog scheduled!'
            : 'Changelog published!'
      );
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving('');
    }
  }

  const allDisplay = [...localDraftAnnouncements, ...announcements];

  return (
    <div className="space-y-6">
      <div>
        <span className="rr-micro text-[#0D9488]">Tiptap Release Composer</span>
        <h1 className="mt-1 font-display text-2xl sm:text-3xl font-extrabold text-[#0F172A]">Changelog</h1>
      </div>

      {/* Composer Card */}
      <section className="rounded-3xl border border-[#E2E8F0] bg-white p-6 shadow-soft space-y-4">
        <div className="grid gap-4 sm:grid-cols-3">
          <div className="sm:col-span-2">
            <label className="mb-1 block text-xs font-semibold text-[#334155]">Announcement Title</label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Project Octocat & Scheduled Changelogs"
              className="rr-input"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">Version Tag</label>
            <input
              type="text"
              value={versionTag}
              onChange={(e) => setVersionTag(e.target.value)}
              placeholder="v2.1.0"
              className="rr-input font-mono"
            />
          </div>
        </div>

        {/* Colored Label Selector */}
        <div>
          <label className="mb-1.5 block text-xs font-semibold text-[#334155]">Labels</label>
          <div className="flex flex-wrap gap-2">
            {CHANGELOG_LABEL_OPTIONS.map((lbl) => {
              const active = selectedLabels.includes(lbl);
              return (
                <button
                  key={lbl}
                  type="button"
                  onClick={() => toggleLabel(lbl)}
                  className={`rounded-full px-3 py-1 font-mono text-[11px] font-bold transition ${
                    active ? 'bg-[#111827] text-teal-300 shadow-sm' : changelogLabelClass(lbl)
                  }`}
                >
                  {active ? `✓ ${lbl}` : lbl}
                </button>
              );
            })}
          </div>
        </div>

        {/* Tiptap Editor */}
        <div>
          <label className="mb-1.5 block text-xs font-semibold text-[#334155]">Release Notes (Rich Text + Code + Images)</label>
          <TiptapEditor
            key={editorKey}
            value={content}
            onChange={setContent}
            placeholder="Write release highlights using headings, lists, code blocks, links, or image uploads..."
            minHeight="240px"
          />
        </div>

        {/* Actions + Scheduled Picker */}
        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[#F1F5F9] pt-4">
          <div className="flex items-center gap-2">
            <CalendarClock className="h-4 w-4 text-[#64748B]" />
            <input
              type="datetime-local"
              value={scheduledAt}
              onChange={(e) => setScheduledAt(e.target.value)}
              className="rounded-xl border border-[#CBD5E1] bg-white px-3 py-2 text-xs text-[#0F172A] focus:border-[#14B8A6] focus:outline-none"
            />
            <button
              type="button"
              disabled={!!saving || !scheduledAt}
              onClick={() => submitWithStatus('SCHEDULED')}
              className="rr-btn-secondary !py-2 !px-3.5 !text-xs"
            >
              {saving === 'SCHEDULED' && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              Schedule
            </button>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={!!saving}
              onClick={() => submitWithStatus('DRAFT')}
              className="rr-btn-secondary !py-2 !px-4 !text-xs"
            >
              {saving === 'DRAFT' ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Save className="h-3.5 w-3.5" />}
              Save as draft
            </button>
            <button
              type="button"
              disabled={!!saving}
              onClick={() => submitWithStatus('PUBLISHED')}
              className="rr-btn-primary !py-2 !px-5 !text-xs"
            >
              {saving === 'PUBLISHED' ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Send className="h-3.5 w-3.5" />}
              Publish
            </button>
          </div>
        </div>
      </section>

      {/* Published & Recent Entries */}
      <section className="space-y-3">
        <h2 className="font-display text-lg font-bold text-[#0F172A] flex items-center gap-2">
          <Sparkles className="h-4 w-4 text-[#14B8A6]" /> Release History ({allDisplay.length})
        </h2>
        {allDisplay.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-[#CBD5E1] bg-white p-10 text-center text-sm text-[#94A3B8]">
            No changelog posts yet.
          </div>
        ) : (
          allDisplay.map((entry) => (
            <article key={entry.id} className="rounded-2xl border border-[#E2E8F0] bg-white p-5 shadow-soft">
              <div className="flex flex-wrap items-center gap-2 mb-2">
                <span className={`rounded-full px-2.5 py-0.5 font-mono text-[10px] font-bold ${
                  entry.status === 'PUBLISHED' ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                    : entry.status === 'SCHEDULED' ? 'bg-amber-50 text-amber-700 border border-amber-200'
                    : 'bg-slate-100 text-slate-600 border border-slate-200'
                }`}>
                  {entry.status || 'PUBLISHED'}
                </span>
                {(entry.versionTag || entry.version) && (
                  <span className="rounded-lg bg-[#111827] px-2 py-0.5 font-mono text-[10px] font-bold text-teal-300">
                    {entry.versionTag || entry.version}
                  </span>
                )}
                {parseLabels(entry.labels).map((lbl) => (
                  <span key={lbl} className={`rounded-full px-2.5 py-0.5 font-mono text-[10px] font-bold ${changelogLabelClass(lbl)}`}>
                    {lbl}
                  </span>
                ))}
                <span className="ml-auto font-mono text-[10px] text-[#94A3B8]">
                  {entry.status === 'SCHEDULED' && entry.scheduledAt
                    ? `Scheduled: ${formatDate(entry.scheduledAt)}`
                    : formatDate(entry.publishedAt || entry.createdAt)}
                </span>
              </div>
              <h3 className="font-display text-lg font-bold text-[#0F172A]">{entry.title}</h3>
              <div className="rr-prose mt-2 text-sm" dangerouslySetInnerHTML={{ __html: entry.content }} />
            </article>
          ))
        )}
      </section>
    </div>
  );
}
