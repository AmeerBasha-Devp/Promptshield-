import { api } from "./apiClient";
import { USE_MOCK } from "../config";
import * as mock from "../mocks/mockBackend";

/*
 * POST /api/privacy/sanitize   { text, mode }
 *   -> { sanitizedText, piiCount, detections: [{ type, placeholder }] }
 *
 * This calls the backend privacy engine (Modules 5 and 7) exposed by Spring Boot.
 * The UI uses it for the live preview and the review step; the server
 * sanitizes again on send, so the UI cannot be used to bypass protection.
 */

export const privacyService = {
  async sanitize({ text, mode }, { signal } = {}) {
    if (!text || !text.trim()) {
      return { sanitizedText: text || "", piiCount: 0, detections: [], riskAssessment: { score: 0, level: "NONE", recommendation: "" } };
    }
    return USE_MOCK
      ? mock.sanitize({ text, mode })
      : api.post("/privacy/sanitize", { text, mode }, { signal });
  },
  getSettings: () => (USE_MOCK ? mock.getPrivacySettings() : api.get("/privacy/settings")),
  updateSettings: (settings) => (USE_MOCK ? mock.updatePrivacySettings(settings) : api.put("/privacy/settings", settings)),
};
