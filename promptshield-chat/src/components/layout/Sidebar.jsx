import { useMemo } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { useChat } from "../../context/ChatContext";
import { useTheme } from "../../context/ThemeContext";
import { groupChatsByDate } from "../../utils/format";
import { CloseIcon, LogoutIcon, MoonIcon, PlusIcon, SunIcon } from "../common/Icons";
import Spinner from "../common/Spinner";
import Brand from "./Brand";
import ChatListItem from "./ChatListItem";

export default function Sidebar({ open, onClose }) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();
  const { chats, activeChatId, loadingChats, newChat, selectChat, renameChat, deleteChat } = useChat();

  const groups = useMemo(() => groupChatsByDate(chats), [chats]);
  const initials = (user?.name || user?.email || "?")
    .split(/\s+/)
    .map((p) => p[0])
    .slice(0, 2)
    .join("")
    .toUpperCase();

  const pick = (fn) => (...args) => {
    fn(...args);
    onClose(); // collapse the drawer on mobile
  };

  return (
    <>
      <div className={`scrim ${open ? "is-visible" : ""}`} onClick={onClose} aria-hidden="true" />
      <aside className={`sidebar ${open ? "is-open" : ""}`} aria-label="Sidebar">
        <div className="sidebar__top">
          <Brand />
          <button type="button" className="icon-btn sidebar__close" onClick={onClose} aria-label="Close sidebar">
            <CloseIcon />
          </button>
        </div>

        <button type="button" className="btn btn--primary btn--block" onClick={pick(() => { newChat(); navigate("/"); })}>
          <PlusIcon size={16} />
          New chat
        </button>
        <NavLink to="/dashboard" className={({ isActive }) =>
          `sidebar__dashboard-link${isActive ? " is-active" : ""}`
        } onClick={onClose}>
          Privacy dashboard
        </NavLink>

        <nav className="sidebar__history" aria-label="Conversation history">
          {loadingChats && (
            <div className="sidebar__state">
              <Spinner size={16} label="Loading history" /> Loading history…
            </div>
          )}
          {!loadingChats && chats.length === 0 && (
            <p className="sidebar__state">No conversations yet. Start a new chat to begin.</p>
          )}
          {groups.map((g) => (
            <section key={g.label} className="history-group">
              <h2 className="history-group__label">{g.label}</h2>
              <ul>
                {g.items.map((c) => (
                  <ChatListItem
                    key={c.id}
                    chat={c}
                    active={c.id === activeChatId}
                    onSelect={pick(selectChat)}
                    onRename={renameChat}
                    onDelete={deleteChat}
                  />
                ))}
              </ul>
            </section>
          ))}
        </nav>

        <div className="sidebar__footer">
          <div className="user">
            <span className="user__avatar" aria-hidden="true">
              {initials}
            </span>
            <span className="user__text">
              <span className="user__name">{user?.name}</span>
              <span className="user__email">{user?.email}</span>
            </span>
          </div>
          <button
            type="button"
            className="icon-btn"
            onClick={toggleTheme}
            aria-label={theme === "dark" ? "Switch to light mode" : "Switch to dark mode"}
          >
            {theme === "dark" ? <SunIcon /> : <MoonIcon />}
          </button>
          <button type="button" className="icon-btn" onClick={logout} aria-label="Sign out">
            <LogoutIcon />
          </button>
        </div>
      </aside>
    </>
  );
}
