import React from 'react';
import { toast } from 'sonner';
import { CheckCircle2, Compass, Loader2 } from 'lucide-react';
import { api } from '../../api';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';
import { MODERATABLE_STATUS_OPTIONS, statusBadgeClass } from '../../utils/badges';

const COLUMNS = [
  { key: 'PLANNED', label: 'Planned', icon: Compass, color: 'text-blue-500' },
  { key: 'IN_PROGRESS', label: 'In Progress', icon: Loader2, color: 'text-amber-500' },
  { key: 'COMPLETED', label: 'Completed', icon: CheckCircle2, color: 'text-emerald-500' },
];

export default function AdminRoadmapPage() {
  const { items, loadBoardData } = useAdminWorkspace();

  const moveItem = async (id, nextStatus) => {
    try {
      await api.updateFeedbackStatus(id, { status: nextStatus });
      toast.success(`Moved to ${nextStatus}`);
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const activeItems = items.filter((i) => !i.spam && i.status !== 'MERGED');

  return (
    <div className="space-y-5 animate-fade-in-up">
      <div>
        <span className="rr-micro">Roadmap Kanban</span>
        <h1 className="mt-1 font-display text-2xl font-bold text-zinc-900 dark:text-white">
          Manage Delivery Pipeline
        </h1>
      </div>

      <div className="grid gap-4 md:grid-cols-3">
        {COLUMNS.map(({ key, label, icon: Icon, color }) => {
          const colItems = activeItems
            .filter((i) => i.status === key)
            .sort((a, b) => b.voteCount - a.voteCount);

          return (
            <div key={key} className="rr-surface bg-[#F4F5F8] dark:bg-[#111317] p-4 flex flex-col min-h-[420px]">
              <div className="mb-3 flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Icon className={`h-4 w-4 ${color}`} />
                  <h2 className="font-display text-sm font-bold text-zinc-900 dark:text-white">{label}</h2>
                </div>
                <span className="rounded-full bg-white dark:bg-[#16181D] border border-zinc-200 dark:border-white/[0.08] px-2 py-0.5 font-mono text-[11px] font-semibold">
                  {colItems.length}
                </span>
              </div>

              <div className="space-y-2.5 flex-1">
                {colItems.map((item) => (
                  <div key={item.id} className="rr-surface p-3.5 space-y-2.5 hover:border-[#6E56CF]/40 transition">
                    <div className="flex items-start justify-between gap-2">
                      <p className="text-sm font-medium text-zinc-900 dark:text-zinc-100 leading-snug">
                        {item.title}
                      </p>
                      <span className="shrink-0 rounded bg-zinc-100 dark:bg-white/[0.06] px-1.5 py-0.5 font-mono text-[11px] font-semibold">
                        ▲ {item.voteCount}
                      </span>
                    </div>
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[11px] text-zinc-500">{item.category}</span>
                      <select
                        aria-label={`Move ${item.title}`}
                        value={item.status}
                        onChange={(e) => moveItem(item.id, e.target.value)}
                        className={`rounded px-1.5 py-0.5 font-mono text-[10px] font-medium focus:outline-none ${statusBadgeClass(item.status)}`}
                      >
                        {MODERATABLE_STATUS_OPTIONS.map((s) => (
                          <option key={s} value={s} className="bg-white dark:bg-[#16181D] text-zinc-900 dark:text-zinc-100">
                            {s}
                          </option>
                        ))}
                      </select>
                    </div>
                  </div>
                ))}
                {colItems.length === 0 && (
                  <p className="py-8 text-center text-xs text-zinc-500">Drop items here via status dropdown.</p>
                )}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
