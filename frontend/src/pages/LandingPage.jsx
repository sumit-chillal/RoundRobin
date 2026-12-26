import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  ArrowRight,
  BarChart3,
  Bell,
  CheckCircle2,
  ChevronUp,
  Code2,
  Database,
  GitBranch,
  Layers,
  Mail,
  MessageSquare,
  Send,
  Sparkles,
  Star,
  Table2,
  Webhook,
} from 'lucide-react';
import MarketingNavbar from '../components/MarketingNavbar';

const FOLDER_CARDS = [
  {
    id: 'voting',
    tab: 'Idea Voting & Triage',
    leftPct: 0,
    bg: '#EDFCF8',
    border: '#A7F3D0',
    accent: '#00BFA6',
    pillBg: '#D1FAE5',
    titlePre: 'Collect ideas with ',
    titleHi: 'zero friction',
    desc: 'Launch a crisp branded portal where users vote with instant teal feedback, filter by FeedBear emoji statuses, break epics into sub-issues, and collaborate directly with your team.',
    pills: ['Emoji status workflow', '1-level sub-issues', 'Moderation & merge'],
    ctaTo: '/roadmap',
    preview: (
      <div className="relative h-full min-h-[340px] flex flex-col justify-center">
        <div className="space-y-3 pr-2 sm:pr-6">
          {[
            { title: 'Slack & Discord status embeds', votes: 142, status: 'Planned 📆', cls: 'bg-sky-100 text-sky-800', active: true },
            { title: 'Inline Project Octocat editing', votes: 98, status: 'In progress 🚀', cls: 'bg-amber-100 text-amber-800', active: false },
            { title: 'One-click CSV feedback export', votes: 64, status: 'Done ✅', cls: 'bg-emerald-100 text-emerald-800', active: false },
            { title: 'SAML / OIDC Enterprise SSO', votes: 51, status: 'Need your opinion 🗣️', cls: 'bg-teal-100 text-teal-800', active: false },
          ].map((r) => (
            <div key={r.title} className="flex items-center justify-between gap-3 rounded-2xl border border-emerald-200/80 bg-white/95 p-4 shadow-soft">
              <div className="min-w-0">
                <div className="truncate text-sm font-bold text-[#0F172A]">{r.title}</div>
                <span className={`mt-1.5 inline-flex rounded-full px-2.5 py-0.5 text-[10px] font-semibold ${r.cls}`}>{r.status}</span>
              </div>
              <div
                className={`flex flex-col items-center rounded-xl border px-3 py-1.5 font-mono text-xs font-bold shrink-0 ${
                  r.active
                    ? 'border-[#00BFA6] bg-[#00BFA6] text-white shadow-[0_4px_14px_rgba(0,191,166,0.35)]'
                    : 'border-slate-200 bg-white text-slate-700'
                }`}
              >
                <ChevronUp className="h-3.5 w-3.5" />
                {r.votes}
              </div>
            </div>
          ))}
        </div>
        {/* Floating Status Filter Popover */}
        <div className="hidden sm:block absolute -right-1 top-6 w-48 rounded-2xl border border-slate-200 bg-white p-2.5 shadow-float text-xs">
          <div className="px-2 pb-1.5 font-mono text-[9px] font-bold uppercase tracking-wider text-slate-400">Filter Status</div>
          {['Need your opinion 🗣️', 'Planned 📆', 'In progress 🚀', 'Done ✅'].map((lbl, idx) => (
            <div key={lbl} className={`rounded-lg px-2.5 py-1.5 font-medium ${idx === 1 ? 'bg-[#EDFCF8] text-teal-800 font-semibold' : 'text-slate-600'}`}>
              {lbl}
            </div>
          ))}
        </div>
      </div>
    ),
  },
  {
    id: 'widget',
    tab: 'Embeddable Widget',
    leftPct: 20,
    bg: '#ECF9FD',
    border: '#BAE6FD',
    accent: '#0EA5E9',
    pillBg: '#E0F2FE',
    titlePre: 'Capture feedback ',
    titleHi: 'inside your app',
    desc: 'Drop one script tag into any SaaS app or docs site. Users submit bugs with image attachments, track the roadmap, and read changelogs in a spring-animated drawer.',
    pills: ['Attach PNG/JPG/WEBP', 'Scoped X-API-Key API', 'Mobile bottom-sheet'],
    ctaTo: '/live-demo',
    preview: (
      <div className="relative h-full min-h-[340px] flex flex-col justify-center">
        <div className="overflow-hidden rounded-3xl border border-sky-200 bg-white shadow-card">
          <div className="flex items-center justify-between border-b border-slate-100 bg-slate-50 px-4 py-2.5">
            <div className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded-full bg-rose-400" />
              <span className="h-2.5 w-2.5 rounded-full bg-amber-400" />
              <span className="h-2.5 w-2.5 rounded-full bg-emerald-400" />
            </div>
            <span className="rounded-md bg-white border border-slate-200 px-3 py-0.5 font-mono text-[10px] text-slate-500">app.yourcompany.io</span>
            <span className="w-8" />
          </div>
          <div className="grid sm:grid-cols-12 gap-4 p-5 items-end">
            <div className="sm:col-span-6 space-y-3">
              <div className="h-3 w-2/3 rounded bg-slate-200" />
              <div className="h-2.5 w-full rounded bg-slate-100" />
              <div className="h-2.5 w-5/6 rounded bg-slate-100" />
              <pre className="rounded-xl bg-[#0B1120] p-3 font-mono text-[10px] leading-relaxed text-sky-200 overflow-x-auto">
{`<script
  src=".../widget.js"
  data-board="your-app"
  data-color="#00BFA6"
></script>`}
              </pre>
            </div>
            <div className="sm:col-span-6 rounded-2xl border border-slate-200 bg-white shadow-float overflow-hidden">
              <div className="flex items-center justify-between bg-[#111827] px-3 py-2 text-white text-xs font-bold">
                <span className="flex items-center gap-1.5"><img src="/brand/favicon.png" alt="" className="h-4 w-4 rounded" /> RoundRobin</span>
                <span className="font-mono text-[9px] text-teal-300">EMBED</span>
              </div>
              <div className="p-3 space-y-2 text-[11px]">
                <div className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-slate-400">Title: Dark export theme</div>
                <div className="rounded-lg border border-dashed border-sky-300 bg-sky-50 px-2.5 py-1.5 text-sky-700 font-semibold">+ Attach Images (PNG/WEBP)</div>
                <div className="rounded-lg bg-[#00BFA6] py-1.5 text-center font-bold text-white">Submit Feedback</div>
              </div>
            </div>
          </div>
        </div>
        <div className="mt-4 flex justify-end">
          <span className="inline-flex items-center gap-2 rounded-full bg-[#111827] px-4 py-2 text-xs font-semibold text-white shadow-float">
            <img src="/brand/favicon.png" alt="" className="h-4 w-4 rounded" /> Feedback
          </span>
        </div>
      </div>
    ),
  },
  {
    id: 'analytics',
    tab: 'Visual Analytics',
    leftPct: 40,
    bg: '#EFF6FF',
    border: '#BFDBFE',
    accent: '#3B82F6',
    pillBg: '#DBEAFE',
    titlePre: 'Spot trends with ',
    titleHi: 'real-time charts',
    desc: 'Skip manual spreadsheets. Monitor daily submissions, vote velocity, status distribution, and auto-classified sentiment straight from PostgreSQL via interactive Recharts visuals.',
    pills: ['30-day area trends', 'Status donut chart', 'Auto sentiment tags'],
    ctaTo: '/live-demo',
    preview: (
      <div className="relative h-full min-h-[340px] flex flex-col justify-center gap-4">
        <div className="rounded-3xl border border-blue-200 bg-white p-6 shadow-card">
          <div className="flex items-center justify-between mb-4">
            <span className="text-sm font-bold text-[#0F172A] flex items-center gap-2">
              <BarChart3 className="h-4 w-4 text-blue-600" /> Submissions & Vote Velocity
            </span>
            <span className="rounded-full bg-emerald-50 border border-emerald-200 px-2.5 py-0.5 font-mono text-[10px] font-bold text-emerald-700">+34% MoM</span>
          </div>
          <div className="flex items-end gap-2.5 h-36 px-1">
            {[28, 42, 36, 58, 52, 72, 64, 88, 78, 96, 84, 100].map((h, i) => (
              <div key={i} className="flex-1 rounded-t-xl bg-gradient-to-t from-[#3B82F6] via-[#0EA5E9] to-[#00BFA6]" style={{ height: `${h}%` }} />
            ))}
          </div>
          <div className="mt-4 grid grid-cols-3 gap-3 border-t border-slate-100 pt-4 text-center">
            <div className="rounded-xl bg-slate-50 py-2.5"><div className="font-display text-lg font-extrabold text-[#0F172A]">428</div><div className="font-mono text-[9px] text-slate-400">VOTES</div></div>
            <div className="rounded-xl bg-slate-50 py-2.5"><div className="font-display text-lg font-extrabold text-[#0F172A]">68%</div><div className="font-mono text-[9px] text-slate-400">SHIPPED</div></div>
            <div className="rounded-xl bg-slate-50 py-2.5"><div className="font-display text-lg font-extrabold text-[#0F172A]">2.4h</div><div className="font-mono text-[9px] text-slate-400">AVG TRIAGE</div></div>
          </div>
        </div>
        <div className="sm:ml-auto sm:w-64 rounded-2xl border border-indigo-200 bg-white/95 p-3.5 shadow-float flex items-center gap-3">
          <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600 font-bold text-xs">AI</span>
          <div className="text-xs">
            <div className="font-bold text-[#0F172A]">Sentiment Spike Detected</div>
            <div className="text-slate-500">12 new Feature Requests today</div>
          </div>
        </div>
      </div>
    ),
  },
  {
    id: 'octocat',
    tab: 'Project Octocat',
    leftPct: 60,
    bg: '#F3F4FF',
    border: '#C7D2FE',
    accent: '#6366F1',
    pillBg: '#E0E7FF',
    titlePre: 'Triage faster in ',
    titleHi: 'Project Octocat',
    desc: 'Toggle between Paginated List and Structured Table views. Edit titles inline, assign teams, add colored labels, and press Ctrl + Space to capture work instantaneously.',
    pills: ['List & Table views', 'Optimistic locking', 'Ctrl + Space add'],
    ctaTo: '/live-demo',
    preview: (
      <div className="relative h-full min-h-[340px] flex flex-col justify-center">
        <div className="overflow-hidden rounded-3xl border border-indigo-200 bg-white shadow-card">
          <div className="flex items-center gap-2 border-b border-slate-100 bg-slate-50 px-4 py-2.5 text-xs font-semibold">
            <span className="rounded-lg bg-white border border-slate-200 px-3 py-1 shadow-sm text-[#0F172A]">View 1</span>
            <span className="px-2 py-1 text-slate-500">Q2 Roadmap</span>
            <span className="ml-auto rounded-md bg-indigo-50 px-2 py-0.5 font-mono text-[10px] font-bold text-indigo-700">Table • Paginated</span>
          </div>
          <div className="divide-y divide-slate-100 text-xs">
            {[
              { id: '#104', title: 'SAML / OIDC SSO', team: 'Security', status: 'Planned 📆', lbl: 'Q2' },
              { id: '#105', title: 'Webhook retry logs', team: 'Platform', status: 'In progress 🚀', lbl: 'API' },
              { id: '#106', title: 'Scheduled changelogs', team: 'Core', status: 'Done ✅', lbl: 'NEW-IN' },
              { id: '#107', title: 'Mobile swipe drawer', team: 'Frontend', status: 'In progress 🚀', lbl: 'UI/UX' },
            ].map((r) => (
              <div key={r.id} className="grid grid-cols-12 items-center gap-2 px-4 py-3.5 hover:bg-indigo-50/40">
                <span className="col-span-1 font-mono text-slate-400">{r.id}</span>
                <span className="col-span-4 truncate font-semibold text-[#0F172A]">{r.title}</span>
                <span className="col-span-2 truncate text-slate-500">{r.team}</span>
                <span className="col-span-2"><span className="rounded bg-indigo-100 px-1.5 py-0.5 font-mono text-[9px] font-bold text-indigo-700">{r.lbl}</span></span>
                <span className="col-span-3 text-right font-semibold text-[#0F172A]">{r.status}</span>
              </div>
            ))}
          </div>
          <div className="flex items-center justify-between border-t border-slate-100 bg-slate-50 px-4 py-2.5 text-[11px] text-slate-500">
            <span>+ You can use <kbd className="rounded border border-slate-300 bg-white px-1.5 py-0.5 font-mono text-[10px]">Ctrl + Space</kbd> to add an item</span>
            <span className="font-mono font-bold text-slate-700">1 / 3</span>
          </div>
        </div>
      </div>
    ),
  },
  {
    id: 'broadcasts',
    tab: 'Team Broadcasts',
    leftPct: 80,
    bg: '#F8F2FF',
    border: '#E9D5FF',
    accent: '#8B5CF6',
    pillBg: '#F3E8FF',
    titlePre: 'Close the loop with ',
    titleHi: 'auto broadcasts',
    desc: 'Assign issues to Frontend, Platform, or Design. When marked Done, RoundRobin fires an emerald-green Discord embed and emails every team member and voter automatically.',
    pills: ['Discord rich embeds', 'Voter email alerts', 'Scheduled releases'],
    ctaTo: '/changelog',
    preview: (
      <div className="relative h-full min-h-[340px] flex flex-col justify-center gap-4">
        <div className="rounded-3xl border border-violet-300/40 bg-[#0B1120] p-6 text-white shadow-card">
          <div className="flex items-start gap-3.5">
            <div className="h-20 w-1.5 rounded-full bg-emerald-400 shrink-0" />
            <div className="min-w-0 flex-1">
              <div className="font-mono text-[10px] uppercase tracking-wider text-emerald-400">Discord Rich Embed • Resolved</div>
              <div className="mt-1 font-display text-base font-bold">Issue Resolved by Frontend</div>
              <p className="mt-1.5 text-xs leading-relaxed text-slate-300">
                “Mobile filter drawer overlap” shipped in v3.0.0. 18 authenticated voters and 4 team members notified automatically.
              </p>
              <div className="mt-3 flex flex-wrap gap-2 font-mono text-[10px]">
                <span className="rounded bg-white/10 px-2 py-0.5 text-teal-300">Status: DONE</span>
                <span className="rounded bg-white/10 px-2 py-0.5 text-sky-300">Votes: 42</span>
                <span className="rounded bg-white/10 px-2 py-0.5 text-violet-300">Sub-issues: 3/3</span>
              </div>
            </div>
          </div>
        </div>
        <div className="rounded-2xl border border-violet-200 bg-white p-4 shadow-soft space-y-2 text-xs">
          {[
            { time: '18:02:11', txt: 'Status switched to DONE by Admin' },
            { time: '18:02:12', txt: 'Emerald Discord embed delivered (HTTP 204)' },
            { time: '18:02:13', txt: '22 deduplicated emails queued via Mailpit' },
          ].map((ev) => (
            <div key={ev.time} className="flex items-center gap-3">
              <span className="font-mono text-[10px] text-violet-600 font-bold">{ev.time}</span>
              <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
              <span className="text-slate-700 font-medium">{ev.txt}</span>
            </div>
          ))}
        </div>
      </div>
    ),
  },
];

