import React, { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import {
  BarChart3,
  ExternalLink,
  LogOut,
  Moon,
  Plus,
  Search,
  Settings,
  ShieldCheck,
  Sparkles,
  Sun,
  Table2,
  Users,
  Webhook,
} from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { AdminWorkspaceProvider, useAdminWorkspace } from '../context/AdminWorkspaceContext';
import LanguageToggle from './LanguageToggle';
import Modal from './Modal';

function AdminShell() {
  const navigate = useNavigate();
  const { theme, toggleTheme } = useTheme();
  const isDark = theme === 'dark';
  const { user, logout, isAuthenticated, isAdmin } = useAuth();
  const {
    boards,
    selectedBoardId,
    setSelectedBoardId,
    selectedBoard,
    moderationQueue,
    loadBoards,
  } = useAdminWorkspace();

  const [newBoardOpen, setNewBoardOpen] = useState(false);
  const [boardName, setBoardName] = useState('');
  const [boardColor, setBoardColor] = useState('#00BFA6');
  const [creating, setCreating] = useState(false);

  if (!isAuthenticated || !isAdmin) {
    return (
      <div className="min-h-screen flex items-center justify-center admin-mesh-canvas p-6">
        <div className="max-w-md w-full rounded-3xl liquid-glass p-8 text-center">
          <img src="/brand/icon-teal.png" alt="RoundRobin" className="mx-auto mb-4 h-12 w-12 object-contain" />
          <h1 className="font-display text-2xl font-extrabold text-[#0F172A]">Admin access required</h1>
          <p className="mt-2 text-sm text-slate-600">Sign in with your administrator account to access Project Octocat, analytics, and moderation tools.</p>
          <div className="mt-6 flex justify-center gap-3">
            <Link to="/login?next=/admin/dashboard&mode=demo" className="rr-btn-primary">Sign in</Link>
            <Link to="/live-demo" className="rr-btn-secondary">Live Demo</Link>
          </div>
        </div>
      </div>
    );
  }

  async function handleCreateBoard(e) {
    e.preventDefault();
    if (!boardName.trim()) return;
    setCreating(true);
    try {
      const created = await api.createBoard({
        name: boardName.trim(),
        brandColor: boardColor,
        allowAnonymous: true,
        requireApproval: false,
      });
      await loadBoards();
      setSelectedBoardId(created.id);
      setBoardName('');
      setNewBoardOpen(false);
      toast.success(`Board "${created.name}" created!`);
    } catch (err) {
      toast.error(err.message);
    } finally {
      setCreating(false);
    }
  }

  const navGroups = [
    {
      label: 'Workspace',
      items: [
        { to: '/admin/dashboard', label: 'Analytics', icon: BarChart3 },
        { to: '/admin/projects', label: 'Project Octocat', icon: Table2 },
      ],
    },
    {
      label: 'Engagement',
      items: [
        { to: '/admin/moderation', label: 'Moderation', icon: ShieldCheck, badge: moderationQueue.length },
        { to: '/admin/changelog', label: 'Changelog', icon: Sparkles },
        { to: '/admin/teams', label: 'Teams', icon: Users },
      ],
    },
    {
      label: 'Configuration',
      items: [
        { to: '/admin/integrations', label: 'Integrations', icon: Webhook },
        { to: '/admin/settings', label: 'Settings', icon: Settings },
      ],
    },
  ];

  const allFlatItems = navGroups.flatMap((g) => g.items);
  const glassSidebar = isDark ? 'liquid-glass-dark' : 'liquid-glass';
  const glassTop = isDark ? 'liquid-glass-dark' : 'liquid-glass';

  return (
    <div className={`min-h-screen flex ${isDark ? 'dark admin-mesh-canvas-dark text-slate-100' : 'admin-mesh-canvas text-[#0F172A]'} transition-colors duration-200`}>
      {/* Liquid Glass 240px Sidebar */}
      <aside className={`hidden md:flex md:w-[240px] md:flex-col sticky top-3 h-[calc(100vh-24px)] ml-3 my-3 rounded-3xl ${glassSidebar} shrink-0 overflow-hidden`}>
        <div className={`flex h-16 items-center px-5 border-b ${isDark ? 'border-white/10' : 'border-white/60'}`}>
          <Link to="/" className="flex items-center">
            <img
              src={isDark ? '/brand/logo-dark.png' : '/brand/logo-light.png'}
              alt="RoundRobin"
              className="h-7 w-auto object-contain"
            />
          </Link>
        </div>

        {/* Grouped Navigation */}
        <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4">
          {navGroups.map((group) => (
            <div key={group.label}>
              <div className={`px-3 pb-1.5 font-mono text-[10px] font-semibold uppercase tracking-wider ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
                {group.label}
              </div>
              <div className="space-y-1">
                {group.items.map(({ to, label, icon: Icon, badge }) => (
                  <NavLink
                    key={to}
                    to={to}
                    className={({ isActive }) =>
                      `flex items-center justify-between rounded-2xl px-3 py-2 text-sm transition ${
                        isActive
                          ? 'bg-[#00BFA6] text-white font-semibold shadow-[0_4px_16px_rgba(0,191,166,0.35)]'
                          : isDark
                            ? 'text-slate-300 hover:bg-white/10 hover:text-white'
                            : 'text-slate-600 hover:bg-white/70 hover:text-[#0F172A]'
                      }`
                    }
                  >
                    <span className="inline-flex items-center gap-2.5">
                      <Icon className="h-4 w-4" />
                      {label}
                    </span>
                    {badge > 0 && (
                      <span className="rounded-full bg-[#111827] px-2 py-0.5 font-mono text-[10px] font-bold text-teal-300">
                        {badge}
                      </span>
                    )}
                  </NavLink>
                ))}
              </div>
            </div>
          ))}
        </nav>

        {/* Bottom User Profile */}
        <div className={`border-t p-4 space-y-2.5 ${isDark ? 'border-white/10' : 'border-white/60'}`}>
          <div className="flex items-center justify-between gap-2">
            <div className="min-w-0">
              <div className={`truncate text-xs font-semibold ${isDark ? 'text-white' : 'text-[#0F172A]'}`}>{user?.name}</div>
              <div className="truncate font-mono text-[10px] text-slate-400">{user?.email}</div>
            </div>
            <button
              type="button"
              onClick={() => { logout(); navigate('/login'); }}
              title="Sign out"
              className={`inline-flex h-8 w-8 items-center justify-center rounded-xl transition ${
                isDark ? 'text-slate-400 hover:bg-white/10 hover:text-white' : 'text-slate-500 hover:bg-white/80 hover:text-[#0F172A]'
              }`}
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </div>
      </aside>

      {/* Main Column */}
      <div className="flex-1 flex flex-col min-w-0 px-3 sm:px-5 py-3">
        {/* Liquid Glass Top Command Bar */}
        <header className={`sticky top-3 z-30 flex h-14 items-center justify-between gap-3 rounded-2xl px-4 ${glassTop}`}>
          <div className="flex items-center gap-2.5 min-w-0">
            <Link to="/" className="md:hidden shrink-0">
              <img src="/brand/icon-teal.png" alt="RoundRobin" className="h-7 w-7 object-contain" />
            </Link>
            <select
              aria-label="Select workspace board"
              value={selectedBoardId}
              onChange={(e) => setSelectedBoardId(e.target.value)}
              className={`rounded-xl border px-3 py-1.5 text-xs font-semibold focus:border-[#00BFA6] focus:outline-none ${
                isDark
                  ? 'border-white/15 bg-[#0B1120]/80 text-white'
                  : 'border-white/80 bg-white/80 text-[#0F172A] shadow-sm'
              }`}
            >
              {boards.map((b) => (
                <option key={b.id} value={b.id}>{b.name}</option>
              ))}
            </select>
            <button
              type="button"
              onClick={() => setNewBoardOpen(true)}
              className={`hidden sm:inline-flex items-center gap-1 rounded-xl border px-2.5 py-1.5 text-xs font-semibold transition ${
                isDark ? 'border-white/15 bg-white/5 text-white hover:bg-white/10' : 'border-white/80 bg-white/75 text-[#0F172A] hover:bg-white'
              }`}
            >
              <Plus className="h-3.5 w-3.5 text-[#00BFA6]" /> New
            </button>
            <button
              type="button"
              onClick={() => navigate('/admin/projects')}
              className={`hidden lg:inline-flex items-center gap-2 rounded-xl border px-3 py-1.5 text-xs transition ${
                isDark ? 'border-white/10 bg-white/5 text-slate-400 hover:text-white' : 'border-white/70 bg-white/60 text-slate-500 hover:bg-white'
              }`}
            >
              <Search className="h-3.5 w-3.5" /> Jump to Project Octocat...
              <kbd className="rounded bg-black/5 px-1.5 py-0.5 font-mono text-[9px]">Ctrl+Space</kbd>
            </button>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            {selectedBoard && (
              <Link
                to={`/b/${selectedBoard.slug}`}
                target="_blank"
                className={`hidden sm:inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-semibold transition ${
                  isDark ? 'border-white/15 bg-white/5 text-teal-300 hover:bg-white/10' : 'border-white/80 bg-white/80 text-[#0F172A] hover:bg-white'
                }`}
              >
                View Public Board <ExternalLink className="h-3 w-3" />
              </Link>
            )}
            <button
              type="button"
              onClick={toggleTheme}
              aria-label="Toggle admin theme"
              title={isDark ? 'Switch to light mode' : 'Switch to dark mode'}
              className={`inline-flex h-8 w-8 items-center justify-center rounded-xl border transition ${
                isDark
                  ? 'border-white/15 bg-white/5 text-amber-300 hover:bg-white/10'
                  : 'border-white/80 bg-white/80 text-slate-600 hover:bg-white'
              }`}
            >
              {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </button>
            <LanguageToggle />
          </div>
        </header>

        {/* Mobile Nav Strip */}
        <div className={`mt-2 flex md:hidden items-center gap-1 overflow-x-auto rounded-xl px-2 py-1.5 ${glassTop}`}>
          {allFlatItems.map(({ to, label }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                `whitespace-nowrap rounded-lg px-2.5 py-1 text-xs font-semibold ${
                  isActive ? 'bg-[#00BFA6] text-white' : isDark ? 'text-slate-300' : 'text-slate-600'
                }`
              }
            >
              {label}
            </NavLink>
          ))}
        </div>

        <main className="flex-1 py-6 px-1 sm:px-2 min-w-0">
          <Outlet />
        </main>
      </div>

      <Modal open={newBoardOpen} onClose={() => setNewBoardOpen(false)} title="Create New Board">
        <form onSubmit={handleCreateBoard} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">Board Name</label>
            <input type="text" required value={boardName} onChange={(e) => setBoardName(e.target.value)} placeholder="Acme Product Feedback" className="rr-input" />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-[#334155]">Accent Color</label>
            <div className="flex items-center gap-2">
              <input type="color" value={boardColor} onChange={(e) => setBoardColor(e.target.value)} className="h-10 w-14 rounded-lg border border-[#E2E8F0] cursor-pointer" />
              <input type="text" value={boardColor} onChange={(e) => setBoardColor(e.target.value)} className="rr-input font-mono" />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setNewBoardOpen(false)} className="rr-btn-secondary">Cancel</button>
            <button type="submit" disabled={creating} className="rr-btn-primary">Create Board</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

export default function AdminLayout() {
  return (
    <AdminWorkspaceProvider>
      <AdminShell />
    </AdminWorkspaceProvider>
  );
}
