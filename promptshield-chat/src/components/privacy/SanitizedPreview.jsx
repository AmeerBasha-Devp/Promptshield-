import { useState } from "react";
import { piiLabel } from "../../utils/format";
import { AlertIcon, EyeIcon, ShieldIcon } from "../common/Icons";
import Spinner from "../common/Spinner";

/** Live preview of the sanitized prompt shown above the message box. */
export default function SanitizedPreview({ preview, protectionEnabled, modeLabel, hasText }) {
  const [expanded, setExpanded] = useState(true);

  if (!protectionEnabled) {
    return (
      <div className="preview preview--warn" role="status" aria-live="polite">
        <AlertIcon size={16} />
        <span>
          Privacy protection is off. Your prompt will be sent exactly as written.
          {preview.status === "ready" && preview.piiCount > 0 && (
            <> Risk assessment: <strong>{preview.riskAssessment?.level || "UNKNOWN"} ({preview.riskAssessment?.score ?? "?"}/100)</strong>. {preview.riskAssessment?.recommendation}</>
          )}
          {preview.status === "loading" && " Checking for sensitive data…"}
        </span>
      </div>
    );
  }

  if (!hasText) {
    return (
      <div className="preview preview--idle" role="status">
        <ShieldIcon size={16} />
        <span>
          {modeLabel} protection active. Sensitive data is masked before it reaches the AI.
        </span>
      </div>
    );
  }

  if (preview.status === "error") {
    return (
      <div className="preview preview--warn" role="alert">
        <AlertIcon size={16} />
        <span>Preview unavailable ({preview.error}). Sending is paused until privacy checks work.</span>
      </div>
    );
  }

  const counts = preview.detections.reduce((acc, d) => {
    acc[d.type] = (acc[d.type] || 0) + 1;
    return acc;
  }, {});

  return (
    <div className="preview" aria-live="polite">
      <div className="preview__bar">
        <span className={`count-chip ${preview.piiCount > 0 ? "count-chip--alert" : ""}`}>
          {preview.status === "loading" ? <Spinner size={12} label="Scanning" /> : <ShieldIcon size={13} />}
          {preview.status === "loading" ? "Scanning…" : `${preview.piiCount} PII detected`}
        </span>

        {Object.entries(counts).map(([type, n]) => (
          <span key={type} className="tag">
            {piiLabel(type)} ×{n}
          </span>
        ))}

        {preview.status === "ready" && preview.riskAssessment && (
          <span className="tag" aria-label={`Risk ${preview.riskAssessment.level}, score ${preview.riskAssessment.score} out of 100`}>
            Risk: {preview.riskAssessment.level} · {preview.riskAssessment.score}/100
          </span>
        )}

        {preview.status === "ready" && preview.piiCount === 0 && (
          <span className="preview__ok">No sensitive data found</span>
        )}

        {preview.piiCount > 0 && (
          <button
            type="button"
            className="btn btn--ghost btn--sm preview__toggle"
            aria-expanded={expanded}
            onClick={() => setExpanded((e) => !e)}
          >
            <EyeIcon size={15} />
            {expanded ? "Hide preview" : "Show preview"}
          </button>
        )}
      </div>

      {preview.status === "ready" && preview.riskAssessment?.recommendation && preview.piiCount > 0 && (
        <small className="preview__risk-recommendation">{preview.riskAssessment.recommendation}</small>
      )}

      {preview.piiCount > 0 && expanded && (
        <div className="preview__body">
          <span className="preview__label">What the AI will receive</span>
          <p className="preview__text">{highlightPlaceholders(preview.sanitizedText)}</p>
        </div>
      )}
    </div>
  );
}

/** Wraps [TYPE_n] placeholders in <mark> so masked values stand out. */
export function highlightPlaceholders(text) {
  const parts = text.split(/(\[[A-Z_]+_\d+\])/g);
  return parts.map((part, i) =>
    /^\[[A-Z_]+_\d+\]$/.test(part) ? (
      <mark key={i} className="mask">
        {part}
      </mark>
    ) : (
      <span key={i}>{part}</span>
    )
  );
}
