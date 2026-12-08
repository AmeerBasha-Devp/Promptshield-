import { useCopy } from "../../hooks/useCopy";
import { CheckIcon, CopyIcon } from "./Icons";

export default function CopyButton({ text, label = "Copy", className = "" }) {
  const [copy, state] = useCopy();
  const text_ = state === "copied" ? "Copied" : state === "error" ? "Failed" : label;

  return (
    <button
      type="button"
      className={`btn btn--ghost btn--sm ${className}`}
      onClick={() => copy(text)}
      aria-label={`${label} to clipboard`}
    >
      {state === "copied" ? <CheckIcon size={15} /> : <CopyIcon size={15} />}
      <span>{text_}</span>
      <span className="sr-only" role="status" aria-live="polite">
        {state === "copied" ? "Copied to clipboard" : ""}
      </span>
    </button>
  );
}
