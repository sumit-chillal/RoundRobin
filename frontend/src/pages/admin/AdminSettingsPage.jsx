import React, { useEffect, useState } from 'react';
import { toast } from 'sonner';
import { Globe, Loader2, Save, ShieldCheck } from 'lucide-react';
import { api } from '../../api';
import { useAdminWorkspace } from '../../context/AdminWorkspaceContext';

export default function AdminSettingsPage() {
  const { selectedBoard, loadBoards } = useAdminWorkspace();
  const [form, setForm] = useState({
    allowAnonymous: true,
    whiteLabelEnabled: false,
    requireApproval: false,
    brandColor: '#00BFA6',
    logoUrl: '',
    customDomain: '',
    defaultLanguage: 'en',
  });
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!selectedBoard) return;
    setForm({
      allowAnonymous: selectedBoard.allowAnonymous,
      whiteLabelEnabled: selectedBoard.whiteLabelEnabled,
      requireApproval: Boolean(selectedBoard.requireApproval),
      brandColor: selectedBoard.brandColor || '#00BFA6',
      logoUrl: selectedBoard.logoUrl || '',
      customDomain: selectedBoard.customDomain || '',
      defaultLanguage: selectedBoard.defaultLanguage || 'en',
    });
  }, [selectedBoard]);

  async function handleSave(e) {
    e.preventDefault();
    if (!selectedBoard) return;
    setSaving(true);
    try {
      await api.updateBoardSettings(selectedBoard.id, form);
      await loadBoards();
      toast.success('Board settings saved!');
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="space-y-6 max-w-3xl">
      <div>
        <span className="rr-micro text-[#0D9488]">Configuration & White-Label</span>
        <h1 className="mt-1 font-display text-2xl sm:text-3xl font-extrabold text-[#0F172A]">Settings</h1>
      </div>

      <form onSubmit={handleSave} className="rounded-3xl border border-[#E2E8F0] bg-white p-6 shadow-soft space-y-5">
        <div className="space-y-3">
          {[
            { key: 'allowAnonymous', label: 'Allow anonymous submissions', desc: 'Visitors can post feedback and vote without logging in.' },
            { key: 'requireApproval', label: 'Require moderation approval', desc: 'New public submissions wait in the Moderation Queue before appearing live.' },
            { key: 'whiteLabelEnabled', label: 'White-label mode', desc: 'Hide the "Powered by RoundRobin" badge on the public portal.' },
          ].map((opt) => (
            <label key={opt.key} className="flex items-start justify-between gap-4 rounded-xl border border-[#E2E8F0] bg-[#F8FAFC] p-4 cursor-pointer">
              <div>
                <div className="text-sm font-semibold text-[#0F172A]">{opt.label}</div>
                <div className="text-xs text-[#64748B]">{opt.desc}</div>
              </div>
              <input
                type="checkbox"
                checked={form[opt.key]}
                onChange={(e) => setForm((f) => ({ ...f, [opt.key]: e.target.checked }))}
                className="mt-1 h-4 w-4 accent-[#00BFA6]"
              />
            </label>
          ))}
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">Brand Color</label>
            <div className="flex items-center gap-2">
              <input
                type="color"
                value={form.brandColor}
                onChange={(e) => setForm((f) => ({ ...f, brandColor: e.target.value }))}
                className="h-10 w-14 rounded-lg border border-[#E2E8F0] cursor-pointer"
              />
              <input
                type="text"
                value={form.brandColor}
                onChange={(e) => setForm((f) => ({ ...f, brandColor: e.target.value }))}
                className="rr-input font-mono"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">Default Language</label>
            <select
              value={form.defaultLanguage}
              onChange={(e) => setForm((f) => ({ ...f, defaultLanguage: e.target.value }))}
              className="rr-input"
            >
              <option value="en">English (en)</option>
              <option value="hi">हिन्दी (hi)</option>
            </select>
          </div>
        </div>

        <div>
          <label className="mb-1 block text-xs font-semibold text-[#334155]">Logo URL</label>
          <input
            type="url"
            value={form.logoUrl}
            onChange={(e) => setForm((f) => ({ ...f, logoUrl: e.target.value }))}
            placeholder="https://cdn.example.com/logo.png"
            className="rr-input"
          />
        </div>

        <div>
          <label className="mb-1 block text-xs font-semibold text-[#334155]">Custom Domain (CNAME)</label>
          <input
            type="text"
            value={form.customDomain}
            onChange={(e) => setForm((f) => ({ ...f, customDomain: e.target.value }))}
            placeholder="feedback.yourcompany.com"
            className="rr-input font-mono"
          />
          <div className="mt-2 rounded-xl border border-sky-200 bg-[#EFF6FF] p-3 text-xs text-sky-900 flex items-start gap-2">
            <Globe className="h-4 w-4 shrink-0 mt-0.5 text-sky-600" />
            <div>
              Point a CNAME record from <code className="font-mono font-bold">{form.customDomain || 'feedback.yourcompany.com'}</code> to your RoundRobin host. Caddy automatically issues TLS via <code className="font-mono">/api/v1/internal/verify-domain</code>.
            </div>
          </div>
        </div>

        <div className="flex justify-end pt-2">
          <button type="submit" disabled={saving} className="rr-btn-primary">
            {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            Save Settings
          </button>
        </div>
      </form>
    </div>
  );
}
