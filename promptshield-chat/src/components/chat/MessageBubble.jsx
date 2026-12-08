import { useChat } from "../../context/ChatContext";
import { formatTime } from "../../utils/format";
import CopyButton from "../common/CopyButton";
import { AlertIcon, RetryIcon, ShieldIcon } from "../common/Icons";
import MessageContent from "./MessageContent";

export default function MessageBubble({ message }) {
  const { retryMessage, isSending } = useChat();
  const isUser = message.role === "user";

  if (isUser) {
    const masked = message.privacy?.piiCount || 0;
    return (
      <article className="msg msg--user" aria-label="Your message">
        <div className="msg__bubble msg__bubble--user">
          <MessageContent text={message.content} highlight />
        </div>
        <div className="msg__meta">
          {message.status === "sending" && <span>Sending…</span>}
          {message.status !== "sending" && message.status !== "failed" && (
            <>
              {message.privacy?.mode && message.privacy.mode !== "OFF" && (
                <span className="msg__badge" title={`${message.privacy.mode} mode`}>
                  <ShieldIcon size={12} />
                  {masked > 0 ? `${masked} masked` : "Checked"}
                </span>
              )}
              <time dateTime={message.createdAt}>{formatTime(message.createdAt)}</time>
            </>
          )}
          {message.status === "failed" && (
            <span className="msg__failed" role="alert">
              <AlertIcon size={13} />
              {message.error || "Failed to send"}
              <button
                type="button"
                className="btn btn--ghost btn--sm"
                onClick={() => retryMessage(message.id)}
                disabled={isSending}
              >
                <RetryIcon size={14} />
                Retry
              </button>
            </span>
          )}
        </div>
      </article>
    );
  }

  return (
    <article className="msg msg--assistant" aria-label="AI response">
      <div className="msg__avatar" aria-hidden="true">
        <ShieldIcon size={16} />
      </div>
      <div className="msg__main">
        <div className="msg__bubble msg__bubble--assistant">
          <MessageContent text={message.content} />
        </div>
        <div className="msg__meta">
          {message.model && <span className="msg__model">{message.model}</span>}
          <time dateTime={message.createdAt}>{formatTime(message.createdAt)}</time>
          <CopyButton text={message.content} label="Copy response" />
        </div>
      </div>
    </article>
  );
}
