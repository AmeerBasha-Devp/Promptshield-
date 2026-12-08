import { parseBlocks } from "../../utils/format";
import CopyButton from "../common/CopyButton";
import { highlightPlaceholders } from "../privacy/SanitizedPreview";

/**
 * Renders message text. Handles fenced code blocks (with their own copy button)
 * and highlights PromptShield placeholders. Content is rendered as React text
 * nodes, never as HTML, so model output cannot inject markup.
 */
export default function MessageContent({ text, highlight = false }) {
  const blocks = parseBlocks(text);
  return (
    <div className="msg-content">
      {blocks.map((b, i) =>
        b.type === "code" ? (
          <div className="code-block" key={i}>
            <div className="code-block__bar">
              <span>{b.lang || "code"}</span>
              <CopyButton text={b.value} label="Copy code" />
            </div>
            <pre>
              <code>{b.value}</code>
            </pre>
          </div>
        ) : (
          <p key={i} className="msg-content__text">
            {highlight ? highlightPlaceholders(b.value.trim()) : b.value.trim()}
          </p>
        )
      )}
    </div>
  );
}
