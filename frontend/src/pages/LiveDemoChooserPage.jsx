import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, Globe, Layers, Lock, Sparkles } from 'lucide-react';
import MarketingNavbar from '../components/MarketingNavbar';

export default function LiveDemoChooserPage() {
  const navigate = useNavigate();
  const [siteName, setSiteName] = useState('');
  const [domainUrl, setDomainUrl] = useState('');

  function handleCustomSubmit(e) {
    e.preventDefault();
    if (!siteName.trim()) return;
    const qs = new URLSearchParams({
      mode: 'custom',
      site: siteName.trim(),
      domain: domainUrl.trim(),
    });
    navigate(`/register?${qs.toString()}`);
  }

  return (
    <div className="min-h-screen flex flex-col bg-gradient-to-b from-white via-[#F8FAFC] to-teal-50/40 text-[#0F172A]">
      <MarketingNavbar />

      <main className="flex-1 mx-auto w-full max-w-5xl px-4 py-14 sm:px-6">
        <div className="mx-auto max-w-2xl text-center mb-12">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-indigo-50 px-3.5 py-1 text-xs font-semibold text-indigo-600">
            <Sparkles className="h-3.5 w-3.5" /> Choose Your Live Demo Path
          </span>
          <h1 className="mt-4 font-display text-4xl sm:text-5xl font-extrabold tracking-[-0.03em] text-[#0F172A]">
            Explore RoundRobin your way
          </h1>
          <p className="mt-3 text-base text-slate-600">
            We never drop you blindly into someone else’s session. Sign in to explore the seeded demo workspace, or launch a board tailored to your own website.
          </p>
        </div>

        <div className="grid gap-6 md:grid-cols-2">
          {/* Option 1: Dummy Demo Workspace */}
          <section className="flex flex-col justify-between rounded-3xl liquid-glass p-8 hover:border-teal-300 transition">
            <div>
              <span className="inline-flex h-12 w-12 items-center justify-center rounded-2xl bg-[#E6FAF5] text-[#00BFA6]">
                <Layers className="h-6 w-6" />
              </span>
              <h2 className="mt-5 font-display text-2xl font-extrabold text-[#0F172A]">
                Try Dummy Demo Workspace
              </h2>
              <p className="mt-2 text-sm leading-relaxed text-slate-600">
                Sign in with the demo account to explore pre-seeded ideas, Project Octocat views, Recharts analytics, sub-issues, and team resolution broadcasts.
              </p>

              <div className="mt-5 rounded-2xl border border-teal-200 bg-[#F0FDFA] p-4 font-mono text-xs text-teal-900 space-y-1">
                <div className="flex items-center gap-1.5 font-semibold text-teal-800">
                  <Lock className="h-3.5 w-3.5" /> Demo Credentials (shown at login)
                </div>
                <div>Email: <span className="font-bold">admin@roundrobin.local</span></div>
                <div>Password: <span className="font-bold">Admin@123</span></div>
              </div>
            </div>

            <Link
              to="/login?next=/b/demo-app&mode=demo"
              className="mt-7 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#111827] hover:bg-slate-800 py-3 text-sm font-semibold text-white shadow-sm transition"
            >
              Sign in to Demo Workspace <ArrowRight className="h-4 w-4" />
            </Link>
          </section>

          {/* Option 2: Test with Your Own Website */}
          <section className="flex flex-col justify-between rounded-3xl border-2 border-[#00BFA6]/30 bg-white p-8 shadow-card">
            <div>
              <span className="inline-flex h-12 w-12 items-center justify-center rounded-2xl bg-[#EDF4FF] text-[#0EA5E9]">
                <Globe className="h-6 w-6" />
              </span>
              <h2 className="mt-5 font-display text-2xl font-extrabold text-[#0F172A]">
                Test with Your Own Website
              </h2>
              <p className="mt-2 text-sm leading-relaxed text-slate-600">
                Enter your product name and domain. After creating an account or signing in, RoundRobin automatically provisions your custom board and widget preview.
              </p>

              <form id="custom-demo-form" onSubmit={handleCustomSubmit} className="mt-5 space-y-3">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">Website / Product Name</label>
                  <input
                    type="text"
                    required
                    value={siteName}
                    onChange={(e) => setSiteName(e.target.value)}
                    placeholder="Acme SaaS"
                    className="rr-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">Domain URL (optional)</label>
                  <input
                    type="text"
                    value={domainUrl}
                    onChange={(e) => setDomainUrl(e.target.value)}
                    placeholder="https://acme.io"
                    className="rr-input font-mono"
                  />
                </div>
              </form>
            </div>

            <button
              type="submit"
              form="custom-demo-form"
              className="mt-7 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#00BFA6] hover:bg-[#0D9488] py-3 text-sm font-semibold text-white shadow-sm transition"
            >
              Continue to Create Board <ArrowRight className="h-4 w-4" />
            </button>
          </section>
        </div>
      </main>
    </div>
  );
}
