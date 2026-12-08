import { useEffect, useRef, useState } from "react";
import { ChatIcon, CheckIcon, CloseIcon, EditIcon, TrashIcon } from "../common/Icons";

export default function ChatListItem({ chat, active, onSelect, onRename, onDelete }) {
  const [mode, setMode] = useState("view"); // view | rename | confirm-delete
  const [title, setTitle] = useState(chat.title);
  const inputRef = useRef(null);

  useEffect(() => {
    if (mode === "rename") inputRef.current?.select();
  }, [mode]);

  if (mode === "rename") {
    const save = () => {
      if (title.trim() && title.trim() !== chat.title) onRename(chat.id, title);
      setMode("view");
    };
    return (
      <li className="chat-item chat-item--editing">
        <input
          ref={inputRef}
          className="chat-item__input"
          value={title}
          aria-label="Conversation title"
          maxLength={80}
          onChange={(e) => setTitle(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter") save();
            if (e.key === "Escape") {
              setTitle(chat.title);
              setMode("view");
            }
          }}
        />
        <button type="button" className="icon-btn icon-btn--sm" onClick={save} aria-label="Save title">
          <CheckIcon size={15} />
        </button>
      </li>
    );
  }

  if (mode === "confirm-delete") {
    return (
      <li className="chat-item chat-item--confirm" role="group" aria-label={`Delete ${chat.title}?`}>
        <span className="chat-item__confirm-text">Delete this chat?</span>
        <button
          type="button"
          className="btn btn--danger btn--sm"
          onClick={() => onDelete(chat.id)}
        >
          Delete
        </button>
        <button type="button" className="icon-btn icon-btn--sm" onClick={() => setMode("view")} aria-label="Cancel delete">
          <CloseIcon size={15} />
        </button>
      </li>
    );
  }

  return (
    <li className={`chat-item ${active ? "is-active" : ""}`}>
      <button
        type="button"
        className="chat-item__main"
        onClick={() => onSelect(chat.id)}
        aria-current={active ? "page" : undefined}
        title={chat.title}
      >
        <ChatIcon size={16} />
        <span className="chat-item__title">{chat.title}</span>
      </button>
      <span className="chat-item__actions">
        <button
          type="button"
          className="icon-btn icon-btn--sm"
          onClick={() => {
            setTitle(chat.title);
            setMode("rename");
          }}
          aria-label={`Rename ${chat.title}`}
        >
          <EditIcon size={15} />
        </button>
        <button
          type="button"
          className="icon-btn icon-btn--sm"
          onClick={() => setMode("confirm-delete")}
          aria-label={`Delete ${chat.title}`}
        >
          <TrashIcon size={15} />
        </button>
      </span>
    </li>
  );
}
