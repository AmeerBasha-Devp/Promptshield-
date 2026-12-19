import { useState } from "react";
import Modal from "../common/Modal";
import Spinner from "../common/Spinner";
import { piiLabel } from "../../utils/format";
import { highlightPlaceholders } from "./SanitizedPreview";

/**
 * Lets the user review (and optionally edit) the sanitized prompt before it is sent.
 * Any edit is re-checked by the privacy engine, so the user cannot accidentally
 * type sensitive data back in.
 */
export default function ReviewModal({ review, modeLabel, modelName, onCancel, onConfirm }) {
  const [text, setText] = useState(review.sanitized);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);

  const edited = text !== review.sanitized;
  const counts = review.detections.reduce((acc, d) => {
    acc[d.type] = (acc[d.type] || 0) + 1;
    return acc;
  }, {});

  async function confirm() {
    if (!text.trim() || busy) return;
    setBusy(true);
    setError(null);
    try {
      await onConfirm(text.trim());
    } catch (err) {
      setError(err.message || "Could not verify the edited prompt.");
      setBusy(false);
    }
  }

  return (
    <Modal
      title="Review before sending"
      wide
      onClose={busy ? () => {} : onCancel}
      footer={
        <>
          <button type="button" className="btn btn--secondary" onClick={onCancel} disabled={busy}>
            Back to editing
          </button>
          <button type="button" className="btn btn--primary" onClick={confirm} disabled={busy || !text.trim()}>
            {busy && <Spinner size={14} label="Checking" />}
            Send sanitized prompt
          </button>
        </>
      }
    >
      <p className="modal__lead">
        <strong>{review.piiCount} sensitive {review.piiCount === 1 ? "item was" : "items were"} masked</strong> in{" "}
        {modeLabel} mode. Only this version goes to <strong>{modelName || "the selected model"}</strong>.
      </p>
      {review.riskAssessment && (
        <p className="modal__lead">
          Risk assessment: <strong>{review.riskAssessment.level} ({review.riskAssessment.score}/100)</strong>. {review.riskAssessment.recommendation}
        </p>
      )}

      <div className="tag-row">
        {Object.entries(counts).map(([type, n]) => (
          <span key={type} className="tag">
            {piiLabel(type)} ×{n}
          </span>
        ))}
      </div>

      <div className="review-grid">
        <section>
          <h3 className="review-grid__title">Your original</h3>
          <div className="review-box review-box--original" tabIndex={0} aria-label="Original prompt, read only">
            {review.original}
          </div>
          <p className="review-grid__hint">Sent only to PromptShield's backend for masking; it is not sent to the AI provider.</p>
        </section>

        <section>
          <h3 className="review-grid__title">
            <label htmlFor="sanitized-edit">Sanitized prompt (editable)</label>
          </h3>
          <textarea
            id="sanitized-edit"
            data-autofocus
            className="review-box review-box--edit"
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={8}
          />
          <p className="review-grid__hint">
            {edited ? "Edits are re-checked for PII when you send." : "Placeholders like [EMAIL_1] replace the real values."}
          </p>
        </section>
      </div>

      <div className="review-preview" aria-label="Highlighted placeholders">
        <span className="preview__label">Masked values</span>
        <p className="preview__text">{highlightPlaceholders(text)}</p>
      </div>

      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
    </Modal>
  );
}
