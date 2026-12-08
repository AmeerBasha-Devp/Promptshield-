import { useState } from "react";
import { useChat } from "../../context/ChatContext";
import { AlertIcon, CloseIcon } from "../common/Icons";
import EmptyState from "./EmptyState";
import MessageInput from "./MessageInput";
import MessageList from "./MessageList";

export default function ChatWindow() {
  const { activeChatId, messages, isSendingHere, loadingMessages, error, dismissError } = useChat();
  const [preset, setPreset] = useState(null);

  const showEmpty = messages.length === 0 && !isSendingHere && !loadingMessages;

  return (
    <section className="chat" aria-label="Chat">
      {error && (
        <div className="banner banner--error" role="alert">
          <AlertIcon size={16} />
          <span>{error}</span>
          <button type="button" className="icon-btn" onClick={dismissError} aria-label="Dismiss error">
            <CloseIcon size={16} />
          </button>
        </div>
      )}

      <div className="chat__body">
        {showEmpty ? (
          <EmptyState onPick={(text) => setPreset({ text, nonce: Date.now() })} />
        ) : (
          <MessageList key={activeChatId || "new"} />
        )}
      </div>

      <MessageInput preset={preset} />
    </section>
  );
}
