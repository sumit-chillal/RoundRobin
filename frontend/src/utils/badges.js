export const STATUS_OPTIONS = [
  'NOT_SET',
  'NOT_NOW',
  'NEED_YOUR_OPINION',
  'PLANNED',
  'IN_PROGRESS',
  'DONE',
  'MERGED',
];

export const MODERATABLE_STATUS_OPTIONS = [
  'NOT_SET',
  'NOT_NOW',
  'NEED_YOUR_OPINION',
  'PLANNED',
  'IN_PROGRESS',
  'DONE',
];

export const FEEDBEAR_STATUS_FILTER_OPTIONS = [
  { value: 'ALL', label: 'All', emoji: '' },
  { value: 'NOT_DONE', label: 'Not done', emoji: '○' },
  { value: 'NOT_SET', label: 'Not set', emoji: '⚪' },
  { value: 'NOT_NOW', label: 'Not now', emoji: '⏸️' },
  { value: 'NEED_YOUR_OPINION', label: 'Need your opinion', emoji: '🗣️' },
  { value: 'PLANNED', label: 'Planned', emoji: '📆' },
  { value: 'IN_PROGRESS', label: 'In progress', emoji: '🚀' },
  { value: 'DONE', label: 'Done', emoji: '✅' },
];

export const SENTIMENT_OPTIONS = ['POSITIVE', 'NEUTRAL', 'NEGATIVE', 'FEATURE_REQUEST', 'BUG'];
export const CATEGORY_OPTIONS = ['Feature', 'Bug', 'UX', 'Integration', 'Security', 'Improvement', 'Performance', 'General'];
export const WEBHOOK_EVENTS = ['FEEDBACK_CREATED', 'STATUS_CHANGED', 'ANNOUNCEMENT_PUBLISHED'];
export const CHANGELOG_LABEL_OPTIONS = ['NEW-IN', 'FIXED', 'IMPROVED', 'UI/UX', 'SECURITY', 'INTEGRATIONS'];
export const ISSUE_LABEL_OPTIONS = ['NEW-IN', 'UI/UX', 'BUG', 'SECURITY', 'Q1', 'Q2', 'PRIORITY', 'INTEGRATIONS', 'API'];

export function statusEmoji(status) {
  switch (status) {
    case 'NEED_YOUR_OPINION': return '🗣️';
    case 'PLANNED': return '📆';
    case 'IN_PROGRESS': return '🚀';
    case 'DONE': return '✅';
    case 'NOT_NOW': return '⏸️';
    case 'MERGED': return '🔀';
    default: return '⚪';
  }
}

export function statusLabel(status) {
  switch (status) {
    case 'NEED_YOUR_OPINION': return 'Need your opinion';
    case 'PLANNED': return 'Planned';
    case 'IN_PROGRESS': return 'In progress';
    case 'DONE': return 'Done';
    case 'NOT_NOW': return 'Not now';
    case 'NOT_SET': return 'Not set';
    case 'MERGED': return 'Merged';
    default: return status || 'Not set';
  }
}

export function statusBadgeClass(status) {
  switch (status) {
    case 'PLANNED':
      return 'bg-sky-50 text-sky-700 border border-sky-200';
    case 'IN_PROGRESS':
      return 'bg-amber-50 text-amber-700 border border-amber-200';
    case 'DONE':
      return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
    case 'NEED_YOUR_OPINION':
      return 'bg-teal-50 text-teal-700 border border-teal-200';
    case 'NOT_NOW':
      return 'bg-slate-100 text-slate-600 border border-slate-200';
    case 'MERGED':
      return 'bg-violet-50 text-violet-700 border border-violet-200';
    default:
      return 'bg-slate-50 text-slate-600 border border-slate-200';
  }
}

export function statusDotClass(status) {
  switch (status) {
    case 'PLANNED': return 'bg-sky-500';
    case 'IN_PROGRESS': return 'bg-amber-500';
    case 'DONE': return 'bg-emerald-500';
    case 'NEED_YOUR_OPINION': return 'bg-teal-500';
    case 'NOT_NOW': return 'bg-slate-400';
    case 'MERGED': return 'bg-violet-500';
    default: return 'bg-slate-300';
  }
}

export function sentimentBadgeClass(sentiment) {
  switch (sentiment) {
    case 'BUG':
      return 'bg-rose-50 text-rose-700 border border-rose-200';
    case 'NEGATIVE':
      return 'bg-orange-50 text-orange-700 border border-orange-200';
    case 'POSITIVE':
      return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
    case 'FEATURE_REQUEST':
      return 'bg-violet-50 text-violet-700 border border-violet-200';
    default:
      return 'bg-slate-50 text-slate-600 border border-slate-200';
  }
}

export function changelogLabelClass(label) {
  const key = (label || '').trim().toUpperCase();
  switch (key) {
    case 'NEW-IN':
      return 'bg-teal-50 text-teal-700 border border-teal-200';
    case 'FIXED':
      return 'bg-rose-50 text-rose-700 border border-rose-200';
    case 'IMPROVED':
      return 'bg-sky-50 text-sky-700 border border-sky-200';
    case 'UI/UX':
      return 'bg-violet-50 text-violet-700 border border-violet-200';
    case 'SECURITY':
      return 'bg-amber-50 text-amber-700 border border-amber-200';
    case 'INTEGRATIONS':
      return 'bg-indigo-50 text-indigo-700 border border-indigo-200';
    default:
      return 'bg-slate-100 text-slate-700 border border-slate-200';
  }
}

export function issueLabelClass(label) {
  const key = (label || '').trim().toUpperCase();
  const palette = {
    'NEW-IN': 'bg-teal-50 text-teal-700 border-teal-200',
    'UI/UX': 'bg-violet-50 text-violet-700 border-violet-200',
    'BUG': 'bg-rose-50 text-rose-700 border-rose-200',
    'SECURITY': 'bg-amber-50 text-amber-700 border-amber-200',
    'Q1': 'bg-sky-50 text-sky-700 border-sky-200',
    'Q2': 'bg-cyan-50 text-cyan-700 border-cyan-200',
    'PRIORITY': 'bg-orange-50 text-orange-700 border-orange-200',
    'INTEGRATIONS': 'bg-indigo-50 text-indigo-700 border-indigo-200',
    'API': 'bg-emerald-50 text-emerald-700 border-emerald-200',
  };
  return `border ${palette[key] || 'bg-slate-100 text-slate-700 border-slate-200'}`;
}

export function parseLabels(str) {
  if (!str) return [];
  return str
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);
}

export function formatDate(iso) {
  if (!iso) return '—';
  try {
    return new Date(iso).toLocaleDateString(undefined, {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
    });
  } catch {
    return iso;
  }
}

export function stripHtml(html) {
  if (!html) return '';
  return html.replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim();
}

export function extractImages(html) {
  if (!html) return [];
  const matches = [...html.matchAll(/<img[^>]+src=["']([^"']+)["'][^>]*>/gi)];
  return matches.map((m) => m[1]);
}

export function resolveUploadUrl(url) {
  if (!url) return '';
  if (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('data:')) return url;
  const apiBase = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';
  const origin = apiBase.replace(/\/api\/v1\/?$/, '');
  return `${origin}${url.startsWith('/') ? url : `/${url}`}`;
}
