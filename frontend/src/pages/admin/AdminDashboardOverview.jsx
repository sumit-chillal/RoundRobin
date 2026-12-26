import React, { useEffect, useMemo, useState } from 'react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  ArrowUpRight,
  CheckCircle2,
  ChevronUp,
  Clock,
  MessageSquare,
  ThumbsUp,
} from 'lucide-react';
import { api } from '../../api';
import { useTheme } from '../../context/ThemeContext';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';
import { sentimentBadgeClass, statusBadgeClass, statusEmoji, statusLabel } from '../../utils/badges';

const STATUS_COLORS = {
  NEED_YOUR_OPINION: '#00BFA6',
  PLANNED: '#0EA5E9',
  IN_PROGRESS: '#F59E0B',
  DONE: '#10B981',
  NOT_NOW: '#94A3B8',
  NOT_SET: '#CBD5E1',
};

const SENTIMENT_COLORS = {
  FEATURE_REQUEST: '#6366F1',
  BUG: '#F43F5E',
  POSITIVE: '#10B981',
  NEUTRAL: '#94A3B8',
  NEGATIVE: '#F97316',
};

function DarkTooltip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-xl border border-white/10 bg-[#0F172A] px-3 py-2 text-xs text-white shadow-float">
      {label && <div className="mb-1 font-mono text-[10px] text-slate-400">{label}</div>}
      {payload.map((entry) => (
        <div key={entry.name} className="flex items-center gap-2 font-medium">
          <span className="h-2 w-2 rounded-full" style={{ backgroundColor: entry.color || entry.fill }} />
          <span className="text-slate-300">{entry.name}:</span>
          <span className="font-mono font-bold text-white">{entry.value}</span>
        </div>
      ))}
    </div>
  );
}

