import React, { createContext, useContext, useMemo, useState } from 'react';
import { api } from '../api';

const AuthContext = createContext(null);

function readStoredUser() {
  try {
    const raw = localStorage.getItem('rr_user');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('rr_token'));
  const [user, setUser] = useState(readStoredUser);

  const persistSession = (authResponse) => {
    localStorage.setItem('rr_token', authResponse.token);
    localStorage.setItem('rr_user', JSON.stringify(authResponse.user));
    setToken(authResponse.token);
    setUser(authResponse.user);
  };

  const login = async (email, password) => {
    const res = await api.login(email, password);
    persistSession(res);
    return res;
  };

  const register = async (name, email, password) => {
    const res = await api.register(name, email, password);
    persistSession(res);
    return res;
  };

  const logout = () => {
    localStorage.removeItem('rr_token');
    localStorage.removeItem('rr_user');
    setToken(null);
    setUser(null);
  };

  const value = useMemo(
    () => ({
      token,
      user,
      isAuthenticated: Boolean(token && user),
      isAdmin: user?.role === 'ADMIN',
      login,
      register,
      logout,
    }),
    [token, user]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
