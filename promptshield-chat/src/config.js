export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || "/api").replace(/\/$/, "");
export const USE_MOCK = String(import.meta.env.VITE_USE_MOCK).toLowerCase() === "true";

export const PRIVACY_MODES = [
  {
    id: "STRICT",
    label: "Strict",
    description: "Masks every detected PII type before the prompt leaves your organization.",
  },
  {
    id: "BALANCED",
    label: "Balanced",
    description: "Masks high-risk PII (IDs, cards, credentials, contact details) and keeps names for context.",
  },
  {
    id: "OFF",
    label: "Off",
    description: "No masking. The prompt is sent exactly as written. Not recommended.",
  },
];

export const DEFAULT_PRIVACY_MODE = "STRICT";
export const MAX_PROMPT_LENGTH = 8000;
export const PREVIEW_DEBOUNCE_MS = 450;
