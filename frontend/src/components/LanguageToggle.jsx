import React, { useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Check, ChevronDown, Globe } from 'lucide-react';

const LANGUAGES = [
  { code: 'en', short: 'ENG', native: 'English', region: 'Global • Default' },
  { code: 'hi', short: 'HIN', native: 'हिन्दी', region: 'India • Devanagari' },
];

export default function LanguageToggle() {
  const { i18n } = useTranslation();
  const [open, setOpen] = useState(false);
  const ref = useRef(null);
  const current = i18n.language?.startsWith('hi') ? 'hi' : 'en';
  const activeMeta = LANGUAGES.find((l) => l.code === current) || LANGUAGES[0];

  useEffect(() => {
    function handleOutside(e) {
      if (ref.current && !ref.current.contains(e.target)) {
        setOpen(false);
      }
    }
    function handleEsc(e) {
      if (e.key === 'Escape') setOpen(false);
    }
    document.addEventListener('mousedown', handleOutside);
    document.addEventListener('keydown', handleEsc);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      document.removeEventListener('keydown', handleEsc);
    };
  }, []);

  function selectLang(code) {
    i18n.changeLanguage(code);
    localStorage.setItem('rr_lang', code);
    setOpen(false);
  }

  return (
    <div ref={ref} className="relative inline-block text-left">
      <button
        type="button"
        onClick={() => setOpen((o) => !o)}
        className="inline-flex items-center gap-1.5 rounded-xl border border-[#E2E8F0] bg-white hover:bg-slate-50 px-2.5 py-1.5 font-mono text-[11px] font-semibold text-[#0F172A] transition"
        aria-haspopup="menu"
        aria-expanded={open}
      >
        <Globe className="h-3.5 w-3.5 text-[#14B8A6]" />
        <span>{activeMeta.short}</span>
        <ChevronDown className={`h-3 w-3 text-[#64748B] transition-transform ${open ? 'rotate-180' : ''}`} />
      </button>

      {open && (
        <div
          role="menu"
          className="absolute right-0 z-50 mt-2 w-80 rounded-2xl bg-[#111827] border border-white/10 p-2.5 shadow-float text-white animate-fade-in-up"
        >
          <div className="px-2.5 pb-2 pt-1 font-mono text-[10px] uppercase tracking-wider text-slate-400">
            Select language
          </div>
          <div className="grid grid-cols-2 gap-1.5">
            {LANGUAGES.map((lang) => {
              const active = lang.code === current;
              return (
                <button
                  key={lang.code}
                  type="button"
                  onClick={() => selectLang(lang.code)}
                  className={`flex flex-col items-start gap-0.5 rounded-xl px-3 py-2.5 text-left transition ${
                    active
                      ? 'bg-[#14B8A6]/15 border border-[#14B8A6]/40 text-white'
                      : 'border border-transparent hover:bg-white/5 text-slate-300'
                  }`}
                >
                  <span className="flex w-full items-center justify-between text-xs font-semibold">
                    {lang.native}
                    {active && <Check className="h-3.5 w-3.5 text-[#14B8A6]" />}
                  </span>
                  <span className="font-mono text-[10px] text-slate-400">{lang.region}</span>
                </button>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
