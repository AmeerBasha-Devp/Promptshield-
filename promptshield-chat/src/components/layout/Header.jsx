import { useChat } from "../../context/ChatContext";
import ModelSelect from "../chat/ModelSelect";
import { MenuIcon } from "../common/Icons";
import PrivacyMenu from "../privacy/PrivacyMenu";

export default function Header({ onOpenSidebar, titleOverride, showChatControls = true }) {
  const { chats, activeChatId } = useChat();
  const title = titleOverride || chats.find((c) => c.id === activeChatId)?.title || "New chat";

  return (
    <header className="topbar">
      <button type="button" className="icon-btn topbar__menu" onClick={onOpenSidebar} aria-label="Open sidebar">
        <MenuIcon />
      </button>
      <h1 className="topbar__title" title={title}>
        {title}
      </h1>
      {showChatControls && <div className="topbar__controls">
        <ModelSelect />
        <PrivacyMenu />
      </div>}
    </header>
  );
}
