import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import LanguageToggle from './LanguageToggle';

export default function MarketingNavbar() {
  const { pathname } = useLocation();
  const links = [
    { to: '/#features', label: 'Features', isHash: true },
    { to: '/live-demo', label: 'Live Demo', active: pathname === '/live-demo' },
    { to: '/roadmap', label: 'Roadmap', active: pathname === '/roadmap' },
    { to: '/changelog', label: 'Changelog', active: pathname === '/changelog' },
  ];

  const handleFeaturesClick = (e) => {
    if (pathname === '/') {
      e.preventDefault();
      document.getElementById('features')?.scrollIntoView({ behavior: 'smooth' });
    }
  };

  return (
    <header className="sticky top-0 z-50 h-[72px] liquid-glass !rounded-none !border-x-0 !border-t-0">
      <div className="mx-auto flex h-full max-w-6xl items-center justify-between gap-4 px-4 sm:px-6">
        <Link to="/" className="flex items-center shrink-0">
          <img
            src="/brand/logo-light.png"
            alt="RoundRobin"
            className="h-8 w-auto object-contain"
          />
        </Link>

        <nav className="hidden md:flex items-center gap-8 text-sm font-medium text-slate-600">
          {links.map((item) =>
            item.isHash ? (
              <Link
                key={item.to}
                to={item.to}
                onClick={handleFeaturesClick}
                className="hover:text-[#0F172A] transition"
              >
                {item.label}
              </Link>
            ) : (
              <Link
                key={item.to}
                to={item.to}
                className={`transition ${
                  item.active ? 'text-[#0F172A] font-semibold' : 'hover:text-[#0F172A]'
                }`}
              >
                {item.label}
              </Link>
            )
          )}
        </nav>

        <div className="flex items-center gap-2.5">
          <LanguageToggle />
          <Link
            to="/login"
            className="hidden sm:inline-flex items-center px-3 py-2 text-sm font-semibold text-[#0F172A] hover:text-[#00BFA6] transition"
          >
            Sign in
          </Link>
          <Link
            to="/register"
            className="inline-flex items-center justify-center rounded-xl bg-[#111827] hover:bg-slate-800 px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition active:scale-[0.98]"
          >
            Start free
          </Link>
        </div>
      </div>
    </header>
  );
}
