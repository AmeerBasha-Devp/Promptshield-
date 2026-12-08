import { useEffect, useRef } from "react";
import { useChat } from "../../context/ChatContext";
import Spinner from "../common/Spinner";
import MessageBubble from "./MessageBubble";
import TypingIndicator from "./TypingIndicator";

export default function MessageList() {
  const { messages, isSendingHere, loadingMessages, selectedModel } = useChat();
  const endRef = useRef(null);
  const scrollerRef = useRef(null);
  const stickToBottom = useRef(true);

  const onScroll = () => {
    const el = scrollerRef.current;
    if (!el) return;
    stickToBottom.current = el.scrollHeight - el.scrollTop - el.clientHeight < 120;
  };

  useEffect(() => {
    if (stickToBottom.current) endRef.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }, [messages, isSendingHere]);

  return (
    <div className="messages" ref={scrollerRef} onScroll={onScroll}>
      <div className="messages__inner" role="log" aria-live="polite" aria-label="Conversation">
        {loadingMessages && (
          <div className="messages__loading">
            <Spinner label="Loading messages" /> Loading conversation…
          </div>
        )}
        {messages.map((m) => (
          <MessageBubble key={m.id} message={m} />
        ))}
        {isSendingHere && <TypingIndicator modelName={selectedModel?.name} />}
        <div ref={endRef} />
      </div>
    </div>
  );
}
