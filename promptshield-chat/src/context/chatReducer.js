import { DEFAULT_PRIVACY_MODE } from "../config";
import { loadPref } from "../utils/storage";

export const initialChatState = {
  models: [],
  selectedModelId: loadPref("ps.model", null),

  chats: [],
  activeChatId: null, // null = unsaved "new chat" draft
  messagesByChat: {}, // chatId -> Message[]
  loadingChats: false,
  loadingMessages: false,

  sendingChatId: null, // chat with a request in flight
  error: null,

  privacyMode: loadPref("ps.privacyMode", DEFAULT_PRIVACY_MODE),
  reviewBeforeSend: loadPref("ps.reviewBeforeSend", true),
};

const sortChats = (chats) =>
  [...chats].sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt));

export function chatReducer(state, action) {
  switch (action.type) {
    case "RESET":
      return { ...initialChatState, selectedModelId: state.selectedModelId, privacyMode: state.privacyMode, reviewBeforeSend: state.reviewBeforeSend };

    case "SET_MODELS": {
      const models = action.models;
      const stillValid = models.some((m) => m.id === state.selectedModelId);
      return { ...state, models, selectedModelId: stillValid ? state.selectedModelId : models[0]?.id ?? null };
    }
    case "SELECT_MODEL":
      return { ...state, selectedModelId: action.id };

    case "LOADING_CHATS":
      return { ...state, loadingChats: action.value };
    case "SET_CHATS":
      return { ...state, chats: sortChats(action.chats) };
    case "UPSERT_CHAT": {
      const exists = state.chats.some((c) => c.id === action.chat.id);
      const chats = exists
        ? state.chats.map((c) => (c.id === action.chat.id ? { ...c, ...action.chat } : c))
        : [action.chat, ...state.chats];
      return { ...state, chats: sortChats(chats) };
    }
    case "REMOVE_CHAT": {
      const { [action.id]: _removed, ...rest } = state.messagesByChat;
      return {
        ...state,
        chats: state.chats.filter((c) => c.id !== action.id),
        messagesByChat: rest,
        activeChatId: state.activeChatId === action.id ? null : state.activeChatId,
      };
    }

    case "SET_ACTIVE":
      return { ...state, activeChatId: action.id, error: null };
    case "LOADING_MESSAGES":
      return { ...state, loadingMessages: action.value };
    case "SET_MESSAGES":
      return { ...state, messagesByChat: { ...state.messagesByChat, [action.chatId]: action.messages } };
    case "ADD_MESSAGES":
      return {
        ...state,
        messagesByChat: {
          ...state.messagesByChat,
          [action.chatId]: [...(state.messagesByChat[action.chatId] || []), ...action.messages],
        },
      };
    case "UPDATE_MESSAGE":
      return {
        ...state,
        messagesByChat: {
          ...state.messagesByChat,
          [action.chatId]: (state.messagesByChat[action.chatId] || []).map((m) =>
            m.id === action.id ? { ...m, ...action.patch } : m
          ),
        },
      };
    case "REPLACE_MESSAGE":
      return {
        ...state,
        messagesByChat: {
          ...state.messagesByChat,
          [action.chatId]: (state.messagesByChat[action.chatId] || []).flatMap((m) =>
            m.id === action.id ? action.with : [m]
          ),
        },
      };

    case "SET_SENDING":
      return { ...state, sendingChatId: action.chatId };
    case "SET_ERROR":
      return { ...state, error: action.error };

    case "SET_PRIVACY_MODE":
      return { ...state, privacyMode: action.mode };
    case "SET_REVIEW":
      return { ...state, reviewBeforeSend: action.value };
    case "SET_PRIVACY_SETTINGS":
      return { ...state, privacyMode: action.settings.mode, reviewBeforeSend: action.settings.reviewBeforeSend };

    default:
      return state;
  }
}
