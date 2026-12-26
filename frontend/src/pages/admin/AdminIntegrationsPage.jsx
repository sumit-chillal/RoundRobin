import React, { useState } from 'react';
import { toast } from 'sonner';
import { Code2, Copy, KeyRound, Send, Trash2, Webhook } from 'lucide-react';
import { api } from '../../api';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';
import Modal from '../../components/Modal';
import { WEBHOOK_EVENTS, formatDate } from '../../utils/badges';

export default function AdminIntegrationsPage() {
  const { selectedBoard, apiKeys, webhooks, loadBoardData } = useAdminWorkspace();

  const [newKeyName, setNewKeyName] = useState('');
  const [createdKey, setCreatedKey] = useState(null);

  const [whName, setWhName] = useState('');
  const [whUrl, setWhUrl] = useState('');
  const [whChannel, setWhChannel] = useState('DISCORD');
  const [whSecret, setWhSecret] = useState('');
  const [whEvents, setWhEvents] = useState(['FEEDBACK_CREATED', 'STATUS_CHANGED']);

  if (!selectedBoard) return null;

  const copy = async (text, label = 'Copied to clipboard!') => {
    try {
      await navigator.clipboard.writeText(text);
      toast.success(label);
    } catch {
      toast.error('Copy failed — please copy manually.');
    }
  };

  const handleCreateKey = async (e) => {
    e.preventDefault();
    try {
      const res = await api.createApiKey(selectedBoard.id, newKeyName.trim());
      setCreatedKey(res);
      setNewKeyName('');
      toast.success('API key generated!');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const handleRevokeKey = async (id) => {
    try {
      await api.revokeApiKey(id);
      toast.success('API key revoked');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const toggleEvent = (ev) => {
    setWhEvents((prev) => (prev.includes(ev) ? prev.filter((x) => x !== ev) : [...prev, ev]));
  };

  const handleAddWebhook = async (e) => {
    e.preventDefault();
    if (whEvents.length === 0) {
      toast.warning('Select at least one webhook event.');
      return;
    }
    try {
      await api.createWebhook(selectedBoard.id, {
        name: whName,
        targetUrl: whUrl,
        channelType: whChannel,
        events: whEvents.join(','),
        secret: whSecret || undefined,
      });
      setWhName('');
      setWhUrl('');
      setWhSecret('');
      toast.success('Webhook created!');
      await loadBoardData();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const handleTestWebhook = async (id) => {
    try {
      const res = await api.testWebhook(id);
      if (res.delivered) toast.success(res.message);
      else toast.warning(res.message);
    } catch (err) {
      toast.error(err.message);
    }
  };

  const origin = window.location.origin;
  const brandColor = selectedBoard.brandColor || '#6E56CF';
  const scriptSnippet = `<script src="http://localhost:5174/widget.js" data-board="${selectedBoard.slug}" data-color="${brandColor}" data-embed-base="${origin}"></script>`;
  const iframeSnippet = `<iframe src="${origin}/embed/${selectedBoard.slug}" title="${selectedBoard.name} Feedback" width="420" height="600" style="border:1px solid #e2e8f0;border-radius:16px;"></iframe>`;

  return (
    <div className="space-y-6 animate-fade-in-up">
      <div>
        <span className="rr-micro">Developer & Automation</span>
        <h1 className="mt-1 font-display text-2xl font-bold text-zinc-900 dark:text-white">
          Integrations & API Keys
        </h1>
      </div>

      {/* API Keys */}
      <div className="rr-surface p-5 space-y-4">
        <div className="flex items-center gap-2">
          <KeyRound className="h-4 w-4 text-[#6E56CF]" />
          <h2 className="font-display text-sm font-bold">Public API Keys (X-API-Key)</h2>
        </div>
        <form onSubmit={handleCreateKey} className="flex flex-col sm:flex-row gap-2">
          <input
            type="text"
            className="rr-input flex-1"
            required
            placeholder="Key label (e.g. Production Widget)"
            value={newKeyName}
            onChange={(e) => setNewKeyName(e.target.value)}
          />
          <button type="submit" className="rr-btn-primary whitespace-nowrap">
            Generate Key
          </button>
        </form>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-zinc-200/80 dark:border-white/[0.06]">
              <tr>
                <th className="py-2 rr-micro">Name</th>
                <th className="py-2 rr-micro">Prefix</th>
                <th className="py-2 rr-micro">Last Used</th>
                <th className="py-2 rr-micro">Status</th>
                <th className="py-2 rr-micro text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-200/60 dark:divide-white/[0.05]">
              {apiKeys.map((k) => (
                <tr key={k.id}>
                  <td className="py-2.5 font-medium">{k.name}</td>
                  <td className="py-2.5 font-mono text-xs text-zinc-500">{k.keyPrefix}…</td>
                  <td className="py-2.5 text-xs text-zinc-500">{k.lastUsedAt ? formatDate(k.lastUsedAt) : 'Never'}</td>
                  <td className="py-2.5">
                    <span
                      className={`rounded-full px-2 py-0.5 font-mono text-[10px] font-semibold ${
                        k.active ? 'bg-emerald-500/10 text-emerald-500' : 'bg-zinc-500/10 text-zinc-500'
                      }`}
                    >
                      {k.active ? 'ACTIVE' : 'REVOKED'}
                    </span>
                  </td>
                  <td className="py-2.5 text-right">
                    {k.active && (
                      <button type="button" className="rr-btn-danger py-1 px-2.5 text-xs" onClick={() => handleRevokeKey(k.id)}>
                        Revoke
                      </button>
                    )}
                  </td>
                </tr>
              ))}
              {apiKeys.length === 0 && (
                <tr>
                  <td colSpan={5} className="py-6 text-center text-xs text-zinc-500">
                    No API keys generated yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Webhooks */}
      <div className="rr-surface p-5 space-y-4">
        <div className="flex items-center gap-2">
          <Webhook className="h-4 w-4 text-[#6E56CF]" />
          <h2 className="font-display text-sm font-bold">Discord & Generic Webhooks</h2>
        </div>
        <form onSubmit={handleAddWebhook} className="space-y-3">
          <div className="grid gap-2 sm:grid-cols-12">
            <input
              type="text"
              className="rr-input sm:col-span-3"
              required
              placeholder="Webhook name"
              value={whName}
              onChange={(e) => setWhName(e.target.value)}
            />
            <input
              type="url"
              className="rr-input sm:col-span-4"
              required
              placeholder="https://discord.com/api/webhooks/..."
              value={whUrl}
              onChange={(e) => setWhUrl(e.target.value)}
            />
            <select className="rr-input sm:col-span-2" value={whChannel} onChange={(e) => setWhChannel(e.target.value)}>
              <option value="DISCORD">DISCORD</option>
              <option value="GENERIC">GENERIC</option>
            </select>
            <input
              type="text"
              className="rr-input sm:col-span-3 font-mono"
              placeholder="HMAC secret (optional)"
              value={whSecret}
              onChange={(e) => setWhSecret(e.target.value)}
            />
          </div>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap gap-3">
              {WEBHOOK_EVENTS.map((ev) => (
                <label key={ev} className="flex items-center gap-1.5 font-mono text-[11px] text-zinc-600 dark:text-zinc-300 cursor-pointer">
                  <input
                    type="checkbox"
                    className="h-3.5 w-3.5 rounded accent-[#6E56CF]"
                    checked={whEvents.includes(ev)}
                    onChange={() => toggleEvent(ev)}
                  />
                  {ev}
                </label>
              ))}
            </div>
            <button type="submit" className="rr-btn-primary text-xs">
              Add Webhook
            </button>
          </div>
        </form>

        <div className="divide-y divide-zinc-200/60 dark:divide-white/[0.05]">
          {webhooks.map((wh) => (
            <div key={wh.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <span className="font-medium text-sm">{wh.name}</span>
                  <span className="rounded bg-[#6E56CF]/12 px-1.5 py-0.5 font-mono text-[10px] font-semibold text-[#6E56CF] dark:text-[#C5B9FF]">
                    {wh.channelType}
                  </span>
                </div>
                <p className="truncate max-w-md font-mono text-[11px] text-zinc-500">{wh.targetUrl}</p>
              </div>
              <div className="flex items-center gap-2">
                <button type="button" className="rr-btn-secondary py-1 px-2.5 text-xs" onClick={() => handleTestWebhook(wh.id)}>
                  <Send className="h-3.5 w-3.5" />
                  Send Test Message
                </button>
                <button
                  type="button"
                  onClick={async () => {
                    await api.deleteWebhook(wh.id);
                    toast.success('Webhook deleted');
                    await loadBoardData();
                  }}
                  className="rounded-md p-1.5 text-zinc-400 hover:bg-red-500/15 hover:text-red-500"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
          {webhooks.length === 0 && (
            <p className="py-4 text-center text-xs text-zinc-500">No webhooks configured yet.</p>
          )}
        </div>
      </div>

      {/* Embed Widget Snippets */}
      <div className="rr-surface p-5 space-y-4">
        <div className="flex items-center gap-2">
          <Code2 className="h-4 w-4 text-[#6E56CF]" />
          <h2 className="font-display text-sm font-bold">Embed Widget Snippets</h2>
        </div>

        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <span className="rr-micro">Floating Script Loader</span>
            <button type="button" className="rr-btn-secondary py-1 px-2 text-xs" onClick={() => copy(scriptSnippet)}>
              <Copy className="h-3 w-3" /> Copy
            </button>
          </div>
          <pre className="rounded-lg bg-[#0B0C0E] border border-white/[0.08] p-3 font-mono text-xs text-zinc-200 overflow-x-auto whitespace-pre-wrap break-all">
            {scriptSnippet}
          </pre>
        </div>

        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <span className="rr-micro">Inline iframe Embed (420×600)</span>
            <button type="button" className="rr-btn-secondary py-1 px-2 text-xs" onClick={() => copy(iframeSnippet)}>
              <Copy className="h-3 w-3" /> Copy
            </button>
          </div>
          <pre className="rounded-lg bg-[#0B0C0E] border border-white/[0.08] p-3 font-mono text-xs text-zinc-200 overflow-x-auto whitespace-pre-wrap break-all">
            {iframeSnippet}
          </pre>
        </div>
      </div>

      {createdKey && (
        <Modal
          title="Copy Your New API Key"
          onClose={() => setCreatedKey(null)}
          footer={
            <button type="button" className="rr-btn-primary" onClick={() => setCreatedKey(null)}>
              Done
            </button>
          }
        >
          <div className="mb-3 rounded-lg border border-amber-500/30 bg-amber-500/10 p-3 text-xs text-amber-700 dark:text-amber-300">
            This raw API key is displayed only once. Store it securely in your environment variables.
          </div>
          <pre className="mb-3 rounded-lg bg-[#0B0C0E] p-3 font-mono text-xs text-emerald-300 break-all whitespace-pre-wrap">
            {createdKey.rawKey}
          </pre>
          <button type="button" className="rr-btn-secondary" onClick={() => copy(createdKey.rawKey, 'Raw API key copied!')}>
            <Copy className="h-4 w-4" />
            Copy Raw Key
          </button>
        </Modal>
      )}
    </div>
  );
}
