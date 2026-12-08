import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { request } from '../api/client.js';

const AuthContext = createContext(null);
const TOKEN_KEY = 'ps_token';

// sessionStorage: cleared when the tab closes. Trade-off: any XSS bug could read it.
// For production, prefer an HttpOnly, Secure, SameSite cookie set by the backend.
const readToken = () => {
  try { return sessionStorage.getItem(TOKEN_KEY); } catch { return null; }
};
const writeToken = (t) => {
  try { t ? sessionStorage.setItem(TOKEN_KEY, t) : sessionStorage.removeItem(TOKEN_KEY); } catch { /* ignore */ }
};

export function AuthProvider({ children }) {
  const [token, setToken] = useState(readToken);
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(Boolean(readToken()));

  const clear = useCallback(() => {
    writeToken(null);
    setToken(null);
    setUser(null);
  }, []);

  // On page refresh, ask the backend who we are. A rejected token logs us out.
  useEffect(() => {
    if (!token || user) { setLoading(false); return; }
    let cancelled = false;
    request('/users/me', { token })
      .then((u) => !cancelled && setUser(u))
      .catch(() => !cancelled && clear())
      .finally(() => !cancelled && setLoading(false));
    return () => { cancelled = true; };
  }, [token, user, clear]);

  const startSession = (data) => {
    writeToken(data.accessToken);
    setToken(data.accessToken);
    setUser(data.user);
  };

  const login = async (email, password) =>
    startSession(await request('/auth/login', { method: 'POST', body: { email, password } }));

  const register = async (name, email, password) =>
    startSession(await request('/auth/register', { method: 'POST', body: { name, email, password } }));

  const logout = async () => {
    try { await request('/auth/logout', { method: 'POST', token }); } catch { /* still clear locally */ }
    clear();
  };

  const updateName = async (name) => {
    try {
      setUser(await request('/users/me', { method: 'PUT', token, body: { name } }));
    } catch (e) {
      if (e.status === 401) clear();
      throw e;
    }
  };

  const value = useMemo(
    () => ({ token, user, loading, isAuthenticated: Boolean(token && user), login, register, logout, updateName }),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [token, user, loading]
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
