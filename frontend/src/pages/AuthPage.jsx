import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { toast } from 'sonner';
import { ArrowLeft, Loader2, Sparkles } from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';
import LanguageToggle from '../components/LanguageToggle';

export default function AuthPage({ defaultMode = 'login' }) {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { login, register } = useAuth();

  const nextPath = searchParams.get('next') || '';
  const queryMode = searchParams.get('mode') || '';
  const customSite = searchParams.get('site') || '';
  const customDomain = searchParams.get('domain') || '';

  const [mode, setMode] = useState(defaultMode);
  const [name, setName] = useState('');
  const [email, setEmail] = useState(queryMode === 'demo' ? 'admin@roundrobin.local' : '');
  const [password, setPassword] = useState(queryMode === 'demo' ? 'Admin@123' : '');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setSubmitting(true);
    try {
      const user = mode === 'login'
        ? await login(email, password)
        : await register(name, email, password);

      if (queryMode === 'custom' && customSite.trim()) {
        try {
          const cleanDomain = customDomain
            .trim()
            .replace(/^https?:\/\//i, '')
            .replace(/\/.*$/, '')
            .toLowerCase();
          const created = await api.createBoard({
            name: customSite.trim(),
            customDomain: cleanDomain || undefined,
            brandColor: '#00BFA6',
            allowAnonymous: true,
          });
          toast.success(`Board "${created.name}" created!`);
          navigate(`/b/${created.slug}`);
          return;
        } catch (boardErr) {
          toast.warning(`Signed in, but could not auto-create board: ${boardErr.message}`);
        }
      }

      toast.success(mode === 'login' ? `Welcome back, ${user.name}!` : 'Account created!');
      if (nextPath && nextPath.startsWith('/')) {
        navigate(nextPath);
      } else {
        navigate(user.role === 'ADMIN' ? '/admin/dashboard' : '/b/demo-app');
      }
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="min-h-screen bg-[#F8FAFC] flex flex-col">
      <header className="flex items-center justify-between px-6 py-4 bg-white border-b border-slate-100">
        <Link to="/" className="inline-flex items-center gap-3">
          <ArrowLeft className="h-4 w-4 text-slate-400" />
          <img src="/brand/logo-light.png" alt="RoundRobin" className="h-7 w-auto object-contain" />
        </Link>
        <LanguageToggle />
      </header>

      <div className="flex-1 flex items-center justify-center px-4 py-10">
        <div className="w-full max-w-md rounded-3xl border border-[#E2E8F0] bg-white p-8 shadow-card">
          <div className="mb-6">
            {queryMode === 'custom' && customSite && (
              <div className="mb-3 inline-flex items-center gap-1.5 rounded-full bg-[#E6FAF5] border border-teal-200 px-3 py-1 text-xs font-semibold text-teal-800">
                <Sparkles className="h-3.5 w-3.5 text-[#00BFA6]" /> Creating board: {customSite}
              </div>
            )}
            {queryMode === 'demo' && (
              <div className="mb-3 inline-flex items-center gap-1.5 rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">
                ✦ Dummy Demo Workspace Sign-In
              </div>
            )}
            <h1 className="font-display text-2xl font-extrabold text-[#0F172A]">
              {mode === 'login' ? t('auth.loginTitle') : t('auth.registerTitle')}
            </h1>
          </div>

          <form onSubmit={handleSubmit} className="space-y-4">
            {mode === 'register' && (
              <div>
                <label className="mb-1 block text-xs font-semibold text-[#334155]">{t('auth.name')}</label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  className="rr-input"
                  placeholder="Alex Rivera"
                />
              </div>
            )}
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#334155]">{t('auth.email')}</label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="rr-input"
                placeholder="you@company.com"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#334155]">{t('auth.password')}</label>
              <input
                type="password"
                required
                minLength={6}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="rr-input"
                placeholder="••••••••"
              />
            </div>

            <button type="submit" disabled={submitting} className="rr-btn-primary w-full !py-2.5">
              {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
              {mode === 'login' ? t('auth.signIn') : t('auth.createAccount')}
            </button>
          </form>

          <div className="mt-5 rounded-xl border border-teal-100 bg-[#F0FDFA] px-3.5 py-2.5 font-mono text-[11px] text-teal-800">
            {t('auth.demoHint')}
          </div>

          <div className="mt-5 text-center text-sm text-[#64748B]">
            <button
              type="button"
              onClick={() => setMode(mode === 'login' ? 'register' : 'login')}
              className="font-semibold text-[#0F172A] hover:text-[#0D9488] transition"
            >
              {mode === 'login' ? t('auth.switchToRegister') : t('auth.switchToLogin')}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
