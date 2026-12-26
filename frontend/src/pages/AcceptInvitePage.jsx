import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { toast } from 'sonner';
import { CheckCircle2, MailCheck, XCircle } from 'lucide-react';
import { api } from '../api';
import { useTheme } from '../context/ThemeContext';

export default function AcceptInvitePage() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const navigate = useNavigate();
  const { setActiveSurface, setBrandAccent } = useTheme();

  const [invite, setInvite] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [name, setName] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    setActiveSurface('admin');
    setBrandAccent('#6E56CF');
  }, [setActiveSurface, setBrandAccent]);

  useEffect(() => {
    if (!token) {
      setError('Missing invitation token.');
      setLoading(false);
      return;
    }
    api
      .getInvite(token)
      .then((res) => setInvite(res))
      .catch((err) => setError(err.message || 'Invalid invitation token.'))
      .finally(() => setLoading(false));
  }, [token]);

  const handleAccept = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const auth = await api.acceptInvite({
        token,
        name: name || undefined,
        password: password || undefined,
      });
      localStorage.setItem('rr_token', auth.token);
      localStorage.setItem('rr_user', JSON.stringify(auth.user));
      toast.success(`Joined ${invite.boardName} as ${invite.role}!`);
      window.location.href = auth.user.role === 'ADMIN' ? '/admin/dashboard' : `/b/${invite.boardSlug}`;
    } catch (err) {
      toast.error(err.message || 'Could not accept invitation.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen noise-bg bg-white dark:bg-[#0B0C0E] flex items-center justify-center p-4">
      <div className="w-full max-w-md rr-surface p-7 shadow-xl animate-fade-in-up">
        <Link to="/" className="mb-6 flex items-center gap-2 font-display font-extrabold text-zinc-900 dark:text-white">
          <span className="inline-flex h-7 w-7 items-center justify-center rounded-lg bg-[#6E56CF] text-xs font-bold text-white">
            R
          </span>
          <span>RoundRobin</span>
        </Link>

        {loading && <p className="text-sm text-zinc-500">Verifying invitation...</p>}

        {!loading && (error || !invite?.valid) && (
          <div className="space-y-4">
            <div className="flex items-center gap-2 text-red-500">
              <XCircle className="h-5 w-5" />
              <h2 className="font-display text-lg font-bold">Invitation unavailable</h2>
            </div>
            <p className="text-sm text-zinc-500 dark:text-zinc-400">
              {error || `This invitation is ${invite?.status?.toLowerCase() || 'expired'}.`}
            </p>
            <Link to="/login" className="rr-btn-secondary w-full">
              Go to Sign in
            </Link>
          </div>
        )}

        {!loading && invite?.valid && (
          <form onSubmit={handleAccept} className="space-y-4">
            <div className="flex items-center gap-2 text-[#6E56CF] dark:text-[#A293F0]">
              <MailCheck className="h-5 w-5" />
              <span className="rr-micro text-current">Team Invitation</span>
            </div>
            <h1 className="font-display text-2xl font-bold text-zinc-900 dark:text-white">
              Join {invite.boardName}
            </h1>
            <p className="text-sm text-zinc-500 dark:text-zinc-400">
              Invited <span className="font-mono text-zinc-800 dark:text-zinc-200">{invite.email}</span> as{' '}
              <span className="rounded bg-[#6E56CF]/10 px-1.5 py-0.5 font-mono text-xs font-semibold text-[#6E56CF] dark:text-[#A293F0]">
                {invite.role}
              </span>
            </p>

            <div>
              <label className="mb-1.5 block text-xs font-medium text-zinc-700 dark:text-zinc-300" htmlFor="inv-name">
                Full Name (optional for existing accounts)
              </label>
              <input
                id="inv-name"
                type="text"
                className="rr-input"
                placeholder="Your name"
                value={name}
                onChange={(e) => setName(e.target.value)}
              />
            </div>

            <div>
              <label className="mb-1.5 block text-xs font-medium text-zinc-700 dark:text-zinc-300" htmlFor="inv-password">
                Password (required for new accounts)
              </label>
              <input
                id="inv-password"
                type="password"
                className="rr-input"
                minLength={8}
                placeholder="Min 8 characters"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>

            <button type="submit" className="rr-btn-primary w-full py-2.5" disabled={submitting}>
              <CheckCircle2 className="h-4 w-4" />
              {submitting ? 'Accepting...' : 'Accept & Join Board'}
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
