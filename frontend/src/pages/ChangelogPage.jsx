import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { toast } from 'sonner';
import { Loader2, Sparkles } from 'lucide-react';
import { api } from '../api';
import PublicLayout from '../components/PublicLayout';
import { changelogLabelClass, formatDate, parseLabels } from '../utils/badges';

export default function ChangelogPage() {
  const { slug } = useParams();
  const { t } = useTranslation();
  const [board, setBoard] = useState(null);
  const [entries, setEntries] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([api.getBoard(slug, { size: 1 }), api.getAnnouncements(slug)])
      .then(([boardRes, annRes]) => {
        if (!active) return;
        setBoard(boardRes.board);
        setEntries(annRes || []);
      })
      .catch((err) => toast.error(err.message))
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [slug]);

  return (
    <PublicLayout board={board}>
      <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
        <div className="mb-10">
          <span className="rr-micro text-[#0D9488]">Product Updates</span>
          <h1 className="mt-1 font-display text-3xl font-extrabold text-[#0F172A]">{t('changelog.title')}</h1>
          <p className="mt-1 text-sm text-[#64748B]">{t('changelog.subtitle')}</p>
        </div>

        {loading ? (
          <div className="flex items-center justify-center py-20 text-sm text-[#64748B]">
            <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#14B8A6]" /> Loading changelog...
          </div>
        ) : entries.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-[#CBD5E1] bg-white px-6 py-16 text-center text-sm text-[#64748B]">
            {t('changelog.empty')}
          </div>
        ) : (
          <div className="relative space-y-6 before:hidden sm:before:block sm:before:absolute sm:before:left-[144px] sm:before:top-3 sm:before:bottom-3 sm:before:w-px sm:before:bg-[#E2E8F0]">
            {entries.map((entry) => {
              const version = entry.versionTag || entry.version;
              const labels = parseLabels(entry.labels);
              return (
                <article key={entry.id} className="relative sm:grid sm:grid-cols-[124px_1fr] sm:gap-10">
                  <div className="mb-2 sm:mb-0 sm:pr-2 sm:text-right sm:pt-5">
                    <div className="font-mono text-xs font-semibold text-[#64748B] whitespace-nowrap">
                      {formatDate(entry.publishedAt)}
                    </div>
                    {version && (
                      <span className="mt-1.5 inline-flex items-center rounded-lg bg-[#111827] px-2 py-0.5 font-mono text-[10px] font-bold text-teal-300">
                        {version}
                      </span>
                    )}
                  </div>

                  <div className="relative rounded-3xl border border-[#E2E8F0] bg-white p-6 shadow-soft">
                    <span className="hidden sm:flex absolute -left-[26px] top-6 h-3 w-3 rounded-full border-2 border-white bg-[#00BFA6] shadow-sm" />
                    <div className="flex flex-wrap items-center gap-2 mb-3">
                      {labels.map((lbl) => (
                        <span
                          key={lbl}
                          className={`inline-flex items-center rounded-full px-2.5 py-0.5 font-mono text-[10px] font-bold uppercase tracking-wide ${changelogLabelClass(lbl)}`}
                        >
                          {lbl}
                        </span>
                      ))}
                      {labels.length === 0 && (
                        <span className="inline-flex items-center gap-1 rounded-full bg-teal-50 border border-teal-200 px-2.5 py-0.5 font-mono text-[10px] font-bold text-teal-700">
                          <Sparkles className="h-3 w-3" /> UPDATE
                        </span>
                      )}
                      {entry.authorName && (
                        <span className="ml-auto text-xs text-[#94A3B8]">by {entry.authorName}</span>
                      )}
                    </div>

                    <h2 className="font-display text-xl font-extrabold text-[#0F172A]">{entry.title}</h2>
                    <div
                      className="rr-prose mt-3"
                      dangerouslySetInnerHTML={{ __html: entry.content }}
                    />
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </div>
    </PublicLayout>
  );
}