// Thread-free magnetic absorption items
const ABSORB_CHIPS = [
  { text: 'Checkout felt confusing.', tag: 'Widget', y: 12, delay: 0 },
  { text: 'Support never followed up.', tag: 'Email', y: 42, delay: 1.4 },
  { text: 'NPS score 7.2', tag: 'API', y: 70, delay: 2.8 },
  { text: '★★★★★ 5.0 review', tag: 'Discord', y: 26, delay: 4.1, star: true },
];

const APP_TILES = [
  { icon: MessageSquare, color: '#5865F2', y: 58, delay: 0.7 },
  { icon: GitBranch, color: '#0F172A', y: 18, delay: 2.1 },
  { icon: Mail, color: '#7C3AED', y: 78, delay: 3.4 },
  { icon: Webhook, color: '#00BFA6', y: 48, delay: 4.7 },
];

// Right emergence insight cards (no wires/lines!)
const EMERGE_CARDS = [
  { label: 'Team Broadcast', detail: 'Frontend notified via Discord', y: 14, color: '#10B981', delay: 0.4, icon: Bell },
  { label: 'Roadmap • Planned', detail: 'Moved to Planned (128 votes)', y: 42, color: '#0EA5E9', delay: 1.9, icon: Layers },
  { label: 'Sub-issues • 3/3', detail: 'All child tasks resolved', y: 70, color: '#00BFA6', delay: 3.4, icon: CheckCircle2 },
];