export default function AdminDashboardOverview() {
  const { theme } = useTheme();
  const isDark = theme === 'dark';
  const { selectedBoard, analytics, items, moderationQueue } = useAdminWorkspace();
  const [days, setDays] = useState(30);
  const [series, setSeries] = useState([]);

  useEffect(() => {
    if (!selectedBoard) return;
    let active = true;
    api.getAnalyticsTimeseries(selectedBoard.id, days)
      .then((res) => {
        if (!active) return;
        setSeries((res.points || []).map((p) => ({
          date: p.date.slice(5), // MM-DD
          Feedback: p.feedbackCount,
          Votes: p.voteCount,
        })));
      })
      .catch(() => {
        if (active) setSeries([]);
      });
    return () => { active = false; };
  }, [selectedBoard, days]);

  const totalIdeas = analytics?.totalFeedback ?? items.length;
  const totalVotes = useMemo(() => items.reduce((sum, i) => sum + (i.voteCount || 0), 0), [items]);
  const statusCounts = analytics?.countsByStatus || {};
  const sentimentCounts = analytics?.countsBySentiment || {};
  const doneCount = statusCounts.DONE || 0;
  const completionRate = totalIdeas > 0 ? Math.round((doneCount / totalIdeas) * 100) : 0;

  const statusData = useMemo(
    () =>
      Object.entries(statusCounts)
        .filter(([k, v]) => k !== 'MERGED' && v > 0)
        .map(([k, v]) => ({ name: statusLabel(k), key: k, value: v, color: STATUS_COLORS[k] || '#94A3B8' })),
    [statusCounts]
  );

  const sentimentData = useMemo(
    () =>
      Object.entries(sentimentCounts).map(([k, v]) => ({
        name: k.replace('_', ' '),
        key: k,
        count: v,
        fill: SENTIMENT_COLORS[k] || '#94A3B8',
      })),
    [sentimentCounts]
  );

  const mostVoted = analytics?.mostVoted || [];
  const maxVotes = Math.max(...mostVoted.map((m) => m.voteCount || 0), 1);

  const panelCls = isDark
    ? 'rounded-3xl liquid-glass-dark text-white'
    : 'rounded-3xl liquid-glass text-[#0F172A]';
  const mutedCls = isDark ? 'text-slate-400' : 'text-slate-500';
  const gridStroke = isDark ? 'rgba(148,163,184,0.12)' : '#E2E8F0';
  const axisStroke = isDark ? '#94A3B8' : '#64748B';

  const kpis = [
    { label: 'Total Ideas', value: totalIdeas, delta: '+12% mo', icon: MessageSquare, iconBg: isDark ? 'bg-[#00BFA6]/15 text-[#2DD4BF]' : 'bg-[#E6FAF5] text-[#0D9488]' },
    { label: 'Total Votes', value: totalVotes, delta: 'Live DB', icon: ThumbsUp, iconBg: isDark ? 'bg-sky-500/15 text-sky-400' : 'bg-[#EDF4FF] text-sky-700' },
    { label: 'Completion Rate', value: `${completionRate}%`, delta: `${doneCount} shipped`, icon: CheckCircle2, iconBg: isDark ? 'bg-emerald-500/15 text-emerald-400' : 'bg-emerald-50 text-emerald-700' },
    { label: 'Pending Moderation', value: moderationQueue.length, delta: selectedBoard?.requireApproval ? 'Gate ON' : 'Auto-live', icon: Clock, iconBg: isDark ? 'bg-amber-500/15 text-amber-400' : 'bg-amber-50 text-amber-700' },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <span className="font-mono text-[10px] font-semibold uppercase tracking-wider text-[#00BFA6]">Visual Analytics</span>
          <h1 className="mt-1 font-display text-2xl sm:text-3xl font-extrabold">
            {selectedBoard?.name || 'Workspace'} Overview
          </h1>
        </div>
        <div className={`inline-flex rounded-xl border p-1 ${isDark ? 'border-white/10 bg-[#0F172A]' : 'border-[#E2E8F0] bg-white'}`}>
          {[14, 30].map((d) => (
            <button
              key={d}
              type="button"
              onClick={() => setDays(d)}
              className={`rounded-lg px-3 py-1 font-mono text-xs font-semibold transition ${
                days === d
                  ? 'bg-[#111827] text-teal-300'
                  : isDark ? 'text-slate-400 hover:text-white' : 'text-slate-500 hover:text-[#0F172A]'
              }`}
            >
              {d}d
            </button>
          ))}
        </div>
      </div>

      {/* Top 4 KPI Cards */}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {kpis.map(({ label, value, delta, icon: Icon, iconBg }) => (
          <div key={label} className={`${panelCls} p-5`}>
            <div className="flex items-center justify-between">
              <span className={`text-xs font-semibold ${mutedCls}`}>{label}</span>
              <span className={`inline-flex h-8 w-8 items-center justify-center rounded-xl ${iconBg}`}>
                <Icon className="h-4 w-4" />
              </span>
            </div>
            <div className="mt-3 flex items-baseline justify-between gap-2">
              <span className="font-display text-3xl font-extrabold tracking-tight">{value}</span>
              <span className="inline-flex items-center gap-0.5 font-mono text-[10px] font-semibold text-[#00BFA6]">
                <ArrowUpRight className="h-3 w-3" /> {delta}
              </span>
            </div>
          </div>
        ))}
      </div>

      {/* Trend AreaChart + Status Donut */}
      <div className="grid gap-6 lg:grid-cols-12">
        <section className={`${panelCls} p-5 lg:col-span-8`}>
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="font-display text-base font-bold">Submissions & Votes Trend</h2>
              <p className={`text-xs ${mutedCls}`}>Real-time daily activity from PostgreSQL (last {days} days)</p>
            </div>
          </div>
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={series} margin={{ top: 8, right: 8, left: -18, bottom: 0 }}>
                <defs>
                  <linearGradient id="rrVotesGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#00BFA6" stopOpacity={0.35} />
                    <stop offset="95%" stopColor="#00BFA6" stopOpacity={0} />
                  </linearGradient>
                  <linearGradient id="rrFbGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#0EA5E9" stopOpacity={0.3} />
                    <stop offset="95%" stopColor="#0EA5E9" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke={gridStroke} vertical={false} />
                <XAxis dataKey="date" tick={{ fontSize: 10, fill: axisStroke }} tickLine={false} axisLine={false} />
                <YAxis allowDecimals={false} tick={{ fontSize: 10, fill: axisStroke }} tickLine={false} axisLine={false} />
                <Tooltip content={<DarkTooltip />} />
                <Area type="monotone" dataKey="Votes" stroke="#00BFA6" strokeWidth={2.2} fill="url(#rrVotesGrad)" />
                <Area type="monotone" dataKey="Feedback" stroke="#0EA5E9" strokeWidth={2} fill="url(#rrFbGrad)" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </section>

        <section className={`${panelCls} p-5 lg:col-span-4 flex flex-col`}>
          <h2 className="font-display text-base font-bold">Status Breakdown</h2>
          <p className={`text-xs ${mutedCls} mb-2`}>Distribution across roadmap stages</p>
          <div className="h-48 w-full">
            {statusData.length === 0 ? (
              <div className={`flex h-full items-center justify-center text-xs ${mutedCls}`}>No items yet</div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={statusData}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="50%"
                    innerRadius={48}
                    outerRadius={74}
                    paddingAngle={3}
                  >
                    {statusData.map((entry) => (
                      <Cell key={entry.key} fill={entry.color} stroke="none" />
                    ))}
                  </Pie>
                  <Tooltip content={<DarkTooltip />} />
                </PieChart>
              </ResponsiveContainer>
            )}
          </div>
          <div className="mt-2 space-y-1.5 text-xs">
            {statusData.map((s) => (
              <div key={s.key} className="flex items-center justify-between">
                <span className="inline-flex items-center gap-2">
                  <span className="h-2.5 w-2.5 rounded-full" style={{ backgroundColor: s.color }} />
                  <span className={mutedCls}>{s.name}</span>
                </span>
                <span className="font-mono font-bold">{s.value}</span>
              </div>
            ))}
          </div>
        </section>
      </div>

      {/* Sentiment BarChart + Leaderboard */}
      <div className="grid gap-6 lg:grid-cols-12">
        <section className={`${panelCls} p-5 lg:col-span-5`}>
          <h2 className="font-display text-base font-bold">Sentiment Distribution</h2>
          <p className={`text-xs ${mutedCls} mb-4`}>Auto-tagged on feedback creation</p>
          <div className="h-60 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={sentimentData} layout="vertical" margin={{ top: 0, right: 16, left: 20, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke={gridStroke} horizontal={false} />
                <XAxis type="number" allowDecimals={false} tick={{ fontSize: 10, fill: axisStroke }} tickLine={false} axisLine={false} />
                <YAxis type="category" dataKey="name" width={104} tick={{ fontSize: 10, fill: axisStroke }} tickLine={false} axisLine={false} />
                <Tooltip content={<DarkTooltip />} />
                <Bar dataKey="count" radius={[0, 8, 8, 0]} barSize={20}>
                  {sentimentData.map((entry) => (
                    <Cell key={entry.key} fill={entry.fill} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </section>

        <section className={`${panelCls} p-5 lg:col-span-7 overflow-hidden`}>
          <h2 className="font-display text-base font-bold mb-1">Top Voted Leaderboard</h2>
          <p className={`text-xs ${mutedCls} mb-4`}>Visual vote-share across leading requests</p>
          <div className="space-y-3">
            {mostVoted.map((item) => {
              const pct = Math.round(((item.voteCount || 0) / maxVotes) * 100);
              return (
                <div key={item.id} className="space-y-1.5">
                  <div className="flex items-center justify-between gap-3 text-xs">
                    <div className="min-w-0 flex items-center gap-2">
                      <span className="truncate font-semibold">{item.title}</span>
                      <span className={`hidden sm:inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[10px] font-semibold ${statusBadgeClass(item.status)}`}>
                        {statusEmoji(item.status)} {statusLabel(item.status)}
                      </span>
                    </div>
                    <span className="inline-flex items-center gap-1 font-mono font-bold text-[#00BFA6] shrink-0">
                      <ChevronUp className="h-3.5 w-3.5" /> {item.voteCount}
                    </span>
                  </div>
                  <div className={`h-1.5 w-full overflow-hidden rounded-full ${isDark ? 'bg-white/10' : 'bg-slate-100'}`}>
                    <div
                      className="h-full rounded-full bg-gradient-to-r from-[#00BFA6] to-[#0EA5E9]"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                </div>
              );
            })}
            {mostVoted.length === 0 && (
              <div className={`py-8 text-center text-xs ${mutedCls}`}>No feedback items yet.</div>
            )}
          </div>
        </section>
      </div>
    </div>
  );
}
