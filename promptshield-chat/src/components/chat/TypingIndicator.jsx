import { ShieldIcon } from "../common/Icons";

export default function TypingIndicator({ modelName }) {
  return (
    <div className="msg msg--assistant" role="status" aria-live="polite">
      <div className="msg__avatar" aria-hidden="true">
        <ShieldIcon size={16} />
      </div>
      <div className="msg__main">
        <div className="msg__bubble msg__bubble--assistant typing">
          <span className="typing__dots" aria-hidden="true">
            <i />
            <i />
            <i />
          </span>
          <span className="typing__label">{modelName ? `${modelName} is thinking…` : "Thinking…"}</span>
        </div>
      </div>
    </div>
  );
}
