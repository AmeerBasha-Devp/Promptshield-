import { useEffect, useRef, useState } from "react";
import { MAX_PROMPT_LENGTH, PRIVACY_MODES } from "../../config";
import { useChat } from "../../context/ChatContext";
import { usePrivacyPreview } from "../../hooks/usePrivacyPreview";
import SanitizedPreview from "../privacy/SanitizedPreview";
import ReviewModal from "../privacy/ReviewModal";
import Spinner from "../common/Spinner";
import { SendIcon, StopIcon } from "../common/Icons";

export default function MessageInput({ preset }) {
  const {
    privacyMode,
    protectionEnabled,
    reviewBeforeSend,
    isSending,
    isSendingHere,
    selectedModel,
    requestSanitized,
    deliver,
    stopGenerating,
  } = useChat();

  const [text, setText] = useState("");
  const [checking, setChecking] = useState(false);
  const [review, setReview] = useState(null);
  const [checkError, setCheckError] = useState(null);
  const textareaRef = useRef(null);

  const preview = usePrivacyPreview(text, privacyMode);
  const modeLabel = PRIVACY_MODES.find((m) => m.id === privacyMode)?.label || privacyMode;

  // Suggestion chips from the empty state fill the box.
  useEffect(() => {
    if (preset?.text) {
      setText(preset.text);
      textareaRef.current?.focus();
    }
  }, [preset]);

  // Auto-grow the textarea up to a max height.
  useEffect(() => {
    const el = textareaRef.current;
    if (!el) return;
    el.style.height = "auto";
    el.style.height = `${Math.min(el.scrollHeight, 220)}px`;
  }, [text]);

  const trimmed = text.trim();
  const tooLong = text.length > MAX_PROMPT_LENGTH;
  const previewBlocksSend = protectionEnabled && trimmed && preview.status === "error";
  const canSend = Boolean(trimmed) && !tooLong && !isSending && !checking && !previewBlocksSend;

  async function submit() {
    if (!canSend) return;
    setCheckError(null);

    if (!protectionEnabled) {
      setText("");
      deliver({ text: trimmed, originalContent: trimmed, piiCount: 0, reviewed: false });
      return;
    }

    setChecking(true);
    try {
      // Always sanitize at send time; never trust a possibly stale preview.
      const res = await requestSanitized(trimmed);
      if (reviewBeforeSend && res.piiCount > 0) {
        setReview({
          original: trimmed,
          sanitized: res.sanitizedText,
          piiCount: res.piiCount,
          detections: res.detections || [],
          riskAssessment: res.riskAssessment || null,
        });
        return;
      }
      setText("");
      deliver({ text: res.sanitizedText, originalContent: trimmed, piiCount: res.piiCount, reviewed: false });
    } catch (err) {
      // Fail closed: if privacy checks are unavailable, do not send.
      setCheckError(`Not sent: privacy check failed (${err.message || "unknown error"}). Try again.`);
    } finally {
      setChecking(false);
    }
  }

  async function confirmReview(finalText) {
    let outgoing = finalText;
    let count = review.piiCount;
    if (finalText !== review.sanitized) {
      const again = await requestSanitized(finalText); // re-check edits
      outgoing = again.sanitizedText;
      count += again.piiCount;
    }
    setReview(null);
    setText("");
    deliver({ text: outgoing, originalContent: review.original, piiCount: count, reviewed: true });
  }

  function onKeyDown(e) {
    if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing) {
      e.preventDefault();
      submit();
    }
  }

  return (
    <div className="composer">
      <div className="composer__inner">
        <SanitizedPreview
          preview={preview}
          protectionEnabled={protectionEnabled}
          modeLabel={modeLabel}
          hasText={Boolean(trimmed)}
        />

        {checkError && (
          <p className="form-error" role="alert">
            {checkError}
          </p>
        )}

        <div className="composer__box">
          <label htmlFor="prompt-input" className="sr-only">
            Message {selectedModel?.name || "the assistant"}
          </label>
          <textarea
            id="prompt-input"
            ref={textareaRef}
            className="composer__input"
            rows={1}
            value={text}
            placeholder={`Message ${selectedModel?.name || "the assistant"}…`}
            onChange={(e) => setText(e.target.value)}
            onKeyDown={onKeyDown}
            aria-describedby="composer-hint"
          />

          {isSendingHere ? (
            <button type="button" className="send-btn send-btn--stop" onClick={stopGenerating} aria-label="Stop generating">
              <StopIcon size={18} />
            </button>
          ) : (
            <button type="button" className="send-btn" onClick={submit} disabled={!canSend} aria-label="Send message">
              {checking ? <Spinner size={18} label="Checking privacy" /> : <SendIcon size={18} />}
            </button>
          )}
        </div>

        <p id="composer-hint" className={`composer__hint ${tooLong ? "composer__hint--error" : ""}`}>
          <span>Enter to send · Shift+Enter for a new line</span>
          <span>
            {text.length.toLocaleString()} / {MAX_PROMPT_LENGTH.toLocaleString()}
          </span>
        </p>
      </div>

      {review && (
        <ReviewModal
          review={review}
          modeLabel={modeLabel}
          modelName={selectedModel?.name}
          onCancel={() => setReview(null)}
          onConfirm={confirmReview}
        />
      )}
    </div>
  );
}
