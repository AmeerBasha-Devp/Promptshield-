import { api } from "./apiClient";
import { tokenStore } from "./tokenStore";
import { USE_MOCK } from "../config";
import * as mock from "../mocks/mockBackend";

/*
 * Spring Boot endpoints expected:
 *   POST /api/auth/login     { email, password }        -> { accessToken, refreshToken?, user }
 *   POST /api/auth/register  { name, email, password }  -> { accessToken, refreshToken?, user }
 *   POST /api/auth/refresh   { refreshToken? }          -> { accessToken, refreshToken? }
 *   GET  /api/auth/me                                   -> user { id, name, email }
 *   POST /api/auth/logout                               -> 204
 */

function persist(session) {
  tokenStore.set({ accessToken: session.accessToken, refreshToken: session.refreshToken });
  return session.user;
}

export const authService = {
  async login({ email, password }) {
    const session = USE_MOCK
      ? await mock.login({ email, password })
      : await api.post("/auth/login", { email, password }, { auth: false });
    return persist(session);
  },

  async register({ name, email, password }) {
    const session = USE_MOCK
      ? await mock.register({ name, email, password })
      : await api.post("/auth/register", { name, email, password }, { auth: false });
    return persist(session);
  },

  async me() {
    return USE_MOCK ? mock.me() : api.get("/auth/me");
  },

  async logout() {
    try {
      if (!USE_MOCK) await api.post("/auth/logout");
    } catch {
      /* logging out locally is enough if the server call fails */
    } finally {
      tokenStore.clear();
    }
  },

  hasSession: () => Boolean(tokenStore.getAccess()),
};
