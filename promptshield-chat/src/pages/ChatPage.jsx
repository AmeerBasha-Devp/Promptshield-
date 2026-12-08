import { useState } from "react";
import ChatWindow from "../components/chat/ChatWindow";
import Header from "../components/layout/Header";
import Sidebar from "../components/layout/Sidebar";
import { ChatProvider } from "../context/ChatContext";

export default function ChatPage() {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  return (
    <ChatProvider>
      <div className="app-shell">
        <a href="#prompt-input" className="skip-link">
          Skip to message box
        </a>
        <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />
        <main className="main">
          <Header onOpenSidebar={() => setSidebarOpen(true)} />
          <ChatWindow />
        </main>
      </div>
    </ChatProvider>
  );
}