const TOOL_TILES = [
  { name: 'Discord', icon: MessageSquare, color: '#5865F2', rotate: -6, delay: 0 },
  { name: 'GitHub', icon: GitBranch, color: '#0F172A', rotate: 4, delay: 0.4 },
  { name: 'React', icon: Sparkles, color: '#0EA5E9', rotate: -3, delay: 0.8 },
  { name: 'Java 21', icon: Code2, color: '#EA580C', rotate: 6, delay: 1.2 },
  { name: 'PostgreSQL', icon: Database, color: '#0284C7', rotate: -5, delay: 1.6 },
  { name: 'Webhooks', icon: Webhook, color: '#00BFA6', rotate: 5, delay: 0.6 },
  { name: 'Mailpit', icon: Mail, color: '#7C3AED', rotate: -4, delay: 1.0 },
];

/** Exact curved-shoulder SVG folder tab with concave S-curve fillets and seamless bottom edge */
function CurvedFolderTab({ card, onClick }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="group relative h-[44px] w-full flex items-center justify-center px-3 focus:outline-none"
      style={{ marginBottom: '-1px' }}
    >
      <svg
        viewBox="0 0 260 44"
        preserveAspectRatio="none"
        className="pointer-events-none absolute inset-0 h-full w-full"
        aria-hidden="true"
      >
        <path
          d="M 0 44 C 18 44, 16 2, 38 2 L 222 2 C 244 2, 242 44, 260 44 Z"
          fill={card.bg}
          stroke={card.border}
          strokeWidth="1.5"
        />
        {/* Erase seam line right under active tab */}
        <line x1="2" y1="43.5" x2="258" y2="43.5" stroke={card.bg} strokeWidth="2.5" />
      </svg>
      <span className="relative z-10 truncate text-[11px] sm:text-xs font-bold tracking-tight text-[#0F172A] group-hover:text-teal-800 transition">
        {card.tab}
      </span>
    </button>
  );
}

