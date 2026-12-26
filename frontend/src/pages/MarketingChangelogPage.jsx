import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import MarketingNavbar from '../components/MarketingNavbar';
import { changelogLabelClass } from '../utils/badges';

const PLATFORM_RELEASES = [
  {
    version: 'v3.0.0',
    date: 'Dec 26, 2026',
    labels: ['NEW-IN', 'UI/UX'],
    title: 'Project Octocat, Brand Refresh & Visual Analytics',
    body: 'Switch seamlessly between Paginated List and Structured Table views with Ctrl + Space quick-add, Recharts trend & donut analytics, and official RoundRobin brand assets across light and dark surfaces.',
  },
  {
    version: 'v2.4.0',
    date: 'Dec 18, 2026',
    labels: ['NEW-IN', 'INTEGRATIONS'],
    title: 'Team Resolution Broadcasts & Discord Rich Embeds',
    body: 'Assign issues to resolving teams like Frontend or Platform. The moment an issue transitions to Done, RoundRobin fires an emerald-green Discord embed and notifies every team member and authenticated voter.',
  },
  {
    version: 'v2.2.0',
    date: 'Dec 10, 2026',
    labels: ['IMPROVED', 'SECURITY'],
    title: 'Tiptap Rich-Text Composer & Jsoup XSS Sanitization',
    body: 'Author release notes with headings, code blocks, links, and validated PNG/JPEG/WEBP image uploads. Schedule future launches cleanly with automated 60-second publishing and Safelist.relaxed() HTML sanitization.',
  },
  {
    version: 'v2.0.0',
    date: 'Nov 28, 2026',
    labels: ['FIXED', 'UI/UX'],
    title: '1-Level Sub-Issues & Safe Duplicate Merge',
    body: 'Break complex epics and bugs into actionable sub-issues with live completion progress bars. Merging duplicates now re-parents sub-issues automatically and prevents merging into already merged items.',
  },
];

export default function MarketingChangelogPage() {
  return (
    <div className="min-h-screen flex flex-col bg-[#F8FAFC] text-[#0F172A]">
      <MarketingNavbar />

      <main className="flex-1 mx-auto w-full max-w-4xl px-4 py-14 sm:px-6">
        <div className="text-center mb-12">
          <span className="inline-flex items-center rounded-full bg-indigo-50 px-3.5 py-1 text-xs font-semibold text-indigo-600">
            ✦ Platform Release Notes
          </span>
          <h1 className="mt-4 font-display text-4xl sm:text-5xl font-extrabold tracking-[-0.03em] text-[#0F172A]">
            What’s new in RoundRobin
          </h1>
          <p className="mt-3 text-base text-slate-600">
            A showcase of how teams announce features, fixes, and security upgrades with colored FeedBear pills.
          </p>
          <div className="mt-7 flex flex-wrap justify-center gap-3">
            <Link to="/live-demo" className="rr-btn-primary !px-6 !py-3">
              Try Live Demo <ArrowRight className="h-4 w-4" />
            </Link>
            <Link to="/register" className="rr-btn-secondary !px-6 !py-3">
              Start free
            </Link>
          </div>
        </div>

        <div className="relative space-y-6 before:hidden sm:before:block sm:before:absolute sm:before:left-[144px] sm:before:top-4 sm:before:bottom-4 sm:before:w-px sm:before:bg-[#E2E8F0]">
          {PLATFORM_RELEASES.map((rel) => (
            <article key={rel.version} className="relative sm:grid sm:grid-cols-[124px_1fr] sm:gap-10">
              <div className="mb-2 sm:mb-0 sm:pt-5 sm:pr-2 sm:text-right">
                <div className="font-mono text-xs font-semibold text-slate-500 whitespace-nowrap">{rel.date}</div>
                <span className="mt-1.5 inline-flex rounded-lg bg-[#111827] px-2 py-0.5 font-mono text-[10px] font-bold text-teal-300">
                  {rel.version}
                </span>
              </div>

              <div className="relative rounded-3xl border border-[#E2E8F0] bg-white p-6 shadow-soft">
                <span className="hidden sm:block absolute -left-[26px] top-6 h-3 w-3 rounded-full border-2 border-white bg-[#00BFA6] shadow-sm" />
                <div className="flex flex-wrap gap-2 mb-3">
                  {rel.labels.map((lbl) => (
                    <span key={lbl} className={`rounded-full px-2.5 py-0.5 font-mono text-[10px] font-bold uppercase ${changelogLabelClass(lbl)}`}>
                      {lbl}
                    </span>
                  ))}
                </div>
                <h2 className="font-display text-xl font-extrabold text-[#0F172A]">{rel.title}</h2>
                <p className="mt-2 text-sm leading-relaxed text-slate-600">{rel.body}</p>
              </div>
            </article>
          ))}
        </div>
      </main>

      <footer className="bg-[#0B1120] py-10 text-center text-white">
        <img src="/brand/logo-dark.png" alt="RoundRobin" className="mx-auto h-7 w-auto object-contain" />
        <p className="mt-2 text-xs text-slate-400">Platform changelog showcase • Build your own versioned feed in minutes.</p>
      </footer>
    </div>
  );
}
