// Token persistence. sessionStorage keeps the session across page reloads but
// clears it when the tab closes. If your Spring Boot app issues the refresh
// token as an httpOnly cookie (recommended), leave refreshToken unset here and
// the client will rely on the cookie (see apiClient: credentials: "include").

const ACCESS_KEY = "ps.accessToken";
const REFRESH_KEY = "ps.refreshToken";

function read(key) {
  try {
    return sessionStorage.getItem(key);
  } catch {
    return null;
  }
}

function write(key, value) {
  try {
    if (value) sessionStorage.setItem(key, value);
    else sessionStorage.removeItem(key);
  } catch {
    /* storage unavailable - ignore */
  }
}

export const tokenStore = {
  getAccess: () => read(ACCESS_KEY),
  getRefresh: () => read(REFRESH_KEY),
  set({ accessToken, refreshToken }) {
    write(ACCESS_KEY, accessToken || null);
    if (refreshToken !== undefined) write(REFRESH_KEY, refreshToken || null);
  },
  clear() {
    write(ACCESS_KEY, null);
    write(REFRESH_KEY, null);
  },
};