export default function LandingPage() {
  const navigate = useNavigate();
  const [heroVotes, setHeroVotes] = useState(142);
  const [heroVoted, setHeroVoted] = useState(false);

  useEffect(() => {
    function onKeyDown(e) {
      const tag = e.target?.tagName?.toLowerCase();
      if (tag === 'input' || tag === 'textarea' || tag === 'select' || e.target?.isContentEditable) return;
      if (e.code === 'Space' && !e.ctrlKey && !e.metaKey && !e.altKey) {
        e.preventDefault();
        navigate('/register');
      }
    }
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [navigate]);

  const scrollToCard = (id) => {
    document.getElementById(`deck-${id}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  return (
    <div className="min-h-screen bg-white text-[#0F172A] overflow-x-clip">
      <MarketingNavbar />

      {/* SurveySparrow Hero Section */}
      <section className="relative overflow-hidden bg-gradient-to-b from-white via-teal-50/40 to-teal-100/60 pt-16 pb-20 sm:pt-24 sm:pb-28">
        <div className="mx-auto max-w-6xl px-4 sm:px-6 text-center">
          <motion.div
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45 }}
            className="inline-flex items-center rounded-full bg-indigo-50/90 border border-indigo-100 px-3.5 py-1.5 text-xs font-semibold text-indigo-600"
          >
            ✦ Turn user feedback into clear roadmaps
          </motion.div>

          <motion.h1
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.05 }}
            className="mx-auto mt-6 max-w-4xl font-display text-[44px] sm:text-[56px] lg:text-[64px] font-extrabold leading-[1.08] tracking-[-0.03em] text-[#0F172A]"
          >
            Stop guessing what
            <br />
            users want{' '}
            <span className="bg-gradient-to-r from-[#00BFA6] to-[#0EA5E9] bg-clip-text text-transparent">
              next
            </span>
          </motion.h1>

          <motion.p
            initial={{ opacity: 0, y: 14 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.12 }}
            className="mx-auto mt-5 max-w-xl text-[17px] sm:text-[19px] leading-relaxed text-slate-600"
          >
            Collect ideas, track sub-issues in Project Octocat, broadcast team wins on Discord, and ship changelogs your customers love.
          </motion.p>

          <motion.div
            initial={{ opacity: 0, y: 14 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.18 }}
            className="mt-8 flex flex-wrap items-center justify-center gap-3.5"
          >
            <Link
              to="/register"
              className="inline-flex h-12 items-center justify-center gap-2 rounded-xl bg-[#111827] hover:bg-slate-800 px-7 text-sm font-semibold text-white shadow-sm transition active:scale-[0.98]"
            >
              Start free <ArrowRight className="h-4 w-4" />
            </Link>
            <Link
              to="/live-demo"
              className="inline-flex h-12 items-center justify-center rounded-xl border border-slate-300 bg-white hover:bg-slate-50 px-7 text-sm font-semibold text-[#0F172A] transition active:scale-[0.98]"
            >
              Try Live Demo
            </Link>
          </motion.div>

          {/* Atmospheric Mist Cards + Centered Interactive Liquid Glass Card */}
          <div className="relative mx-auto mt-14 max-w-4xl">
            <div className="hidden md:block absolute -left-6 top-10 w-56 -rotate-3 rounded-2xl liquid-glass p-4 text-left">
              <div className="font-mono text-[10px] font-bold text-sky-600">PLANNED 📆</div>
              <div className="mt-1 text-xs font-bold text-[#0F172A]">SAML Single Sign-On</div>
              <div className="mt-2 h-1.5 w-3/4 rounded-full bg-sky-200" />
            </div>

            <div className="hidden md:block absolute -right-6 top-12 w-56 rotate-3 rounded-2xl liquid-glass p-4 text-left">
              <div className="font-mono text-[10px] font-bold text-emerald-600">DONE ✅</div>
              <div className="mt-1 text-xs font-bold text-[#0F172A]">Discord Team Broadcasts</div>
              <div className="mt-2 h-1.5 w-full rounded-full bg-emerald-200" />
            </div>

            <motion.div
              initial={{ opacity: 0, y: 24 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.65, delay: 0.25 }}
              className="relative mx-auto max-w-xl rounded-3xl border-2 border-indigo-400/40 bg-white p-6 sm:p-7 text-left shadow-[0_24px_60px_rgba(15,23,42,0.08)]"
            >
              <div className="flex items-center justify-between gap-2">
                <span className="inline-flex items-center gap-1 rounded-full border border-teal-200 bg-[#EDFCF8] px-2.5 py-0.5 text-[11px] font-semibold text-teal-800">
                  🗣️ Need your opinion
                </span>
                <span className="font-mono text-[10px] text-slate-400">RR-142 • Interactive</span>
              </div>

              <h3 className="mt-4 font-display text-xl font-extrabold text-[#0F172A]">
                Keyboard-first Project Octocat workspace
              </h3>
              <p className="mt-1.5 text-sm text-slate-600">
                Switch between Paginated List and Structured Table views, assign resolving teams inline, and press <kbd className="rounded border border-slate-200 bg-slate-50 px-1.5 py-0.5 font-mono text-[10px] text-slate-700">Ctrl + Space</kbd> to add items.
              </p>

              <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
                <div className="flex items-center gap-3">
                  <div className="flex -space-x-2">
                    {['A', 'M', 'L'].map((ch, i) => (
                      <span
                        key={ch}
                        className="inline-flex h-7 w-7 items-center justify-center rounded-full border-2 border-white text-[10px] font-bold text-white"
                        style={{ backgroundColor: ['#0F172A', '#00BFA6', '#0EA5E9'][i] }}
                      >
                        {ch}
                      </span>
                    ))}
                  </div>
                  <span className="text-xs font-medium text-slate-500">Sub-issues: 3/4 Done</span>
                </div>

                <motion.button
                  type="button"
                  animate={heroVoted ? { scale: [1, 1.12, 1] } : { scale: 1 }}
                  whileTap={{ scale: 0.94 }}
                  onClick={() => {
                    setHeroVoted((v) => {
                      const next = !v;
                      setHeroVotes((c) => c + (next ? 1 : -1));
                      return next;
                    });
                  }}
                  className={`inline-flex items-center gap-1.5 rounded-xl border px-3.5 py-2 font-mono text-xs font-bold transition ${
                    heroVoted
                      ? 'border-[#00BFA6] bg-[#00BFA6] text-white shadow-[0_4px_14px_rgba(0,191,166,0.35)]'
                      : 'border-slate-200 bg-white text-slate-700 hover:border-[#00BFA6] hover:text-[#00BFA6]'
                  }`}
                >
                  {heroVoted ? (
                    <svg className="h-3 w-3" viewBox="0 0 24 24" fill="currentColor"><path d="M12 5l8 12H4z" /></svg>
                  ) : (
                    <ChevronUp className="h-4 w-4" />
                  )}
                  {heroVotes}
                </motion.button>
              </div>
            </motion.div>
          </div>
        </div>
      </section>

      {/* Full-Viewport Curved Folder-Tab Feature Deck */}
      <section id="features" className="py-16 sm:py-24">
        <div className="mx-auto max-w-3xl px-4 text-center mb-12">
          <span className="inline-flex rounded-full bg-teal-50 border border-teal-200 px-3 py-1 font-mono text-[10px] font-bold uppercase tracking-wider text-teal-700">
            5 Core Modules
          </span>
          <h2 className="mt-4 font-display text-3xl sm:text-5xl font-extrabold tracking-[-0.03em] text-[#0F172A]">
            Everything you need to close the feedback loop
          </h2>
        </div>

        <div className="relative space-y-12 pb-16">
          {FOLDER_CARDS.map((card, index) => (
            <div
              id={`deck-${card.id}`}
              key={card.id}
              className="sticky top-[82px] mx-auto w-[94vw] max-w-[1320px]"
              style={{ zIndex: 10 + index }}
            >
              {/* Curved-Shoulder SVG Folder Tab Strip */}
              <div className="grid grid-cols-5">
                {FOLDER_CARDS.map((t, tIdx) => (
                  <div key={t.id} className={tIdx === index ? 'block' : 'invisible sm:invisible'}>
                    {tIdx === index && (
                      <CurvedFolderTab card={card} onClick={() => scrollToCard(card.id)} />
                    )}
                  </div>
                ))}
              </div>

              {/* Full-Viewport Card Body (Seamless with active tab!) */}
              <div
                className="flex min-h-[calc(100vh-140px)] flex-col justify-between rounded-[28px] border p-7 sm:p-12 lg:p-14 shadow-[0_18px_50px_-16px_rgba(15,23,42,0.12)]"
                style={{
                  backgroundColor: card.bg,
                  borderColor: card.border,
                  borderTopLeftRadius: index === 0 ? '0px' : '28px',
                  borderTopRightRadius: index === 4 ? '0px' : '28px',
                }}
              >
                <div className="grid flex-1 items-center gap-10 lg:grid-cols-12">
                  {/* Left 48% */}
                  <div className="lg:col-span-5 xl:col-span-5">
                    <span
                      className="inline-flex rounded-full bg-white/80 border px-3 py-1 font-mono text-[10px] font-bold uppercase tracking-wider"
                      style={{ borderColor: card.border, color: card.accent }}
                    >
                      0{index + 1} • {card.tab}
                    </span>
                    <h3 className="mt-5 font-display text-3xl sm:text-[42px] lg:text-[46px] font-extrabold leading-[1.08] tracking-[-0.03em] text-[#0F172A]">
                      {card.titlePre}
                      <span style={{ color: card.accent }}>{card.titleHi}</span>
                    </h3>
                    <p className="mt-4 text-base sm:text-lg leading-relaxed text-slate-700">{card.desc}</p>
                    <div className="mt-7">
                      <Link
                        to={card.ctaTo}
                        className="inline-flex items-center gap-2 rounded-xl bg-[#111827] hover:bg-slate-800 px-6 py-3 text-sm font-semibold text-white shadow-sm transition active:scale-[0.98]"
                      >
                        Know more <ArrowRight className="h-4 w-4" />
                      </Link>
                    </div>
                  </div>

                  {/* Right 52% Full-Bleed Multi-Layer Mockup */}
                  <div className="lg:col-span-7 xl:col-span-7">{card.preview}</div>
                </div>

                {/* Bottom Feature Pill Strip (Sparkle-prefixed) */}
                <div className="mt-8 flex flex-wrap items-center gap-2.5 border-t pt-5" style={{ borderColor: `${card.border}` }}>
                  {card.pills.map((pill) => (
                    <span
                      key={pill}
                      className="inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-semibold text-[#0F172A]"
                      style={{ backgroundColor: card.pillBg, border: `1px solid ${card.border}` }}
                    >
                      <span style={{ color: card.accent }}>✦</span>
                      {pill}
                    </span>
                  ))}
                  <div className="ml-auto hidden sm:flex items-center gap-1.5">
                    {FOLDER_CARDS.map((navCard, navIdx) => (
                      <button
                        key={navCard.id}
                        type="button"
                        onClick={() => scrollToCard(navCard.id)}
                        className={`rounded-full px-2.5 py-1 font-mono text-[10px] font-bold transition ${
                          navIdx === index
                            ? 'bg-[#111827] text-white'
                            : 'bg-white/70 text-slate-500 hover:bg-white'
                        }`}
                      >
                        0{navIdx + 1}
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Unique Thread-Free Magnetic Portal Animation (#0B1120) */}
      <section
        id="workflow"
        className="relative overflow-hidden bg-[#0B1120] py-24 text-white sm:py-32"
        style={{
          backgroundImage:
            'radial-gradient(circle at 50% 56%, rgba(0,191,166,0.22), rgba(45,212,191,0.06) 28%, transparent 58%)',
        }}
      >
        <div className="mx-auto max-w-6xl px-4 sm:px-6">
          <div className="mx-auto max-w-2xl text-center mb-14">
            <h2 className="font-display text-3xl sm:text-5xl font-extrabold tracking-[-0.03em]">
              Go from <span className="text-[#00BFA6]">zero to insight</span> in minutes
            </h2>
            <p className="mt-4 font-mono text-xs sm:text-sm tracking-wide text-slate-300">
              Collect → Triage → Prioritize → Ship — zero clutter, pure signal.
            </p>
          </div>

          {/* Pure Midnight Portal Stage — Zero Lines, Zero Threads! */}
          <div className="relative mx-auto h-[380px] w-full max-w-5xl overflow-hidden">
            {/* LEFT: Free-floating raw feedback chips getting pulled & absorbed into center orb */}
            <div className="hidden sm:block absolute inset-y-0 left-0 w-1/2 pointer-events-none">
              {ABSORB_CHIPS.map((chip) => (
                <motion.div
                  key={chip.text}
                  style={{ top: `${chip.y}%` }}
                  initial={{ x: 0, opacity: 0, scale: 0.92 }}
                  animate={{
                    x: ['0%', '62%', '96%'],
                    opacity: [0, 1, 0],
                    scale: [0.95, 1, 0.15],
                  }}
                  transition={{
                    duration: 5.2,
                    repeat: Infinity,
                    ease: 'easeInOut',
                    delay: chip.delay,
                    times: [0, 0.55, 1],
                  }}
                  className="absolute left-0 flex items-center gap-2 rounded-2xl border border-white/15 bg-white/10 px-3.5 py-2.5 backdrop-blur-md shadow-lg"
                >
                  {chip.star && <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" />}
                  <span className="text-xs font-medium text-white whitespace-nowrap">{chip.text}</span>
                  <span className="rounded bg-teal-400/20 px-1.5 py-0.5 font-mono text-[9px] font-bold text-teal-300">{chip.tag}</span>
                </motion.div>
              ))}

              {APP_TILES.map((tile, i) => {
                const Icon = tile.icon;
                return (
                  <motion.div
                    key={i}
                    style={{ top: `${tile.y}%` }}
                    initial={{ x: 10, opacity: 0, scale: 0.8 }}
                    animate={{
                      x: ['4%', '52%', '92%'],
                      opacity: [0, 0.95, 0],
                      scale: [0.9, 1, 0.15],
                    }}
                    transition={{
                      duration: 5.6,
                      repeat: Infinity,
                      ease: 'easeInOut',
                      delay: tile.delay,
                      times: [0, 0.5, 1],
                    }}
                    className="absolute left-4 flex h-11 w-11 items-center justify-center rounded-2xl bg-white shadow-xl"
                  >
                    <Icon className="h-5 w-5" style={{ color: tile.color }} />
                  </motion.div>
                );
              })}
            </div>

            {/* CENTER: Luminous RoundRobin Orb with Ripple Pulses */}
            <div className="absolute left-1/2 top-1/2 z-20 -translate-x-1/2 -translate-y-1/2 flex flex-col items-center">
              <motion.div
                animate={{ scale: [1, 1.8], opacity: [0.55, 0] }}
                transition={{ duration: 2.6, repeat: Infinity, ease: 'easeOut' }}
                className="absolute h-28 w-28 rounded-full border border-[#2DD4BF]/60"
              />
              <motion.div
                animate={{ scale: [1, 2.25], opacity: [0.35, 0] }}
                transition={{ duration: 2.6, repeat: Infinity, ease: 'easeOut', delay: 1.3 }}
                className="absolute h-28 w-28 rounded-full border border-[#00BFA6]/40"
              />
              <motion.div
                animate={{ scale: [1, 1.08, 1] }}
                transition={{ duration: 2.6, repeat: Infinity, ease: 'easeInOut' }}
                className="relative flex h-24 w-24 items-center justify-center rounded-full border border-teal-200/70 bg-white shadow-[0_0_80px_rgba(0,191,166,0.65),0_0_24px_rgba(45,212,191,0.5)]"
              >
                <img src="/brand/icon-teal.png" alt="RoundRobin Hub" className="h-14 w-14 object-contain" />
              </motion.div>
              <span className="mt-5 font-mono text-[10px] font-semibold uppercase tracking-[0.2em] text-teal-300">
                Magnetic Hub
              </span>
            </div>

            {/* RIGHT: Structured Dark-Glass Insight & Action Cards Emerging from Behind Orb */}
            <div className="hidden sm:block absolute inset-y-0 right-0 w-1/2 pointer-events-none">
              {EMERGE_CARDS.map((card) => {
                const Icon = card.icon;
                return (
                  <motion.div
                    key={card.label}
                    style={{ top: `${card.y}%` }}
                    initial={{ x: -20, opacity: 0, scale: 0.35 }}
                    animate={{
                      x: ['0%', '45%', '92%'],
                      opacity: [0, 1, 0],
                      scale: [0.35, 1, 0.94],
                    }}
                    transition={{
                      duration: 5.2,
                      repeat: Infinity,
                      ease: 'easeOut',
                      delay: card.delay,
                      times: [0, 0.42, 1],
                    }}
                    className="absolute left-0 w-64 liquid-glass-dark rounded-2xl px-4 py-3"
                  >
                    <div className="flex items-center gap-2 text-xs font-bold text-white">
                      <Icon className="h-4 w-4 shrink-0" style={{ color: card.color }} />
                      <span className="truncate">{card.label}</span>
                    </div>
                    <div className="mt-1 text-[11px] text-slate-300 truncate">{card.detail}</div>
                  </motion.div>
                );
              })}
            </div>

            {/* Compact Mobile Fallback List */}
            <div className="sm:hidden absolute inset-x-0 bottom-0 grid grid-cols-1 gap-2 px-2">
              {EMERGE_CARDS.map((card) => (
                <div key={card.label} className="liquid-glass-dark rounded-xl px-3.5 py-2.5 text-xs">
                  <div className="font-bold text-white">{card.label}</div>
                  <div className="text-slate-300 text-[11px]">{card.detail}</div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Floating 3D Icon Cloud */}
      <section className="mx-auto max-w-6xl px-4 py-20 sm:px-6 text-center">
        <span className="rr-micro text-[#0D9488]">Ecosystem</span>
        <h2 className="mt-2 font-display text-3xl sm:text-4xl font-extrabold text-[#0F172A]">
          Works with the tools you already use
        </h2>
        <div className="mt-12 flex flex-wrap items-center justify-center gap-5 sm:gap-7">
          {TOOL_TILES.map((tool) => {
            const Icon = tool.icon;
            return (
              <motion.div
                key={tool.name}
                animate={{ y: [0, -8, 0] }}
                transition={{ duration: 3.8, repeat: Infinity, ease: 'easeInOut', delay: tool.delay }}
                style={{ rotate: `${tool.rotate}deg` }}
                className="flex flex-col items-center gap-2 rounded-2xl border border-[#E2E8F0] bg-white px-5 py-4 shadow-card hover:shadow-float transition"
              >
                <span
                  className="inline-flex h-11 w-11 items-center justify-center rounded-xl text-white shadow-sm"
                  style={{ backgroundColor: tool.color }}
                >
                  <Icon className="h-5 w-5" />
                </span>
                <span className="font-mono text-[11px] font-semibold text-[#0F172A]">{tool.name}</span>
              </motion.div>
            );
          })}
        </div>
      </section>

      {/* Dark Footer with Official logo-dark.png */}
      <footer className="bg-[#0B1120] py-16 text-white">
        <div className="mx-auto max-w-6xl px-4 sm:px-6">
          <div className="flex flex-col items-center border-b border-white/10 pb-12 text-center">
            <h3 className="font-display text-3xl sm:text-4xl font-extrabold">
              Ready to ship what users actually ask for?
            </h3>
            <p className="mt-3 max-w-md text-sm text-slate-400">
              Start free, explore the Live Demo chooser, or connect your own website in under two minutes.
            </p>
            <div className="mt-7 flex flex-wrap justify-center gap-3">
              <Link to="/register" className="rr-btn-teal !px-6 !py-3">
                Start free <Send className="h-4 w-4" />
              </Link>
              <Link to="/live-demo" className="inline-flex items-center gap-2 rounded-xl border border-white/15 bg-white/5 hover:bg-white/10 px-6 py-3 text-sm font-semibold text-white transition">
                <Table2 className="h-4 w-4 text-teal-300" /> Try Live Demo
              </Link>
            </div>
            <button
              type="button"
              onClick={() => navigate('/register')}
              className="mt-6 inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/5 px-4 py-1.5 font-mono text-xs text-slate-300 hover:border-teal-400/40 hover:text-white transition"
            >
              Press
              <kbd className="rounded bg-white/15 px-2 py-0.5 text-[11px] font-bold text-teal-300">Space</kbd>
              to start
            </button>
          </div>

          <div className="mt-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-400">
            <img src="/brand/logo-dark.png" alt="RoundRobin" className="h-8 w-auto object-contain" />
            <div className="flex items-center gap-6">
              <Link to="/live-demo" className="hover:text-white transition">Live Demo</Link>
              <Link to="/roadmap" className="hover:text-white transition">Roadmap</Link>
              <Link to="/changelog" className="hover:text-white transition">Changelog</Link>
              <Link to="/login" className="hover:text-white transition">Sign in</Link>
            </div>
          </div>
        </div>
      </footer>
    </div>
  );
}
