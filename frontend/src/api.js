const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

export function getApiOrigin() {
  return API_BASE.replace(/\/api\/v1\/?$/, '');
}

export function getStoredToken() {
  return localStorage.getItem('rr_token');
}

export function getVoterFingerprint() {
  let fp = localStorage.getItem('rr_voter_fp');
  if (!fp) {
    fp = `web_${crypto.randomUUID()}`;
    localStorage.setItem('rr_voter_fp', fp);
  }
  return fp;
}

async function request(path, { method = 'GET', body, token, headers = {} } = {}) {
  const finalHeaders = {
    'X-Voter-Fingerprint': getVoterFingerprint(),
    ...headers,
  };
  if (body !== undefined && !(body instanceof FormData)) {
    finalHeaders['Content-Type'] = 'application/json';
  }
  const authToken = token !== undefined ? token : getStoredToken();
  if (authToken) {
    finalHeaders.Authorization = `Bearer ${authToken}`;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers: finalHeaders,
    body: body === undefined ? undefined : body instanceof FormData ? body : JSON.stringify(body),
  });

  if (res.status === 204) {
    return null;
  }

  const contentType = res.headers.get('content-type') || '';
  const data = contentType.includes('application/json') ? await res.json() : await res.text();

  if (!res.ok) {
    const message = typeof data === 'object' && data?.message ? data.message : `Request failed (${res.status})`;
    const err = new Error(message);
    err.status = res.status;
    err.fieldErrors = typeof data === 'object' ? data?.fieldErrors || {} : {};
    throw err;
  }
  return data;
}

