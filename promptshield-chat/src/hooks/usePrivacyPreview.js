import { useEffect, useState } from "react";
import { privacyService } from "../services/privacyService";
import { PREVIEW_DEBOUNCE_MS } from "../config";

const IDLE = { status: "idle", sanitizedText: "", piiCount: 0, detections: [], error: null };

/**
 * Debounced live sanitization preview for the text being typed.
 * Stale requests are aborted so a slow response can never overwrite a newer one.
 */
export function usePrivacyPreview(text, mode) {
  const [preview, setPreview] = useState(IDLE);

  useEffect(() => {
    if (!text.trim()) {
      setPreview(IDLE);
      return undefined;
    }
    setPreview((p) => ({ ...p, status: "loading", error: null }));
    const controller = new AbortController();
    const timer = setTimeout(async () => {
      try {
        const res = await privacyService.sanitize({ text, mode }, { signal: controller.signal });
        setPreview({
          status: "ready",
          sanitizedText: res.sanitizedText,
          piiCount: res.piiCount,
          detections: res.detections || [],
          riskAssessment: res.riskAssessment || null,
          error: null,
        });
      } catch (err) {
        if (err.name === "AbortError") return;
        setPreview({ ...IDLE, status: "error", error: err.message || "Preview unavailable" });
      }
    }, PREVIEW_DEBOUNCE_MS);

    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [text, mode]);

  return preview;
}
