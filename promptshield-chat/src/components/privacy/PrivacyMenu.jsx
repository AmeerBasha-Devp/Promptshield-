import { useEffect, useId, useRef, useState } from "react";
import { PRIVACY_MODES } from "../../config";
import { useChat } from "../../context/ChatContext";
import { ChevronDownIcon, ShieldIcon, ShieldOffIcon } from "../common/Icons";

/**
 * Header control: shows whether protection is on, the active privacy mode and
 * how many PII values were masked in this conversation. Opens a panel to change
 * the mode and the "review before sending" preference.
 */
export default function PrivacyMenu() {
  const {
    privacyMode,
    setPrivacyMode,
    reviewBeforeSend,
    setReviewBeforeSend,
    protectionEnabled,
    messages,
  } = useChat();
  const [open, setOpen] = useState(false);
  const rootRef = useRef(null);
  const panelId = useId();
  const groupName = useId();

  const maskedInChat = messages.reduce(
    (sum, m) => sum + (m.role === "user" ? m.privacy?.piiCount || 0 : 0),
    0
  );
  const mode = PRIVACY_MODES.find((m) => m.id === privacyMode) || PRIVACY_MODES[0];

  useEffect(() => {
    if (!open) return undefined;
    const onDown = (e) => {
      if (rootRef.current && !rootRef.current.contains(e.target)) setOpen(false);
    };
    const onKey = (e) => {
      if (e.key === "Escape") {
        setOpen(false);
        rootRef.current?.querySelector("button[aria-expanded]")?.focus();
      }
    };
    document.addEventListener("mousedown", onDown);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("mousedown", onDown);
      document.removeEventListener("keydown", onKey);
    };
  }, [open]);

  return (
    <div className="privacy-menu" ref={rootRef}>
      <button
        type="button"
        className={`status-pill ${protectionEnabled ? "status-pill--on" : "status-pill--off"}`}
        aria-expanded={open}
        aria-controls={panelId}
        onClick={() => setOpen((o) => !o)}
      >
        {protectionEnabled ? <ShieldIcon size={16} /> : <ShieldOffIcon size={16} />}
        <span className="status-pill__text">
          <strong>{protectionEnabled ? "Protection on" : "Protection off"}</strong>
          <span className="status-pill__sub">
            {mode.label} mode
            {protectionEnabled && ` · ${maskedInChat} masked`}
          </span>
        </span>
        <ChevronDownIcon size={14} />
      </button>

      {open && (
        <div className="popover" id={panelId} role="dialog" aria-label="Privacy settings">
          <fieldset className="popover__group">
            <legend className="popover__legend">Privacy mode</legend>
            {PRIVACY_MODES.map((m) => (
              <label key={m.id} className={`radio-card ${privacyMode === m.id ? "is-selected" : ""}`}>
                <input
                  type="radio"
                  name={groupName}
                  value={m.id}
                  checked={privacyMode === m.id}
                  onChange={() => setPrivacyMode(m.id)}
                />
                <span>
                  <span className="radio-card__title">{m.label}</span>
                  <span className="radio-card__desc">{m.description}</span>
                </span>
              </label>
            ))}
          </fieldset>

          <label className="switch-row">
            <input
              type="checkbox"
              role="switch"
              checked={reviewBeforeSend}
              disabled={!protectionEnabled}
              onChange={(e) => setReviewBeforeSend(e.target.checked)}
            />
            <span>
              <span className="radio-card__title">Review before sending</span>
              <span className="radio-card__desc">
                Pause to check the sanitized prompt whenever sensitive data is found.
              </span>
            </span>
          </label>
        </div>
      )}
    </div>
  );
}