export const api = {
  // Auth
  login: (email, password) => request('/auth/login', { method: 'POST', body: { email, password }, token: null }),
  register: (name, email, password) => request('/auth/register', { method: 'POST', body: { name, email, password }, token: null }),
  me: () => request('/auth/me'),

  // Public board & feedback
  getBoard: (slug, params = {}) => {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '' && v !== 'ALL') {
        qs.set(k, v);
      }
    });
    const suffix = qs.toString() ? `?${qs.toString()}` : '';
    return request(`/board/${encodeURIComponent(slug)}${suffix}`);
  },
  getBoardItem: (slug, itemSlug) =>
    request(`/board/${encodeURIComponent(slug)}/item/${encodeURIComponent(itemSlug)}`),
  submitFeedback: (payload) => request('/feedback', { method: 'POST', body: payload }),
  getSubIssues: (parentId) => request(`/feedback/${encodeURIComponent(parentId)}/sub-issues`),
  createSubIssue: (parentId, payload) =>
    request(`/feedback/${encodeURIComponent(parentId)}/sub-issues`, { method: 'POST', body: payload }),
  toggleVote: (feedbackId) =>
    request(`/vote/${encodeURIComponent(feedbackId)}`, {
      method: 'POST',
      body: { voterFingerprint: getVoterFingerprint() },
    }),
  getComments: (feedbackId) => request(`/feedback/${encodeURIComponent(feedbackId)}/comments`),
  postComment: (feedbackId, payload) =>
    request(`/feedback/${encodeURIComponent(feedbackId)}/comments`, { method: 'POST', body: payload }),
  getRoadmap: (boardSlug) => request(`/roadmap?boardSlug=${encodeURIComponent(boardSlug)}`),
  getAnnouncements: (boardSlug) => request(`/announcements?boardSlug=${encodeURIComponent(boardSlug)}`),

  // Image Uploads
  uploadImage: (file) => {
    const form = new FormData();
    form.append('file', file);
    return request('/uploads/images', { method: 'POST', body: form });
  },

  // Admin
  listBoards: () => request('/admin/boards'),
  createBoard: (payload) => request('/boards', { method: 'POST', body: payload }),
  listBoardFeedbackAdmin: (boardId) => request(`/admin/boards/${encodeURIComponent(boardId)}/feedback`),
  listBoardFeedbackAdminPaged: (boardId, { page = 0, size = 10, status, q } = {}) => {
    const qs = new URLSearchParams({ page: String(page), size: String(size) });
    if (status && status !== 'ALL') qs.set('status', status);
    if (q && q.trim()) qs.set('q', q.trim());
    return request(`/admin/boards/${encodeURIComponent(boardId)}/feedback/paged?${qs.toString()}`);
  },
  getAnalyticsTimeseries: (boardId, days = 30) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/analytics/timeseries?days=${encodeURIComponent(days)}`),
  updateFeedbackStatus: (feedbackId, payload) =>
    request(`/admin/feedback/${encodeURIComponent(feedbackId)}/status`, { method: 'PATCH', body: payload }),
  inlineUpdateFeedback: (feedbackId, payload) =>
    request(`/admin/feedback/${encodeURIComponent(feedbackId)}/inline`, { method: 'PATCH', body: payload }),
  getModerationQueue: (boardId) => request(`/admin/boards/${encodeURIComponent(boardId)}/moderation-queue`),
  approveFeedback: (feedbackId) =>
    request(`/admin/feedback/${encodeURIComponent(feedbackId)}/approve`, { method: 'POST' }),
  updateVisibility: (feedbackId, visibleOnRoadmap) =>
    request(`/admin/feedback/${encodeURIComponent(feedbackId)}/visibility`, {
      method: 'PATCH',
      body: { visibleOnRoadmap },
    }),
  deleteFeedback: (feedbackId) =>
    request(`/admin/feedback/${encodeURIComponent(feedbackId)}`, { method: 'DELETE' }),
  mergeFeedback: (sourceId, targetId) =>
    request(`/admin/feedback/${encodeURIComponent(sourceId)}/merge/${encodeURIComponent(targetId)}`, { method: 'POST' }),
  toggleSpam: (feedbackId, isSpam) =>
    request(`/admin/feedback/${encodeURIComponent(feedbackId)}/spam`, { method: 'PATCH', body: { isSpam } }),
  getAnalytics: (boardId) => request(`/admin/boards/${encodeURIComponent(boardId)}/analytics`),
  createAnnouncement: (payload) => request('/announcement', { method: 'POST', body: payload }),
  updateBoardSettings: (boardId, payload) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/settings`, { method: 'PATCH', body: payload }),
  seedBulk: (boardSlug) =>
    request(`/admin/seed-bulk?boardSlug=${encodeURIComponent(boardSlug)}`, { method: 'POST' }),

  // CSV export
  downloadCsv: async (boardId, boardSlug = 'board') => {
    const token = getStoredToken();
    const res = await fetch(`${API_BASE}/admin/boards/${encodeURIComponent(boardId)}/export.csv`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!res.ok) throw new Error(`Export failed (${res.status})`);
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${boardSlug}-feedback.csv`;
    a.click();
    URL.revokeObjectURL(url);
  },

  // Resolving Teams (Issue Resolution Broadcasts)
  listTeams: (boardId) => request(`/admin/boards/${encodeURIComponent(boardId)}/teams`),
  createTeam: (boardId, payload) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/teams`, { method: 'POST', body: payload }),
  updateTeam: (boardId, teamId, payload) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/teams/${encodeURIComponent(teamId)}`, {
      method: 'PATCH',
      body: payload,
    }),
  deleteTeam: (boardId, teamId) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/teams/${encodeURIComponent(teamId)}`, { method: 'DELETE' }),

  // Project Octocat Saved Views
  listProjectViews: (boardId) => request(`/admin/boards/${encodeURIComponent(boardId)}/project-views`),
  createProjectView: (boardId, payload) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/project-views`, { method: 'POST', body: payload }),
  updateProjectView: (boardId, viewId, payload) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/project-views/${encodeURIComponent(viewId)}`, {
      method: 'PATCH',
      body: payload,
    }),
  deleteProjectView: (boardId, viewId) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/project-views/${encodeURIComponent(viewId)}`, {
      method: 'DELETE',
    }),

  // Team Invites & Members
  inviteMember: (payload) => request('/team/invite', { method: 'POST', body: payload }),
  getInvite: (token) => request(`/team/invite/${encodeURIComponent(token)}`, { token: null }),
  acceptInvite: (payload) => request('/team/invite/accept', { method: 'POST', body: payload, token: null }),
  listMembers: (boardId) => request(`/team/members?boardId=${encodeURIComponent(boardId)}`),
  removeMember: (userId, boardId) =>
    request(
      `/team/member/${encodeURIComponent(userId)}${boardId ? `?boardId=${encodeURIComponent(boardId)}` : ''}`,
      { method: 'DELETE' }
    ),

  // API keys
  listApiKeys: (boardId) => request(`/admin/boards/${encodeURIComponent(boardId)}/api-keys`),
  createApiKey: (boardId, name) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/api-keys`, { method: 'POST', body: { name } }),
  revokeApiKey: (keyId) => request(`/admin/api-keys/${encodeURIComponent(keyId)}`, { method: 'DELETE' }),

  // Webhooks
  listWebhooks: (boardId) => request(`/admin/boards/${encodeURIComponent(boardId)}/webhooks`),
  createWebhook: (boardId, payload) =>
    request(`/admin/boards/${encodeURIComponent(boardId)}/webhooks`, { method: 'POST', body: payload }),
  toggleWebhook: (webhookId, active) =>
    request(`/admin/webhooks/${encodeURIComponent(webhookId)}`, { method: 'PATCH', body: { active } }),
  deleteWebhook: (webhookId) => request(`/admin/webhooks/${encodeURIComponent(webhookId)}`, { method: 'DELETE' }),
  testWebhook: (webhookId) => request(`/admin/webhooks/${encodeURIComponent(webhookId)}/test`, { method: 'POST' }),
};
