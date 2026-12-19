import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useReducer,
  useRef,
} from "react";
import { chatReducer, initialChatState } from "./chatReducer";
import { chatService } from "../services/chatService";
import { privacyService } from "../services/privacyService";
import { useAuth } from "./AuthContext";
import { savePref } from "../utils/storage";

const ChatContext = createContext(null);

const tempId = () => `tmp-${Date.now()}-${Math.random().toString(16).slice(2)}`;

export function ChatProvider({ children }) {
  const { status, user } = useAuth();
  const [state, dispatch] = useReducer(chatReducer, initialChatState);

  // Latest state for async callbacks (avoids stale closures).
  const stateRef = useRef(state);
  stateRef.current = state;
  const abortRef = useRef(null);

  const fail = useCallback((err) => {
    if (err?.name === "AbortError") return;
    dispatch({ type: "SET_ERROR", error: err?.message || "Something went wrong." });
  }, []);

  /* -------- bootstrap: models + chat history after login -------- */
  useEffect(() => {
    if (status !== "authenticated") {
      dispatch({ type: "RESET" });
      return;
    }
    let cancelled = false;
    (async () => {
      dispatch({ type: "LOADING_CHATS", value: true });
      try {
        const [models, chats, privacySettings] = await Promise.all([
          chatService.listModels(), chatService.listChats(), privacyService.getSettings(),
        ]);
        if (cancelled) return;
        dispatch({ type: "SET_MODELS", models });
        dispatch({ type: "SET_CHATS", chats });
        dispatch({ type: "SET_PRIVACY_SETTINGS", settings: privacySettings });
      } catch (err) {
        if (!cancelled) fail(err);
      } finally {
        if (!cancelled) dispatch({ type: "LOADING_CHATS", value: false });
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [status, user?.id, fail]);

  /* -------- persisted preferences -------- */
  useEffect(() => savePref("ps.model", state.selectedModelId), [state.selectedModelId]);
  useEffect(() => savePref("ps.privacyMode", state.privacyMode), [state.privacyMode]);
  useEffect(() => savePref("ps.reviewBeforeSend", state.reviewBeforeSend), [state.reviewBeforeSend]);

  /* -------- actions -------- */
  const newChat = useCallback(() => {
    dispatch({ type: "SET_ACTIVE", id: null });
  }, []);

  const selectChat = useCallback(
    async (id) => {
      dispatch({ type: "SET_ACTIVE", id });
      if (stateRef.current.messagesByChat[id]) return;
      dispatch({ type: "LOADING_MESSAGES", value: true });
      try {
        const messages = await chatService.getMessages(id);
        dispatch({ type: "SET_MESSAGES", chatId: id, messages });
      } catch (err) {
        fail(err);
      } finally {
        dispatch({ type: "LOADING_MESSAGES", value: false });
      }
    },
    [fail]
  );

  const renameChat = useCallback(
    async (id, title) => {
      const clean = title.trim();
      if (!clean) return;
      try {
        const chat = await chatService.renameChat(id, clean);
        dispatch({ type: "UPSERT_CHAT", chat: { id, title: chat?.title || clean } });
      } catch (err) {
        fail(err);
      }
    },
    [fail]
  );

  const deleteChat = useCallback(
    async (id) => {
      try {
        await chatService.deleteChat(id);
        dispatch({ type: "REMOVE_CHAT", id });
      } catch (err) {
        fail(err);
      }
    },
    [fail]
  );

  /**
   * Shows the masked preview while sending the original only to the backend's
   * authenticated sanitizer. The backend rechecks it before provider access.
   */
  const deliver = useCallback(
    async ({ text, originalContent = text, piiCount, reviewed, retryOf }) => {
      const s = stateRef.current;
      if (s.sendingChatId) return;
      const model = s.selectedModelId;
      const mode = s.privacyMode;
      dispatch({ type: "SET_ERROR", error: null });

      let chatId = s.activeChatId;
      try {
        if (!chatId) {
          const chat = await chatService.createChat({ model });
          chatId = chat.id;
          dispatch({ type: "UPSERT_CHAT", chat });
          dispatch({ type: "SET_MESSAGES", chatId, messages: [] });
          dispatch({ type: "SET_ACTIVE", id: chatId });
        }
      } catch (err) {
        fail(err);
        return;
      }

      const pendingId = retryOf || tempId();
      const pending = {
        id: pendingId,
        role: "user",
        content: text,
        createdAt: new Date().toISOString(),
        status: "sending",
        privacy: { mode, piiCount },
        _reviewed: reviewed,
      };
      if (retryOf) dispatch({ type: "UPDATE_MESSAGE", chatId, id: retryOf, patch: { status: "sending", error: null } });
      else dispatch({ type: "ADD_MESSAGES", chatId, messages: [pending] });

      dispatch({ type: "SET_SENDING", chatId });
      const controller = new AbortController();
      abortRef.current = controller;

      try {
        const res = await chatService.sendMessage(
          chatId,
          { content: originalContent, reviewedContent: text, model, privacyMode: mode, reviewed },
          { signal: controller.signal }
        );
        dispatch({
          type: "REPLACE_MESSAGE",
          chatId,
          id: pendingId,
          with: [res.userMessage, res.assistantMessage],
        });
        if (res.chat) dispatch({ type: "UPSERT_CHAT", chat: res.chat });
        else dispatch({ type: "UPSERT_CHAT", chat: { id: chatId, updatedAt: new Date().toISOString() } });
      } catch (err) {
        const stopped = err?.name === "AbortError";
        dispatch({
          type: "UPDATE_MESSAGE",
          chatId,
          id: pendingId,
          patch: {
            status: "failed",
            error: stopped ? "Stopped before a reply arrived." : err?.message || "Failed to send.",
            _reviewed: reviewed,
          },
        });
      } finally {
        abortRef.current = null;
        dispatch({ type: "SET_SENDING", chatId: null });
      }
    },
    [fail]
  );

  /**
   * Runs the text through the privacy engine and returns the result.
   * Fails closed: if sanitization is unavailable nothing is sent.
   */
  const requestSanitized = useCallback(async (text) => {
    const mode = stateRef.current.privacyMode;
    return privacyService.sanitize({ text, mode });
  }, []);

  const savePrivacySettings = useCallback(async (mode, reviewBeforeSend) => {
    try {
      const settings = await privacyService.updateSettings({ mode, reviewBeforeSend });
      dispatch({ type: "SET_PRIVACY_SETTINGS", settings });
    } catch (err) {
      fail(err);
    }
  }, [fail]);

  const setPrivacyMode = useCallback((mode) => {
    const current = stateRef.current;
    void savePrivacySettings(mode, current.reviewBeforeSend);
  }, [savePrivacySettings]);

  const setReviewBeforeSend = useCallback((value) => {
    const current = stateRef.current;
    void savePrivacySettings(current.privacyMode, value);
  }, [savePrivacySettings]);

  const retryMessage = useCallback(
    async (messageId) => {
      const s = stateRef.current;
      const msg = (s.messagesByChat[s.activeChatId] || []).find((m) => m.id === messageId);
      if (!msg) return;
      // The stored text is already sanitized; send it again as-is.
      await deliver({
        text: msg.content,
        originalContent: msg.content,
        piiCount: msg.privacy?.piiCount || 0,
        reviewed: Boolean(msg._reviewed),
        retryOf: messageId,
      });
    },
    [deliver]
  );

  const stopGenerating = useCallback(() => abortRef.current?.abort(), []);
  const dismissError = useCallback(() => dispatch({ type: "SET_ERROR", error: null }), []);

  const value = useMemo(
    () => ({
      ...state,
      messages: state.activeChatId ? state.messagesByChat[state.activeChatId] || [] : [],
      selectedModel: state.models.find((m) => m.id === state.selectedModelId) || null,
      isSending: Boolean(state.sendingChatId),
      isSendingHere: Boolean(state.sendingChatId) && state.sendingChatId === state.activeChatId,
      protectionEnabled: state.privacyMode !== "OFF",
      newChat,
      selectChat,
      renameChat,
      deleteChat,
      deliver,
      requestSanitized,
      retryMessage,
      stopGenerating,
      dismissError,
      selectModel: (id) => dispatch({ type: "SELECT_MODEL", id }),
      setPrivacyMode,
      setReviewBeforeSend,
    }),
    [state, newChat, selectChat, renameChat, deleteChat, deliver, requestSanitized, retryMessage, stopGenerating, dismissError, setPrivacyMode, setReviewBeforeSend]
  );

  return <ChatContext.Provider value={value}>{children}</ChatContext.Provider>;
}

export function useChat() {
  const ctx = useContext(ChatContext);
  if (!ctx) throw new Error("useChat must be used inside ChatProvider");
  return ctx;
}
