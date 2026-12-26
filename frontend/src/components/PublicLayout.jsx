import React from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { LogOut, LayoutDashboard, MessageSquare, Map, Sparkles } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import LanguageToggle from './LanguageToggle';

export default function PublicLayout({ board, children }) {
  const { t } = useTranslation();
  const location = useLocation();
  const navigate = useNavigate();
  const { isAuthenticated, isAdmin, logout } = useAuth();
  const slug = board?.slug || 'demo-app';
  const accent = board?.brandColor || '#00BFA6';

  const navLinks = [
    { to: `/b/${slug}`, label: t('nav.feedback'), icon: MessageSquare, active: location.pathname === `/b/${slug}` || location.pathname.includes('/item/') },
    { to: `/b/${slug}/roadmap`, label: t('nav.roadmap'), icon: Map, active: location.pathname.endsWith('/roadmap') },
    { to: `/b/${slug}/changelog`, label: t('nav.changelog'), icon: Sparkles, active: location.pathname.endsWith('/changelog') },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-[#F8FAFC] text-[#0F172A]">
      <header className="sticky top-0 z-40 border-b border-[#E2E8F0] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6">
          <div className="flex items-center gap-6 min-w-0">
            <Link to={`/b/${slug}`} className="flex items-center gap-2.5 shrink-0">
              {board?.logoUrl ? (
                <img src={board.logoUrl} alt={board.name} className="h-8 w-8 rounded-xl object-cover border border-[#E2E8F0]" />
              ) : (
                <span
                  className="inline-flex h-8 w-8 items-center justify-center rounded-xl text-xs font-extrabold text-white shadow-sm"
                  style={{ backgroundColor: accent }}
                >
                  {(board?.name || 'R').slice(0, 1).toUpperCase()}
                </span>
              )}
              <span className="font-display text-base font-bold tracking-tight text-[#0F172A] truncate">
                {board?.name || 'RoundRobin'}
              </span>
            </Link>

            <nav className="hidden md:flex items-center gap-1 rounded-xl bg-slate-100/80 p-1">
              {navLinks.map(({ to, label, icon: Icon, active }) => (
                <Link
                  key={to}
                  to={to}
                  className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                    active
                      ? 'bg-white text-[#0F172A] shadow-sm'
                      : 'text-[#64748B] hover:text-[#0F172A]'
                  }`}
                >
                  <Icon className="h-3.5 w-3.5" style={active ? { color: accent } : undefined} />
                  {label}
                </Link>
              ))}
            </nav>
          </div>

          <div className="flex items-center gap-2">
            <LanguageToggle />
            {isAdmin && (
              <Link
                to="/admin/projects"
                className="hidden sm:inline-flex items-center gap-1.5 rounded-xl border border-[#CBD5E1] bg-white hover:bg-slate-50 px-3 py-1.5 text-xs font-semibold text-[#0F172A] transition"
              >
                <LayoutDashboard className="h-3.5 w-3.5 text-[#14B8A6]" />
                {t('nav.admin')}
              </Link>
            )}
            {isAuthenticated ? (
              <button
                type="button"
                onClick={() => { logout(); navigate(`/b/${slug}`); }}
                className="inline-flex items-center gap-1.5 rounded-xl border border-[#E2E8F0] bg-white hover:bg-slate-50 px-3 py-1.5 text-xs font-semibold text-[#64748B] hover:text-[#0F172A] transition"
              >
                <LogOut className="h-3.5 w-3.5" />
                <span className="hidden sm:inline">{t('nav.logout')}</span>
              </button>
            ) : (
              <Link to="/login" className="rr-btn-primary !px-3.5 !py-1.5 !text-xs">
                {t('nav.login')}
              </Link>
            )}
          </div>
        </div>

        {/* Mobile sub-nav */}
        <div className="flex md:hidden items-center gap-1 border-t border-[#E2E8F0] px-4 py-2 overflow-x-auto bg-white">
          {navLinks.map(({ to, label, icon: Icon, active }) => (
            <Link
              key={to}
              to={to}
              className={`inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-semibold ${
                active ? 'bg-slate-100 text-[#0F172A]' : 'text-[#64748B]'
              }`}
            >
              <Icon className="h-3.5 w-3.5" />
              {label}
            </Link>
          ))}
        </div>
      </header>

      <main className="flex-1">{children}</main>

      {!board?.whiteLabelEnabled && (
        <footer className="border-t border-[#E2E8F0] bg-white py-6 text-center">
          <Link
            to="/"
            className="inline-flex items-center gap-2 rounded-full border border-[#E2E8F0] bg-[#F8FAFC] px-3.5 py-1.5 text-xs font-medium text-[#64748B] hover:text-[#0F172A] transition"
          >
            <span className="h-2 w-2 rounded-full bg-[#14B8A6]" />
            {t('footer.poweredBy')}
          </Link>
        </footer>
      )}
    </div>
  );
}
