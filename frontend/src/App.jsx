import React, { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import LandingPage from './pages/LandingPage';
import LiveDemoChooserPage from './pages/LiveDemoChooserPage';
import MarketingRoadmapPage from './pages/MarketingRoadmapPage';
import MarketingChangelogPage from './pages/MarketingChangelogPage';
import AuthPage from './pages/AuthPage';
import AcceptInvitePage from './pages/AcceptInvitePage';
import PublicBoardPage from './pages/PublicBoardPage';
import FeedbackDetailPage from './pages/FeedbackDetailPage';
import RoadmapPage from './pages/RoadmapPage';
import ChangelogPage from './pages/ChangelogPage';
import EmbedPage from './pages/EmbedPage';
import AdminLayout from './components/AdminLayout';
import AdminDashboardOverview from './pages/admin/AdminDashboardOverview';
import AdminProjectsPage from './pages/admin/AdminProjectsPage';
import AdminModerationPage from './pages/admin/AdminModerationPage';
import AdminChangelogPage from './pages/admin/AdminChangelogPage';
import AdminTeamsPage from './pages/admin/AdminTeamsPage';
import AdminIntegrationsPage from './pages/admin/AdminIntegrationsPage';
import AdminSettingsPage from './pages/admin/AdminSettingsPage';

function ScrollToTop() {
  const { pathname, hash } = useLocation();
  useEffect(() => {
    if (!hash) {
      window.scrollTo(0, 0);
    }
  }, [pathname, hash]);
  return null;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <ScrollToTop />
        <Routes>
          {/* Marketing & General Platform Showcase Routes */}
          <Route path="/" element={<LandingPage />} />
          <Route path="/live-demo" element={<LiveDemoChooserPage />} />
          <Route path="/roadmap" element={<MarketingRoadmapPage />} />
          <Route path="/changelog" element={<MarketingChangelogPage />} />

          {/* Auth & Invites */}
          <Route path="/login" element={<AuthPage defaultMode="login" />} />
          <Route path="/register" element={<AuthPage defaultMode="register" />} />
          <Route path="/accept-invite" element={<AcceptInvitePage />} />

          {/* Tenant Public Board & Embed Routes */}
          <Route path="/b/:slug" element={<PublicBoardPage />} />
          <Route path="/b/:slug/item/:itemSlug" element={<FeedbackDetailPage />} />
          <Route path="/b/:slug/roadmap" element={<RoadmapPage />} />
          <Route path="/b/:slug/changelog" element={<ChangelogPage />} />
          <Route path="/embed/:slug" element={<EmbedPage />} />

          {/* Admin Workspace */}
          <Route path="/admin" element={<AdminLayout />}>
            <Route index element={<Navigate to="/admin/dashboard" replace />} />
            <Route path="dashboard" element={<AdminDashboardOverview />} />
            <Route path="analytics" element={<AdminDashboardOverview />} />
            <Route path="projects" element={<AdminProjectsPage />} />
            <Route path="moderation" element={<AdminModerationPage />} />
            <Route path="changelog" element={<AdminChangelogPage />} />
            <Route path="teams" element={<AdminTeamsPage />} />
            <Route path="feedback" element={<Navigate to="/admin/moderation" replace />} />
            <Route path="integrations" element={<AdminIntegrationsPage />} />
            <Route path="settings" element={<AdminSettingsPage />} />
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
