import { api } from "./apiClient";
import { USE_MOCK } from "../config";
import * as mock from "../mocks/mockBackend";

/*
 * Spring Boot endpoints expected (all require Authorization: Bearer <jwt>):
 *   GET    /api/models                       -> [{ id, name, provider, description? }]
 *   GET    /api/chats                        -> [{ id, title, updatedAt }]
 *   POST   /api/chats        { title?, model } -> { id, title, updatedAt }
 *   PATCH  /api/chats/{id}   { title }       -> { id, title, updatedAt }
 *   DELETE /api/chats/{id}                   -> 204
 *   GET    /api/chats/{id}/messages          -> [Message]
 *   POST   /api/chats/{id}/messages
 *          { content, model, privacyMode, reviewed }
 *                                            -> { userMessage, assistantMessage, chat? }
 *
 * Message = { id, role: "user"|"assistant", content, createdAt, model?,
 *             privacy?: { mode, piiCount } }
 *
 * The browser never talks directly to AI providers. Spring Boot re-runs
 * sanitization server-side, routes to the selected provider and stores the
 * sanitized transcript. The mock backend still returns canned demo replies.
 */

export const chatService = {
  listModels: () => (USE_MOCK ? mock.listModels() : api.get("/models")),

  listChats: () => (USE_MOCK ? mock.listChats() : api.get("/chats")),

  createChat: ({ title, model }) =>
    USE_MOCK ? mock.createChat({ title, model }) : api.post("/chats", { title, model }),

  renameChat: (id, title) =>
    USE_MOCK ? mock.renameChat(id, title) : api.patch(`/chats/${encodeURIComponent(id)}`, { title }),

  deleteChat: (id) =>
    USE_MOCK ? mock.deleteChat(id) : api.delete(`/chats/${encodeURIComponent(id)}`),

  getMessages: (id) =>
    USE_MOCK ? mock.getMessages(id) : api.get(`/chats/${encodeURIComponent(id)}/messages`),

  sendMessage: (id, payload, { signal } = {}) =>
    USE_MOCK
      ? mock.sendMessage(id, payload, { signal })
      : api.post(`/chats/${encodeURIComponent(id)}/messages`, payload, { signal }),
};
