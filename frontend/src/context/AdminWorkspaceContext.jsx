import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { toast } from 'sonner';
import { api } from '../api';
import { useAuth } from './AuthContext';

const AdminWorkspaceContext = createContext(null);

export function AdminWorkspaceProvider({ children }) {
  const { isAuthenticated, isAdmin } = useAuth();
  const [boards, setBoards] = useState([]);
  const [selectedBoardId, setSelectedBoardId] = useState('');
  const [items, setItems] = useState([]);
  const [moderationQueue, setModerationQueue] = useState([]);
  const [analytics, setAnalytics] = useState(null);
  const [announcements, setAnnouncements] = useState([]);
  const [localDraftAnnouncements, setLocalDraftAnnouncements] = useState([]);
  const [apiKeys, setApiKeys] = useState([]);
  const [webhooks, setWebhooks] = useState([]);
  const [members, setMembers] = useState([]);
  const [teams, setTeams] = useState([]);
  const [projectViews, setProjectViews] = useState([]);
  const [pendingInvites, setPendingInvites] = useState([]);
  const [loading, setLoading] = useState(false);

  const loadBoards = useCallback(async () => {
    if (!isAuthenticated || !isAdmin) return;
    try {
      const list = await api.listBoards();
      setBoards(list || []);
      setSelectedBoardId((prev) => {
        if (prev && list.some((b) => b.id === prev)) return prev;
        const demo = list.find((b) => b.slug === 'demo-app');
        return demo ? demo.id : list[0]?.id || '';
      });
    } catch (err) {
      toast.error(err.message);
    }
  }, [isAuthenticated, isAdmin]);

  useEffect(() => {
    loadBoards();
  }, [loadBoards]);

  const selectedBoard = boards.find((b) => b.id === selectedBoardId) || null;

  const loadBoardData = useCallback(async () => {
    if (!isAuthenticated || !isAdmin || !selectedBoard) return;
    setLoading(true);
    try {
      const [fbList, queueRes, analyticsRes, annRes, keysRes, whRes, memberRes, teamsRes, viewsRes] = await Promise.all([
        api.listBoardFeedbackAdmin(selectedBoard.id),
        api.getModerationQueue(selectedBoard.id),
        api.getAnalytics(selectedBoard.id),
        api.getAnnouncements(selectedBoard.slug),
        api.listApiKeys(selectedBoard.id),
        api.listWebhooks(selectedBoard.id),
        api.listMembers(selectedBoard.id),
        api.listTeams(selectedBoard.id),
        api.listProjectViews(selectedBoard.id),
      ]);
      setItems(fbList || []);
      setModerationQueue(queueRes || []);
      setAnalytics(analyticsRes);
      setAnnouncements(annRes || []);
      setApiKeys(keysRes || []);
      setWebhooks(whRes || []);
      setMembers(memberRes || []);
      setTeams(teamsRes || []);
      setProjectViews(viewsRes || []);
    } catch (err) {
      toast.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated, isAdmin, selectedBoard]);

  useEffect(() => {
    loadBoardData();
  }, [loadBoardData]);

  const reloadAll = useCallback(async () => {
    await loadBoards();
    await loadBoardData();
  }, [loadBoards, loadBoardData]);

  const addSentInvite = (invite) => {
    setPendingInvites((prev) => [invite, ...prev]);
  };

  const addLocalDraftAnnouncement = (entry) => {
    setLocalDraftAnnouncements((prev) => [entry, ...prev.filter((e) => e.id !== entry.id)]);
  };

  return (
    <AdminWorkspaceContext.Provider
      value={{
        boards,
        selectedBoardId,
        setSelectedBoardId,
        selectedBoard,
        items,
        setItems,
        moderationQueue,
        analytics,
        announcements,
        localDraftAnnouncements,
        addLocalDraftAnnouncement,
        apiKeys,
        webhooks,
        members,
        teams,
        projectViews,
        pendingInvites,
        addSentInvite,
        loading,
        loadBoards,
        loadBoardData,
        reloadAll,
      }}
    >
      {children}
    </AdminWorkspaceContext.Provider>
  );
}

export function useAdminWorkspace() {
  return useContext(AdminWorkspaceContext);
}
