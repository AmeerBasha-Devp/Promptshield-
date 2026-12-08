import { API_BASE_URL } from "../config";
import { tokenStore } from "./tokenStore";

export class ApiError extends Error {
  constructor(message, status = 0, details = null) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.details = details;
  }
}

let onUnauthorized = () => {};
/** AuthContext registers a callback so an unrecoverable 401 logs the user out. */
export function setUnauthorizedHandler(fn) {
  onUnauthorized = fn || (() => {});
}

let refreshPromise = null;

async function refreshAccessToken() {
  // Share one in-flight refresh between concurrent requests.
  if (!refreshPromise) {
    refreshPromise = (async () => {
      const refreshToken = tokenStore.getRefresh();
      const res = await fetch(`${API_BASE_URL}/auth/refresh`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "include",
        body: JSON.stringify(refreshToken ? { refreshToken } : {}),
      });
      if (!res.ok) throw new ApiError("Session expired", res.status);
      const data = await res.json();
      tokenStore.set({ accessToken: data.accessToken, refreshToken: data.refreshToken });
      return data.accessToken;
    })().finally(() => {
      refreshPromise = null;
    });
  }
  return refreshPromise;
}

async function parseError(res) {
  let body = null;
  try {
    body = await res.json();
  } catch {
    /* non-JSON error body */
  }
  const message =
    body?.message || body?.error || body?.detail || `Request failed (${res.status})`;
  return new ApiError(message, res.status, body);
}

/**
 * Core request helper.
 * @param {string} path   path relative to API_BASE_URL, e.g. "/chats"
 * @param {object} opts   { method, body, auth = true, signal }
 */
export async function request(path, { method = "GET", body, auth = true, signal } = {}) {
  const doFetch = (token) =>
    fetch(`${API_BASE_URL}${path}`, {
      method,
      signal,
      credentials: "include",
      headers: {
        Accept: "application/json",
        ...(body !== undefined ? { "Content-Type": "application/json" } : {}),
        ...(auth && token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });

  let res;
  try {
    res = await doFetch(tokenStore.getAccess());
  } catch (err) {
    if (err.name === "AbortError") throw err;
    throw new ApiError("Cannot reach the server. Check your connection and try again.", 0);
  }

  if (res.status === 401 && auth) {
    try {
      const newToken = await refreshAccessToken();
      res = await doFetch(newToken);
    } catch {
      tokenStore.clear();
      onUnauthorized();
      throw new ApiError("Your session has expired. Please sign in again.", 401);
    }
  }

  if (!res.ok) throw await parseError(res);
  if (res.status === 204) return null;

  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

export const api = {
  get: (path, opts) => request(path, { ...opts, method: "GET" }),
  post: (path, body, opts) => request(path, { ...opts, method: "POST", body: body ?? {} }),
  patch: (path, body, opts) => request(path, { ...opts, method: "PATCH", body }),
  delete: (path, opts) => request(path, { ...opts, method: "DELETE" }),
};
