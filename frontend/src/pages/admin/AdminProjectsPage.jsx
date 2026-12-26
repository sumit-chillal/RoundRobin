import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'sonner';
import {
  ChevronLeft,
  ChevronRight,
  ChevronUp,
  Download,
  GitFork,
  LayoutList,
  Loader2,
  Plus,
  Search,
  Table2,
  Trash2,
} from 'lucide-react';
import { api } from '../../api';
import { useTheme } from '../../context/ThemeContext';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';
import Modal from '../../components/Modal';
import {
  ISSUE_LABEL_OPTIONS,
  MODERATABLE_STATUS_OPTIONS,
  issueLabelClass,
  parseLabels,
  statusBadgeClass,
  statusDotClass,
  statusEmoji,
  statusLabel,
} from '../../utils/badges';

export default function AdminProjectsPage() {
  const { theme } = useTheme();
  const isDark = theme === 'dark';
  const { selectedBoard, teams, members, projectViews, loadBoardData } = useAdminWorkspace();

  const [displayMode, setDisplayMode] = useState('table'); // 'list' | 'table'
  const [activeViewId, setActiveViewId] = useState('default-1');
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);
  const [pageData, setPageData] = useState({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [loadingPage, setLoadingPage] = useState(false);

  const [quickTitle, setQuickTitle] = useState('');
  const [addingQuick, setAddingQuick] = useState(false);
  const quickInputRef = useRef(null);

  const [newViewOpen, setNewViewOpen] = useState(false);
  const [newViewName, setNewViewName] = useState('');
  const [newViewType, setNewViewType] = useState('TABLE');
  const [editingTitleId, setEditingTitleId] = useState('');
  const [editingTitleVal, setEditingTitleVal] = useState('');
  const [editingNotesId, setEditingNotesId] = useState('');
  const [editingNotesVal, setEditingNotesVal] = useState('');
  const [labelPickerItem, setLabelPickerItem] = useState(null);

  const loadPaged = useCallback(async () => {
    if (!selectedBoard) return;
    setLoadingPage(true);
    try {
      const res = await api.listBoardFeedbackAdminPaged(selectedBoard.id, {
        page,
        size: pageSize,
        status: statusFilter,
        q: search,
      });
      setPageData(res);
    } catch (err) {
      toast.error(err.message);
    } finally {
      setLoadingPage(false);
    }
  }, [selectedBoard, page, pageSize, statusFilter, search]);

  useEffect(() => {
    const t = setTimeout(loadPaged, search ? 200 : 0);
    return () => clearTimeout(t);
  }, [loadPaged, search]);

  useEffect(() => {
    setPage(0);
  }, [selectedBoard?.id, statusFilter, search, pageSize]);

  // Ctrl + Space focuses quick-add bar
  useEffect(() => {
    function onKeyDown(e) {
      if ((e.ctrlKey || e.metaKey) && e.code === 'Space') {
        e.preventDefault();
        quickInputRef.current?.focus();
        quickInputRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      }
    }
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  const tabs = useMemo(() => {
    if (projectViews.length > 0) return projectViews;
    return [
      { id: 'default-1', name: 'View 1', viewType: 'TABLE', configJson: '{}' },
      { id: 'default-2', name: 'View 2', viewType: 'BOARD', configJson: '{}' },
    ];
  }, [projectViews]);

  const currentTab = tabs.find((t) => t.id === activeViewId) || tabs[0];
  const rows = pageData.content || [];
  const startIdx = pageData.totalElements === 0 ? 0 : pageData.page * pageData.size + 1;
  const endIdx = Math.min((pageData.page + 1) * pageData.size, pageData.totalElements);

  async function patchInline(item, patch, successMsg) {
    try {
      const updated = await api.inlineUpdateFeedback(item.id, {
        ...patch,
        expectedVersion: item.version,
      });
      setPageData((prev) => ({
        ...prev,
        content: prev.content.map((r) => (r.id === item.id ? updated : r)),
      }));
      if (successMsg) toast.success(successMsg);
    } catch (err) {
      if (err.status === 409) {
        toast.error('Conflict detected — refreshing latest row state');
        await loadPaged();
      } else {
        toast.error(err.message);
      }
    }
  }

  async function handleQuickAdd(e) {
    e.preventDefault();
    if (!quickTitle.trim() || !selectedBoard) return;
    setAddingQuick(true);
    try {
      await api.submitFeedback({
        boardId: selectedBoard.id,
        title: quickTitle.trim(),
        description: quickTitle.trim(),
        category: 'Feature',
      });
      setQuickTitle('');
      setPage(0);
      await loadPaged();
      toast.success('Added item to Project Octocat');
    } catch (err) {
      toast.error(err.message);
    } finally {
      setAddingQuick(false);
    }
  }

  async function handleCreateView(e) {
    e.preventDefault();
    if (!newViewName.trim() || !selectedBoard) return;
    try {
      const created = await api.createProjectView(selectedBoard.id, {
        name: newViewName.trim(),
        viewType: newViewType,
        configJson: JSON.stringify({ statusFilter }),
      });
      setNewViewName('');
      setNewViewOpen(false);
      await loadBoardData();
      setActiveViewId(created.id);
      toast.success(`Saved view "${created.name}"`);
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function handleDeleteView(viewId) {
    if (!selectedBoard || String(viewId).startsWith('default-')) return;
    try {
      await api.deleteProjectView(selectedBoard.id, viewId);
      await loadBoardData();
      toast.success('View deleted');
    } catch (err) {
      toast.error(err.message);
    }
  }

  function toggleLabel(item, label) {
    const current = parseLabels(item.labels);
    const exists = current.some((l) => l.toUpperCase() === label.toUpperCase());
    const next = exists ? current.filter((l) => l.toUpperCase() !== label.toUpperCase()) : [...current, label];
    patchInline(item, { labels: next.join(',') }, 'Labels updated');
    setLabelPickerItem({ ...item, labels: next.join(',') });
  }

  const cardSurface = isDark
    ? 'border-white/10 bg-[#0F172A] text-white'
    : 'border-[#E2E8F0] bg-white text-[#0F172A] shadow-soft';
  const toolbarBg = isDark ? 'border-white/10 bg-[#0B1120]/60' : 'border-[#E2E8F0] bg-[#F8FAFC]';

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <span className="font-mono text-[10px] font-semibold uppercase tracking-wider text-[#00BFA6]">Project Octocat Workspace</span>
          <h1 className="mt-1 font-display text-2xl sm:text-3xl font-extrabold">
            {selectedBoard?.name || 'Project'} Tracker
          </h1>
        </div>
        <div className="flex items-center gap-2">
          {/* View Mode Switcher: Paginated List vs Structured Table */}
          <div className={`inline-flex rounded-xl border p-1 ${isDark ? 'border-white/10 bg-[#0F172A]' : 'border-[#E2E8F0] bg-white'}`}>
            <button
              type="button"
              onClick={() => setDisplayMode('list')}
              className={`inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                displayMode === 'list'
                  ? 'bg-[#111827] text-teal-300'
                  : isDark ? 'text-slate-400 hover:text-white' : 'text-slate-500 hover:text-[#0F172A]'
              }`}
            >
              <LayoutList className="h-3.5 w-3.5" /> List
            </button>
            <button
              type="button"
              onClick={() => setDisplayMode('table')}
              className={`inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                displayMode === 'table'
                  ? 'bg-[#111827] text-teal-300'
                  : isDark ? 'text-slate-400 hover:text-white' : 'text-slate-500 hover:text-[#0F172A]'
              }`}
            >
              <Table2 className="h-3.5 w-3.5" /> Table
            </button>
          </div>

          {selectedBoard && (
            <button
              type="button"
              onClick={() => api.downloadCsv(selectedBoard.id, selectedBoard.slug).then(() => toast.success('CSV exported')).catch((e) => toast.error(e.message))}
              className="rr-btn-secondary !py-2 !px-3 !text-xs"
            >
              <Download className="h-3.5 w-3.5" /> Export CSV
            </button>
          )}
          <button type="button" onClick={() => setNewViewOpen(true)} className="rr-btn-primary !py-2 !px-3 !text-xs">
            <Plus className="h-3.5 w-3.5" /> New view
          </button>
        </div>
      </div>

      {/* Main Container */}
      <div className={`overflow-hidden rounded-2xl border ${cardSurface}`}>
        {/* Tabs + Filters */}
        <div className={`flex flex-wrap items-center justify-between gap-2 border-b px-3 pt-2 ${toolbarBg}`}>
          <div className="flex items-center gap-1 overflow-x-auto">
            {tabs.map((tab) => {
              const active = currentTab?.id === tab.id;
              return (
                <div key={tab.id} className="flex items-center">
                  <button
                    type="button"
                    onClick={() => setActiveViewId(tab.id)}
                    className={`inline-flex items-center gap-1.5 rounded-t-xl border-x border-t px-3.5 py-2 text-xs font-semibold transition ${
                      active
                        ? isDark
                          ? 'border-white/10 bg-[#0F172A] text-white -mb-px pb-[9px]'
                          : 'border-[#E2E8F0] bg-white text-[#0F172A] -mb-px pb-[9px]'
                        : 'border-transparent text-slate-500 hover:text-[#00BFA6]'
                    }`}
                  >
                    <Table2 className="h-3.5 w-3.5 text-[#00BFA6]" />
                    {tab.name}
                  </button>
                  {!String(tab.id).startsWith('default-') && active && (
                    <button
                      type="button"
                      onClick={() => handleDeleteView(tab.id)}
                      className="ml-0.5 rounded p-1 text-slate-400 hover:text-rose-500"
                      title="Delete saved view"
                    >
                      <Trash2 className="h-3 w-3" />
                    </button>
                  )}
                </div>
              );
            })}
            <button
              type="button"
              onClick={() => setNewViewOpen(true)}
              className="inline-flex items-center gap-1 px-2.5 py-2 text-xs font-semibold text-slate-500 hover:text-[#00BFA6]"
            >
              <Plus className="h-3.5 w-3.5" /> New view
            </button>
          </div>

          <div className="flex items-center gap-2 pb-2">
            <div className="relative">
              <Search className="pointer-events-none absolute left-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-slate-400" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Filter rows..."
                className={`rounded-lg border pl-8 pr-2.5 py-1 text-xs focus:border-[#00BFA6] focus:outline-none w-40 sm:w-48 ${
                  isDark ? 'border-white/15 bg-[#0F172A] text-white' : 'border-[#E2E8F0] bg-white text-[#0F172A]'
                }`}
              />
            </div>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className={`rounded-lg border px-2.5 py-1 text-xs font-medium focus:border-[#00BFA6] focus:outline-none ${
                isDark ? 'border-white/15 bg-[#0F172A] text-white' : 'border-[#E2E8F0] bg-white text-[#0F172A]'
              }`}
            >
              <option value="ALL">All statuses</option>
              {MODERATABLE_STATUS_OPTIONS.map((s) => (
                <option key={s} value={s}>{statusEmoji(s)} {statusLabel(s)}</option>
              ))}
            </select>
          </div>
        </div>

        {/* Body: List View or Structured Table View */}
        {loadingPage ? (
          <div className="flex items-center justify-center py-14 text-sm text-slate-500">
            <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#00BFA6]" /> Loading items...
          </div>
        ) : rows.length === 0 ? (
          <div className="px-4 py-14 text-center text-sm text-slate-400">
            No items match this view. Press <kbd className="rounded border px-1.5 py-0.5 font-mono text-[10px]">Ctrl + Space</kbd> below to add one!
          </div>
        ) : displayMode === 'list' ? (
          /* PAGINATED LIST VIEW */
          <div className={`divide-y ${isDark ? 'divide-white/10' : 'divide-slate-100'}`}>
            {rows.map((item) => (
              <div
                key={item.id}
                className={`flex flex-wrap items-center justify-between gap-3 px-4 py-3.5 transition ${
                  isDark ? 'hover:bg-white/5' : 'hover:bg-[#F8FAFC]'
                }`}
              >
                <div className="flex items-center gap-3 min-w-0 flex-1">
                  <span className={`h-2.5 w-2.5 rounded-full shrink-0 ${statusDotClass(item.status)}`} />
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <Link
                        to={`/b/${selectedBoard?.slug}/item/${item.slug}`}
                        target="_blank"
                        className="truncate text-sm font-semibold hover:text-[#00BFA6]"
                      >
                        {item.title}
                      </Link>
                      {item.subIssueCount > 0 && (
                        <span className="inline-flex items-center gap-1 rounded-full bg-teal-50 border border-teal-200 px-2 py-0.5 font-mono text-[10px] font-bold text-teal-700">
                          <GitFork className="h-2.5 w-2.5" /> {item.subIssueCount}
                        </span>
                      )}
                      {item.assignedTeamName && (
                        <span className="rounded-full bg-indigo-50 border border-indigo-200 px-2 py-0.5 font-mono text-[10px] font-semibold text-indigo-700">
                          {item.assignedTeamName}
                        </span>
                      )}
                      {parseLabels(item.labels).map((lbl) => (
                        <span key={lbl} className={`rounded px-1.5 py-0.5 font-mono text-[9px] font-semibold ${issueLabelClass(lbl)}`}>
                          {lbl}
                        </span>
                      ))}
                    </div>
                    <div className="mt-0.5 font-mono text-[10px] text-slate-400">
                      {item.category} • {item.sentimentTag}
                    </div>
                  </div>
                </div>

                <div className="flex items-center gap-3">
                  <span className="inline-flex items-center gap-1 font-mono text-xs font-bold text-[#00BFA6]">
                    <ChevronUp className="h-3.5 w-3.5" /> {item.voteCount}
                  </span>
                  <select
                    value={item.status}
                    onChange={(e) => patchInline(item, { status: e.target.value }, `Status → ${statusLabel(e.target.value)}`)}
                    className={`rounded-full px-2.5 py-1 text-[11px] font-semibold focus:outline-none cursor-pointer ${statusBadgeClass(item.status)}`}
                  >
                    {MODERATABLE_STATUS_OPTIONS.map((s) => (
                      <option key={s} value={s}>{statusEmoji(s)} {statusLabel(s)}</option>
                    ))}
                  </select>
                </div>
              </div>
            ))}
          </div>
        ) : (
          /* STRUCTURED TABLE VIEW */
          <div className="overflow-x-auto">
            <table className="w-full min-w-[980px] border-collapse text-left text-xs">
              <thead>
                <tr className={`border-b font-mono text-[10px] uppercase tracking-wider text-slate-500 ${toolbarBg}`}>
                  <th className="w-12 px-3 py-2.5">#</th>
                  <th className="min-w-[240px] px-3 py-2.5">Title</th>
                  <th className="w-40 px-3 py-2.5">Assignee</th>
                  <th className="w-48 px-3 py-2.5">Status</th>
                  <th className="w-40 px-3 py-2.5">Team</th>
                  <th className="min-w-[160px] px-3 py-2.5">Labels</th>
                  <th className="w-20 px-3 py-2.5 text-center">Subs</th>
                  <th className="min-w-[180px] px-3 py-2.5">Notes</th>
                </tr>
              </thead>
              <tbody className={`divide-y ${isDark ? 'divide-white/10' : 'divide-slate-100'}`}>
                {rows.map((item, idx) => {
                  const labels = parseLabels(item.labels);
                  return (
                    <tr key={item.id} className={isDark ? 'hover:bg-white/5' : 'hover:bg-[#F8FAFC]'}>
                      <td className="px-3 py-2.5 font-mono text-slate-400">{startIdx + idx}</td>
                      <td className="px-3 py-2.5">
                        <div className="flex items-center gap-2">
                          <span className={`h-2.5 w-2.5 shrink-0 rounded-full ${statusDotClass(item.status)}`} />
                          {editingTitleId === item.id ? (
                            <input
                              autoFocus
                              type="text"
                              value={editingTitleVal}
                              onChange={(e) => setEditingTitleVal(e.target.value)}
                              onBlur={() => {
                                setEditingTitleId('');
                                if (editingTitleVal.trim() && editingTitleVal.trim() !== item.title) {
                                  patchInline(item, { title: editingTitleVal.trim() }, 'Title updated');
                                }
                              }}
                              onKeyDown={(e) => {
                                if (e.key === 'Enter') e.target.blur();
                                if (e.key === 'Escape') setEditingTitleId('');
                              }}
                              className="w-full rounded border border-[#00BFA6] px-2 py-1 text-xs font-semibold text-[#0F172A] focus:outline-none"
                            />
                          ) : (
                            <div className="flex items-center gap-2 min-w-0">
                              <span
                                onDoubleClick={() => {
                                  setEditingTitleId(item.id);
                                  setEditingTitleVal(item.title);
                                }}
                                title="Double-click to edit title"
                                className="cursor-text font-semibold truncate"
                              >
                                {item.title}
                              </span>
                              <Link
                                to={`/b/${selectedBoard?.slug}/item/${item.slug}`}
                                target="_blank"
                                className="font-mono text-[10px] text-slate-400 hover:text-[#00BFA6] shrink-0"
                              >
                                ↗
                              </Link>
                            </div>
                          )}
                        </div>
                      </td>
                      <td className="px-3 py-2.5">
                        <select
                          value={item.assigneeId || ''}
                          onChange={(e) => patchInline(item, e.target.value ? { assigneeId: e.target.value } : { clearAssignee: true }, 'Assignee updated')}
                          className="w-full rounded-lg border border-transparent hover:border-slate-300 bg-transparent px-1.5 py-1 text-xs focus:border-[#00BFA6] focus:outline-none"
                        >
                          <option value="">Unassigned</option>
                          {members.map((m) => <option key={m.userId} value={m.userId}>{m.name}</option>)}
                        </select>
                      </td>
                      <td className="px-3 py-2.5">
                        <select
                          value={item.status}
                          onChange={(e) => {
                            const next = e.target.value;
                            patchInline(
                              item,
                              { status: next },
                              next === 'DONE' && item.assignedTeamName
                                ? `Marked DONE — notifying ${item.assignedTeamName}!`
                                : `Status → ${statusLabel(next)}`
                            );
                          }}
                          className={`rounded-full px-2.5 py-1 text-[11px] font-semibold focus:outline-none cursor-pointer ${statusBadgeClass(item.status)}`}
                        >
                          {MODERATABLE_STATUS_OPTIONS.map((s) => (
                            <option key={s} value={s}>{statusEmoji(s)} {statusLabel(s)}</option>
                          ))}
                        </select>
                      </td>
                      <td className="px-3 py-2.5">
                        <select
                          value={item.assignedTeamId || ''}
                          onChange={(e) => patchInline(item, e.target.value ? { assignedTeamId: e.target.value } : { clearAssignedTeam: true }, 'Team assigned')}
                          className="w-full rounded-lg border border-transparent hover:border-slate-300 bg-transparent px-1.5 py-1 text-xs font-medium focus:border-[#00BFA6] focus:outline-none"
                        >
                          <option value="">No team</option>
                          {teams.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
                        </select>
                      </td>
                      <td className="px-3 py-2.5">
                        <button type="button" onClick={() => setLabelPickerItem(item)} className="flex flex-wrap items-center gap-1 min-h-[24px] w-full text-left">
                          {labels.length === 0 ? (
                            <span className="text-[11px] text-slate-400 hover:text-[#00BFA6]">+ label</span>
                          ) : (
                            labels.map((lbl) => (
                              <span key={lbl} className={`rounded px-1.5 py-0.5 font-mono text-[9px] font-semibold ${issueLabelClass(lbl)}`}>{lbl}</span>
                            ))
                          )}
                        </button>
                      </td>
                      <td className="px-3 py-2.5 text-center font-mono">
                        {item.subIssueCount > 0 ? (
                          <span className="inline-flex items-center gap-1 rounded bg-teal-50 px-1.5 py-0.5 text-teal-700 font-semibold">
                            <GitFork className="h-3 w-3" /> {item.subIssueCount}
                          </span>
                        ) : '—'}
                      </td>
                      <td className="px-3 py-2.5">
                        {editingNotesId === item.id ? (
                          <input
                            autoFocus
                            type="text"
                            value={editingNotesVal}
                            onChange={(e) => setEditingNotesVal(e.target.value)}
                            onBlur={() => {
                              setEditingNotesId('');
                              patchInline(item, { notes: editingNotesVal }, 'Notes saved');
                            }}
                            onKeyDown={(e) => {
                              if (e.key === 'Enter') e.target.blur();
                              if (e.key === 'Escape') setEditingNotesId('');
                            }}
                            className="w-full rounded border border-[#00BFA6] px-2 py-1 text-xs text-[#0F172A] focus:outline-none"
                          />
                        ) : (
                          <span
                            onClick={() => {
                              setEditingNotesId(item.id);
                              setEditingNotesVal((item.notes || '').replace(/<[^>]+>/g, ''));
                            }}
                            className="block cursor-text truncate text-slate-500 hover:text-[#00BFA6] min-h-[18px]"
                          >
                            {item.notes ? item.notes.replace(/<[^>]+>/g, '') : <span className="text-slate-400">Add note...</span>}
                          </span>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}

        {/* Quick-Add Bar (Ctrl + Space) */}
        <form onSubmit={handleQuickAdd} className={`flex items-center gap-2 border-t px-3 py-2.5 ${toolbarBg}`}>
          <Plus className="h-4 w-4 text-[#00BFA6] shrink-0" />
          <input
            ref={quickInputRef}
            type="text"
            value={quickTitle}
            onChange={(e) => setQuickTitle(e.target.value)}
            placeholder="You can use Ctrl + Space to add an item"
            className="flex-1 bg-transparent text-sm placeholder:text-slate-400 focus:outline-none"
          />
          <span className="hidden sm:inline font-mono text-[10px] text-slate-400">Ctrl + Space</span>
          {quickTitle.trim() && (
            <button type="submit" disabled={addingQuick} className="rr-btn-primary !px-3 !py-1.5 !text-xs">
              {addingQuick ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : 'Add'}
            </button>
          )}
        </form>

        {/* Full Pagination Controls (Both Views) */}
        <div className={`flex flex-wrap items-center justify-between gap-3 border-t px-4 py-3 text-xs ${isDark ? 'border-white/10 bg-[#0F172A] text-slate-300' : 'border-[#E2E8F0] bg-white text-slate-600'}`}>
          <div className="flex items-center gap-3">
            <span className="font-mono">
              Showing <strong>{startIdx}–{endIdx}</strong> of <strong>{pageData.totalElements}</strong> items
            </span>
            <select
              value={pageSize}
              onChange={(e) => setPageSize(Number(e.target.value))}
              className={`rounded-lg border px-2 py-1 font-mono text-[11px] focus:border-[#00BFA6] focus:outline-none ${
                isDark ? 'border-white/15 bg-[#0B1120] text-white' : 'border-[#E2E8F0] bg-[#F8FAFC] text-[#0F172A]'
              }`}
            >
              {[10, 25, 50].map((s) => <option key={s} value={s}>{s} / page</option>)}
            </select>
          </div>

          <div className="flex items-center gap-1">
            <button
              type="button"
              disabled={page <= 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className={`inline-flex items-center gap-1 rounded-lg border px-2.5 py-1 font-semibold transition disabled:opacity-40 ${
                isDark ? 'border-white/15 hover:bg-white/5' : 'border-[#E2E8F0] hover:bg-slate-50'
              }`}
            >
              <ChevronLeft className="h-3.5 w-3.5" /> Prev
            </button>
            {Array.from({ length: Math.min(pageData.totalPages || 1, 7) }, (_, i) => (
              <button
                key={i}
                type="button"
                onClick={() => setPage(i)}
                className={`h-7 w-7 rounded-lg font-mono text-xs font-bold transition ${
                  i === page
                    ? 'bg-[#111827] text-teal-300'
                    : isDark ? 'hover:bg-white/10 text-slate-300' : 'hover:bg-slate-100 text-slate-600'
                }`}
              >
                {i + 1}
              </button>
            ))}
            <button
              type="button"
              disabled={page + 1 >= (pageData.totalPages || 1)}
              onClick={() => setPage((p) => p + 1)}
              className={`inline-flex items-center gap-1 rounded-lg border px-2.5 py-1 font-semibold transition disabled:opacity-40 ${
                isDark ? 'border-white/15 hover:bg-white/5' : 'border-[#E2E8F0] hover:bg-slate-50'
              }`}
            >
              Next <ChevronRight className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* Create Saved View Modal */}
      <Modal open={newViewOpen} onClose={() => setNewViewOpen(false)} title="Create Saved View">
        <form onSubmit={handleCreateView} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">View Name</label>
            <input type="text" required value={newViewName} onChange={(e) => setNewViewName(e.target.value)} placeholder="Q2 High Priority" className="rr-input" />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">View Type</label>
            <select value={newViewType} onChange={(e) => setNewViewType(e.target.value)} className="rr-input">
              <option value="TABLE">Table</option>
              <option value="BOARD">Board</option>
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setNewViewOpen(false)} className="rr-btn-secondary">Cancel</button>
            <button type="submit" className="rr-btn-primary">Save View</button>
          </div>
        </form>
      </Modal>

      {/* Colored Label Picker Modal */}
      <Modal open={!!labelPickerItem} onClose={() => setLabelPickerItem(null)} title="Manage Labels" maxWidth="max-w-sm">
        {labelPickerItem && (
          <div className="space-y-3">
            <p className="text-xs text-slate-600">Toggle labels for <span className="font-semibold text-[#0F172A]">{labelPickerItem.title}</span></p>
            <div className="flex flex-wrap gap-2">
              {ISSUE_LABEL_OPTIONS.map((lbl) => {
                const active = parseLabels(labelPickerItem.labels).some((l) => l.toUpperCase() === lbl);
                return (
                  <button
                    key={lbl}
                    type="button"
                    onClick={() => toggleLabel(labelPickerItem, lbl)}
                    className={`rounded-full px-3 py-1 font-mono text-xs font-semibold transition ${
                      active ? 'bg-[#111827] text-teal-300 shadow-sm' : issueLabelClass(lbl)
                    }`}
                  >
                    {active ? `✓ ${lbl}` : lbl}
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
