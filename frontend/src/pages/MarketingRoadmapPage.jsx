import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, ChevronUp, GitFork } from 'lucide-react';
import MarketingNavbar from '../components/MarketingNavbar';
import { issueLabelClass } from '../utils/badges';

const SHOWCASE_COLUMNS = [
  {
    key: 'NEED_YOUR_OPINION',
    title: 'Need your opinion',
    emoji: '🗣️',
    bg: 'bg-[#E6FAF5]',
    border: 'border-teal-200',
    items: [
      { title: 'Slack slash command to log ideas', votes: 84, labels: ['INTEGRATIONS'], subs: 2 },
      { title: 'Custom email sender (DKIM/SPF)', votes: 61, labels: ['API'], subs: 0 },
      { title: 'Weekly customer digest report', votes: 49, labels: ['Q2'], subs: 1 },
    ],
  },
  {
    key: 'PLANNED',
    title: 'Planned',
    emoji: '📆',
    bg: 'bg-[#EDF4FF]',
    border: 'border-sky-200',
    items: [
      { title: 'SAML / OIDC Single Sign-On', votes: 142, labels: ['SECURITY', 'Q2'], subs: 4 },
      { title: 'Two-way Linear issue sync', votes: 118, labels: ['INTEGRATIONS'], subs: 3 },
      { title: 'Duplicate detection suggestions', votes: 96, labels: ['NEW-IN'], subs: 2 },
    ],
  },
  {
    key: 'IN_PROGRESS',
    title: 'In progress',
    emoji: '🚀',
    bg: 'bg-amber-50',
    border: 'border-amber-200',
    items: [
      { title: 'Bulk triage keyboard shortcuts', votes: 77, labels: ['UI/UX'], subs: 3 },
      { title: 'Mobile drawer swipe gestures', votes: 54, labels: ['UI/UX', 'BUG'], subs: 1 },
    ],
  },
  {
    key: 'DONE',
    title: 'Done',
    emoji: '✅',
    bg: 'bg-emerald-50',
    border: 'border-emerald-200',
    items: [
      { title: 'Project Octocat inline table + views', votes: 186, labels: ['NEW-IN'], subs: 5 },
      { title: 'Tiptap changelog editor & scheduling', votes: 152, labels: ['NEW-IN'], subs: 3 },
      { title: 'Team Discord resolution broadcasts', votes: 129, labels: ['INTEGRATIONS'], subs: 2 },
    ],
  },
];

export default function MarketingRoadmapPage() {
  return (
    <div className="min-h-screen flex flex-col bg-[#F8FAFC] text-[#0F172A]">
      <MarketingNavbar />

      <main className="flex-1 mx-auto w-full max-w-6xl px-4 py-14 sm:px-6">
        <div className="mx-auto max-w-2xl text-center mb-12">
          <span className="inline-flex items-center rounded-full bg-indigo-50 px-3.5 py-1 text-xs font-semibold text-indigo-600">
            ✦ Public Roadmap Showcase
          </span>
          <h1 className="mt-4 font-display text-4xl sm:text-5xl font-extrabold tracking-[-0.03em] text-[#0F172A]">
            Prioritize publicly.{' '}
            <span className="bg-gradient-to-r from-[#00BFA6] to-[#0EA5E9] bg-clip-text text-transparent">
              Ship with clarity.
            </span>
          </h1>
          <p className="mt-4 text-base text-slate-600">
            This is a platform showcase of how teams organize customer requests into four transparent stages — without exposing your internal notes or unapproved items.
          </p>
          <div className="mt-7 flex flex-wrap justify-center gap-3">
            <Link to="/live-demo" className="rr-btn-primary !px-6 !py-3">
              Try Live Demo <ArrowRight className="h-4 w-4" />
            </Link>
            <Link to="/register" className="rr-btn-secondary !px-6 !py-3">
              Create Your Board
            </Link>
          </div>
        </div>

        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          {SHOWCASE_COLUMNS.map((col) => (
            <div key={col.key} className="overflow-hidden rounded-2xl border border-[#E2E8F0] bg-white shadow-soft flex flex-col">
              <div className={`flex items-center justify-between border-b ${col.border} ${col.bg} px-4 py-3`}>
                <span className="inline-flex items-center gap-2 text-sm font-bold text-[#0F172A]">
                  <span>{col.emoji}</span>
                  <span>{col.title}</span>
                </span>
                <span className="rounded-full bg-white px-2 py-0.5 font-mono text-[11px] font-bold text-[#0F172A] shadow-sm">
                  {col.items.length}
                </span>
              </div>
              <div className="flex-1 space-y-2.5 bg-[#F8FAFC]/60 p-3">
                {col.items.map((item) => (
                  <div key={item.title} className="rounded-xl border border-[#E2E8F0] bg-white p-3.5 shadow-sm">
                    <div className="flex items-start justify-between gap-2">
                      <span className="text-sm font-semibold text-[#0F172A] leading-snug">{item.title}</span>
                      <span className="inline-flex items-center gap-0.5 rounded-lg border border-[#E2E8F0] bg-[#F8FAFC] px-1.5 py-0.5 font-mono text-[10px] font-bold text-[#0F172A] shrink-0">
                        <ChevronUp className="h-3 w-3 text-[#00BFA6]" /> {item.votes}
                      </span>
                    </div>
                    <div className="mt-2.5 flex flex-wrap items-center gap-1.5">
                      {item.labels.map((lbl) => (
                        <span key={lbl} className={`rounded px-1.5 py-0.5 font-mono text-[9px] font-semibold ${issueLabelClass(lbl)}`}>
                          {lbl}
                        </span>
                      ))}
                      {item.subs > 0 && (
                        <span className="ml-auto inline-flex items-center gap-0.5 font-mono text-[9px] font-semibold text-teal-700">
                          <GitFork className="h-2.5 w-2.5" /> {item.subs}
                        </span>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
      </main>

      <footer className="bg-[#0B1120] py-10 text-center text-white">
        <img src="/brand/logo-dark.png" alt="RoundRobin" className="mx-auto h-7 w-auto object-contain" />
        <p className="mt-2 text-xs text-slate-400">General platform showcase • Sign in via Live Demo to explore an interactive board.</p>
      </footer>
    </div>
  );
}
