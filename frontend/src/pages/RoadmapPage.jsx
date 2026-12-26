import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { toast } from 'sonner';
import { ChevronUp, GitFork, Loader2 } from 'lucide-react';
import { api } from '../api';
import PublicLayout from '../components/PublicLayout';
import { issueLabelClass, parseLabels } from '../utils/badges';

const COLUMNS = [
  { key: 'NEED_YOUR_OPINION', title: 'Need your opinion', emoji: '🗣️', headerBg: 'bg-[#F0FDFA]', border: 'border-teal-200', dot: 'bg-teal-500' },
  { key: 'PLANNED', title: 'Planned', emoji: '📆', headerBg: 'bg-[#EFF6FF]', border: 'border-sky-200', dot: 'bg-sky-500' },
  { key: 'IN_PROGRESS', title: 'In progress', emoji: '🚀', headerBg: 'bg-amber-50', border: 'border-amber-200', dot: 'bg-amber-500' },
  { key: 'DONE', title: 'Done', emoji: '✅', headerBg: 'bg-emerald-50', border: 'border-emerald-200', dot: 'bg-emerald-500' },
];

export default function RoadmapPage() {
  const { slug } = useParams();
  const { t } = useTranslation();
  const [board, setBoard] = useState(null);
  const [columns, setColumns] = useState({ NEED_YOUR_OPINION: [], PLANNED: [], IN_PROGRESS: [], DONE: [] });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([
      api.getBoard(slug, { status: 'NEED_YOUR_OPINION', size: 100 }),
      api.getRoadmap(slug),
    ])
      .then(([opinionRes, roadmapRes]) => {
        if (!active) return;
        setBoard(opinionRes.board);
        const visibleOnly = (arr) => (arr || []).filter((i) => i.visibleOnRoadmap !== false);
        setColumns({
          NEED_YOUR_OPINION: visibleOnly(opinionRes.feedback?.content),
          PLANNED: visibleOnly(roadmapRes.planned),
          IN_PROGRESS: visibleOnly(roadmapRes.inProgress),
          DONE: visibleOnly(roadmapRes.completed),
        });
      })
      .catch((err) => toast.error(err.message))
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [slug]);

  return (
    <PublicLayout board={board}>
      <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6">
        <div className="mb-8">
          <span className="rr-micro text-[#0D9488]">Transparent Product Delivery</span>
          <h1 className="mt-1 font-display text-3xl font-extrabold text-[#0F172A]">{t('roadmap.title')}</h1>
          <p className="mt-1 text-sm text-[#64748B]">{t('roadmap.subtitle')}</p>
        </div>

        {loading ? (
          <div className="flex items-center justify-center py-20 text-sm text-[#64748B]">
            <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#14B8A6]" /> Loading roadmap...
          </div>
        ) : (
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
            {COLUMNS.map((col) => {
              const items = columns[col.key] || [];
              return (
                <div key={col.key} className="flex flex-col rounded-2xl border border-[#E2E8F0] bg-white overflow-hidden shadow-soft">
                  <div className={`flex items-center justify-between border-b ${col.border} ${col.headerBg} px-4 py-3`}>
                    <span className="inline-flex items-center gap-2 text-sm font-bold text-[#0F172A]">
                      <span>{col.emoji}</span>
                      <span>{col.title}</span>
                    </span>
                    <span className="rounded-full bg-white px-2 py-0.5 font-mono text-[11px] font-bold text-[#0F172A] shadow-sm">
                      {items.length}
                    </span>
                  </div>

                  <div className="flex-1 space-y-2.5 p-3 bg-[#F8FAFC]/60 min-h-[240px]">
                    {items.length === 0 ? (
                      <div className="rounded-xl border border-dashed border-[#CBD5E1] px-3 py-8 text-center text-xs text-[#94A3B8]">
                        {t('roadmap.emptyColumn')}
                      </div>
                    ) : (
                      items.map((item) => (
                        <Link
                          key={item.id}
                          to={`/b/${slug}/item/${item.slug}`}
                          className="block rounded-xl border border-[#E2E8F0] bg-white p-3.5 shadow-sm hover:border-[#14B8A6] hover:shadow-card transition"
                        >
                          <div className="flex items-start justify-between gap-2">
                            <span className="text-sm font-semibold text-[#0F172A] leading-snug">
                              {item.title}
                            </span>
                            <span className="inline-flex items-center gap-0.5 rounded-lg border border-[#E2E8F0] bg-[#F8FAFC] px-1.5 py-0.5 font-mono text-[10px] font-bold text-[#0F172A] shrink-0">
                              <ChevronUp className="h-3 w-3 text-[#0D9488]" />
                              {item.voteCount}
                            </span>
                          </div>
                          <div className="mt-2.5 flex flex-wrap items-center gap-1.5">
                            <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[9px] font-semibold text-slate-600">
                              {item.category}
                            </span>
                            {parseLabels(item.labels).slice(0, 2).map((lbl) => (
                              <span key={lbl} className={`rounded px-1.5 py-0.5 font-mono text-[9px] font-semibold ${issueLabelClass(lbl)}`}>
                                {lbl}
                              </span>
                            ))}
                            {item.subIssueCount > 0 && (
                              <span className="inline-flex items-center gap-0.5 font-mono text-[9px] font-semibold text-teal-700">
                                <GitFork className="h-2.5 w-2.5" /> {item.subIssueCount}
                              </span>
                            )}
                          </div>
                        </Link>
                      ))
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </PublicLayout>
  );
}
