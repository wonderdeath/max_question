import React, { createContext, useContext, useState, useCallback } from 'react';
import { getStoredToken, logout as apiLogout } from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(getStoredToken());
  const [username, setUsername] = useState(null);
  const [mode, setMode] = useState('basic'); // 'basic' or 'advanced'

  const login = useCallback((newToken, newUsername) => {
    setToken(newToken);
    setUsername(newUsername);
  }, []);

  const logout = useCallback(() => {
    apiLogout();
    setToken(null);
    setUsername(null);
  }, []);

  const toggleMode = useCallback(() => {
    setMode(prev => prev === 'basic' ? 'advanced' : 'basic');
  }, []);

  return (
    <AuthContext.Provider value={{ token, username, mode, login, logout, toggleMode }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used within AuthProvider');
  return context;
}
