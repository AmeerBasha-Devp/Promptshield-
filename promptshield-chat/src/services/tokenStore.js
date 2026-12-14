// Access token persistence. sessionStorage keeps a session across page reloads
// and clears it when the tab closes. This backend currently has no refresh token.

const ACCESS_KEY = "ps.accessToken";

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
  set({ accessToken }) {
    write(ACCESS_KEY, accessToken || null);
  },
  clear() {
    write(ACCESS_KEY, null);
  },
};
