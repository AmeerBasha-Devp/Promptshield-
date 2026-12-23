/*
 * In-browser stand-in for the Spring Boot API (VITE_USE_MOCK=true).
 * It mirrors the real contract so the UI can be developed and demoed without
 * the backend. It does NOT call any AI provider: replies are canned.
 * Data is kept in localStorage for the demo only.
 */
import { tokenStore } from "../services/tokenStore";
import { ApiError } from "../services/apiClient";

const DB_KEY = "ps.mock.db";
const sleep = (ms, signal) =>
  new Promise((resolve, reject) => {
    const t = setTimeout(resolve, ms);
    signal?.addEventListener("abort", () => {
      clearTimeout(t);
      reject(new DOMException("Aborted", "AbortError"));
    });
  });

const uid = () =>
  globalThis.crypto?.randomUUID?.() || `id-${Date.now()}-${Math.random().toString(16).slice(2)}`;

function loadDb() {
  try {
    const raw = localStorage.getItem(DB_KEY);
    if (raw) return JSON.parse(raw);
  } catch {
    /* fall through to seed */
  }
  const db = {
    users: [
      { id: "u1", name: "Demo User", email: "demo@promptshield.dev", password: "Demo@1234" },
    ],
      privacySettings: {},
    chats: {},
    messages: {},
  };
  saveDb(db);
  return db;
}

function saveDb(db) {
  try {
    localStorage.setItem(DB_KEY, JSON.stringify(db));
  } catch {
    /* ignore quota errors in demo mode */
  }
}

function currentUserId() {
  const token = tokenStore.getAccess();
  if (!token || !token.startsWith("mock.")) throw new ApiError("Unauthorized", 401);
  return token.slice(5);
}

const publicUser = ({ id, name, email }) => ({ id, name, email });

/* ---------------------------- Auth ---------------------------- */

export async function login({ email, password }) {
  await sleep(500);
  const db = loadDb();
  const user = db.users.find((u) => u.email.toLowerCase() === email.toLowerCase());
  if (!user || user.password !== password) throw new ApiError("Invalid email or password.", 401);
  return { accessToken: `mock.${user.id}`, user: publicUser(user) };
}

export async function register({ name, email, password }) {
  await sleep(600);
  const db = loadDb();
  if (db.users.some((u) => u.email.toLowerCase() === email.toLowerCase())) {
    throw new ApiError("An account with this email already exists.", 409);
  }
  const user = { id: uid(), name, email, password };
  db.users.push(user);
  saveDb(db);
  return { accessToken: `mock.${user.id}`, user: publicUser(user) };
}

export async function me() {
  const id = currentUserId();
  const user = loadDb().users.find((u) => u.id === id);
  if (!user) throw new ApiError("Unauthorized", 401);
  return publicUser(user);
}

/* ---------------------------- Models ---------------------------- */

export async function listModels() {
  await sleep(150);
  currentUserId();
  return [
    { id: "gemini-3.8-flash", name: "Gemini 3.8 Flash", provider: "Google", description: "Google Gemini" },
    { id: "gpt-6.3-astra", name: "GPT", provider: "OpenAI", description: "OpenAI model" },
    { id: "claude-sonnet-5", name: "Claude Sonnet 5", provider: "Anthropic", description: "Anthropic Claude" },
    { id: "muse-spark-1.3", name: "Muse Spark", provider: "Meta", description: "Meta Model API" },
    { id: "grok-4.6", name: "Grok 4.6", provider: "xAI", description: "xAI Grok" },
  ];
}

/* ---------------------------- Privacy ---------------------------- */

function luhn(num) {
  const digits = num.replace(/\D/g, "");
  if (digits.length < 13 || digits.length > 19) return false;
  let sum = 0;
  let alt = false;
  for (let i = digits.length - 1; i >= 0; i--) {
    let n = Number(digits[i]);
    if (alt) {
      n *= 2;
      if (n > 9) n -= 9;
    }
    sum += n;
    alt = !alt;
  }
  return sum % 10 === 0;
}

// Order matters: more specific patterns first so they are not partly consumed.
const RULES = [
  { type: "API_KEY", re: /\b(?:AKIA[0-9A-Z]{16}|(?:sk|pk|api|key|token)[-_][A-Za-z0-9_-]{16,})\b/g, strict: false },
  { type: "CARD", re: /\b(?:\d[ -]?){13,19}\b/g, strict: false, validate: luhn },
  { type: "SSN", re: /\b\d{3}-\d{2}-\d{4}\b/g, strict: false },
  { type: "PASSPORT", re: /\b((?:passport|travel document)\s*(?:number|no\.?|#)?\s*(?:is|:|=)?\s*)([A-Z0-9]{6,12})\b/gi, strict: false, group: 2 },
  { type: "BANK_ACCOUNT", re: /\b((?:bank account|account)\s*(?:number|no\.?|#)\s*(?:is|:|=)?\s*)([0-9][0-9 -]{5,22}[0-9])\b/gi, strict: false, group: 2 },
  {
    type: "PIN",
    re: /\b((?:(?:my|atm|debit|credit)\s+)*(?:pin|passcode|security code)\b\s*(?:(?:is|:|=)\s*)?)(\d{4,8})\b/gi,
    strict: false,
    group: 2,
  },
  { type: "DATE_OF_BIRTH", re: /\b((?:date of birth|birth date|dob)\s*(?:is|:|=)?\s*)((?:\d{1,2}[/-]\d{1,2}[/-](?:19|20)\d{2})|(?:(?:19|20)\d{2}-\d{2}-\d{2})|(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?\s+\d{1,2},?\s+(?:19|20)\d{2}))\b/gi, strict: false, group: 2 },
  { type: "EMAIL", re: /\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b/g, strict: false },
  { type: "ADDRESS", re: /\b\d{1,6}[A-Z]?(?:-\d{1,6})?\s+(?:[\p{L}\p{N}.'’#-]+\s+){0,5}(?:street|st\.?|road|rd\.?|avenue|ave\.?|boulevard|blvd\.?|lane|ln\.?|drive|dr\.?|court|ct\.?|highway|hwy\.?|parkway|pkwy\.?|place|pl\.?|terrace|trail|way)\b(?:\s*,?\s*(?:apt\.?|apartment|unit|suite|ste\.?)\s*#?[\p{L}\p{N}-]+)?/giu, strict: false },
  { type: "PHONE", re: /(?<![\w.])(?:\+91[\s-]?)?[6-9]\d{4}[\s-]?\d{5}(?!\w)/g, strict: false },
  {
    type: "PHONE",
    re: /(?<![\w.])(?:\+?1[\s.-]?)?(?:\(\d{3}\)|\d{3})[\s.-]?\d{3}[\s.-]?\d{4}(?!\w)/g,
    strict: false,
  },
  { type: "IP_ADDRESS", re: /\b(?:\d{1,3}\.){3}\d{1,3}\b/g, strict: true },
  {
    type: "PERSON",
    re: /\b((?:my\s+(?:full\s+)?name\s+is|my\s+name's|i\s+am\s+called|i\s+am|i'm)\s+)([\p{Lu}][\p{L}'’-]*(?:\s+[\p{Lu}][\p{L}'’-]*){0,2})/giu,
    strict: true,
    group: 2,
  },
  { type: "LOCATION", re: /\b((?:i\s+(?:live|stay)\s+in|(?:live|stay|reside)s?\s+in|my\s+(?:home|address)\s+is|located\s+in|based\s+in)\s+)([\p{Lu}][\p{L}'’-]*(?:\s+[\p{Lu}][\p{L}'’-]*){0,3}(?:,\s*[A-Z]{2})?(?:\s+\d{5}(?:-\d{4})?)?)/giu, strict: true, group: 2 },
  { type: "PERSON", re: /\b[\p{Lu}][\p{Ll}]{1,}(?:['’\-][\p{L}]+)?\s+[\p{Lu}][\p{Ll}]{1,}(?:['’\-][\p{L}]+)?(?:\s+[\p{Lu}][\p{Ll}]{1,}(?:['’\-][\p{L}]+)?)?\b/gu, strict: true, candidate: isLikelyPerson },
];

const COMMON_GIVEN_NAMES = new Set("aaron abdul adam adrian aisha alex alexander alice ali amir ameer amy andrew anna anthony aria arjun asha ava ben benjamin brandon brian carlos charles chloe chris christopher daniel david diego elena ella emily emma ethan fatima george grace hannah henry ishaan jack james jasmine jennifer john jose julia karen kavya kevin lara leo liam linda luis maria mark maya mia michelle mohammed muhammad nina noah olivia omar oscar priya rajesh raj robert sarah sofia sophia sara sam sanjay thomas william yuki zara zoe".split(" "));
const NON_PERSON_PHRASES = new Set(["new york", "los angeles", "san francisco", "united states", "united kingdom", "white house", "spring boot", "prompt shield", "google gemini", "monday morning", "good morning", "dear sir", "dear madam"]);
function isLikelyPerson(value) {
  const normalized = value.toLocaleLowerCase().replace(/\s+/g, " ").trim();
  const parts = normalized.split(" ");
  return parts.length >= 2 && parts.length <= 3 &&
    !NON_PERSON_PHRASES.has(normalized) && COMMON_GIVEN_NAMES.has(parts[0].replace(/[^\p{L}]/gu, ""));
}

export function detectPii(text, mode) {
  let out = text;
  const detections = [];
  const seen = new Map(); // "TYPE|value" -> placeholder
  const counters = {};

  const placeholderFor = (type, value) => {
    const key = `${type}|${value.toLowerCase()}`;
    if (!seen.has(key)) {
      counters[type] = (counters[type] || 0) + 1;
      seen.set(key, `[${type}_${counters[type]}]`);
    }
    return seen.get(key);
  };

  for (const rule of RULES) {
    const scanMode = mode === "OFF" ? "STRICT" : mode;
    if (scanMode === "BALANCED" && rule.strict) continue;
    out = out.replace(rule.re, (...args) => {
      const match = args[0];
      if (rule.group) {
        const prefix = args[1];
        const value = args[rule.group];
        const ph = placeholderFor(rule.type, value);
        detections.push({ type: rule.type, placeholder: ph });
        return prefix + ph;
      }
      if (rule.validate && !rule.validate(match)) return match;
      if (rule.candidate && !rule.candidate(match)) return match;
      const ph = placeholderFor(rule.type, match);
      detections.push({ type: rule.type, placeholder: ph });
      return ph;
    });
  }

  const weights = { API_KEY: 45, CARD: 40, SSN: 40, PIN: 35, BANK_ACCOUNT: 40, PASSPORT: 35, DATE_OF_BIRTH: 25, ADDRESS: 25, LOCATION: 15, EMAIL: 20, PHONE: 15, IP_ADDRESS: 10, PERSON: 10 };
  const score = Math.min(100, detections.reduce((sum, item) => sum + (weights[item.type] || 5), 0));
  const level = score === 0 ? "NONE" : score < 25 ? "LOW" : score < 50 ? "MODERATE" : score < 75 ? "HIGH" : "CRITICAL";
  const recommendation = {
    NONE: "No supported sensitive values were detected.",
    LOW: "Review the detected value and keep privacy protection enabled.",
    MODERATE: "Review the prompt and confirm sensitive values are masked before sending.",
    HIGH: "High risk: use Strict mode and review the sanitized prompt before sending.",
    CRITICAL: "Critical risk: remove unnecessary sensitive data and use Strict mode before sending.",
  }[level];
  return { sanitizedText: mode === "OFF" ? text : out, piiCount: detections.length, detections,
    riskAssessment: { score, level, recommendation } };
}

export async function sanitize({ text, mode }) {
  await sleep(120);
  currentUserId();
  return detectPii(text, mode);
}

export async function getPrivacySettings() {
  await sleep(80);
  const userId = currentUserId();
  const db = loadDb();
  db.privacySettings ||= {};
  const settings = db.privacySettings[userId] || { mode: "STRICT", reviewBeforeSend: true };
  db.privacySettings[userId] = settings;
  saveDb(db);
  return settings;
}

export async function updatePrivacySettings(settings) {
  await sleep(80);
  const userId = currentUserId();
  if (!["STRICT", "BALANCED", "OFF"].includes(settings.mode) || typeof settings.reviewBeforeSend !== "boolean") {
    throw new ApiError("Invalid privacy settings.", 400);
  }
  const db = loadDb();
  db.privacySettings ||= {};
  db.privacySettings[userId] = { mode: settings.mode, reviewBeforeSend: settings.reviewBeforeSend };
  saveDb(db);
  return db.privacySettings[userId];
}

export async function getDashboard() {
  await sleep(100);
  const userId = currentUserId();
  const db = loadDb();
  const privacySettings = db.privacySettings?.[userId] || { mode: "STRICT", reviewBeforeSend: true };
  const chats = db.chats[userId] || [];
  const requests = [];
  const usage = new Map();
  let detectedEntities = 0;

  for (const chat of chats) {
    const messages = db.messages[chat.id] || [];
    for (let i = 0; i < messages.length; i += 1) {
      if (messages[i].role !== "assistant") continue;
      const userMessage = messages[i - 1];
      const modelId = messages[i].model || chat.model || "unknown";
      const piiCount = userMessage?.privacy?.piiCount || 0;
      detectedEntities += piiCount;
      usage.set(modelId, (usage.get(modelId) || 0) + 1);
      requests.push({
        createdAt: messages[i].createdAt,
        modelId,
        provider: modelId.split("-")[0],
        privacyMode: userMessage?.privacy?.mode || privacySettings.mode,
        piiCount,
        status: "COMPLETED",
        errorCode: null,
        errorSummary: null,
      });
    }
  }

  requests.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  return {
    totalRequests: requests.length,
    completedRequests: requests.length,
    failedRequests: 0,
    processingRequests: 0,
    conversations: chats.length,
    detectedEntities,
    privacyMode: privacySettings.mode,
    reviewBeforeSend: privacySettings.reviewBeforeSend,
    providerUsage: [...usage.entries()].map(([modelId, count]) => ({ modelId, provider: modelId.split("-")[0], requests: count })),
    recentRequests: requests.slice(0, 10),
  };
}

/* ---------------------------- Chats ---------------------------- */

const byRecent = (a, b) => new Date(b.updatedAt) - new Date(a.updatedAt);

export async function listChats() {
  await sleep(200);
  const uidv = currentUserId();
  const db = loadDb();
  return [...(db.chats[uidv] || [])].sort(byRecent);
}

export async function createChat({ title, model }) {
  await sleep(150);
  const userId = currentUserId();
  const db = loadDb();
  const chat = { id: uid(), title: title || "New chat", model, updatedAt: new Date().toISOString() };
  db.chats[userId] = [chat, ...(db.chats[userId] || [])];
  db.messages[chat.id] = [];
  saveDb(db);
  return chat;
}

export async function renameChat(id, title) {
  await sleep(100);
  const userId = currentUserId();
  const db = loadDb();
  const chat = (db.chats[userId] || []).find((c) => c.id === id);
  if (!chat) throw new ApiError("Chat not found.", 404);
  chat.title = title;
  saveDb(db);
  return chat;
}

export async function deleteChat(id) {
  await sleep(150);
  const userId = currentUserId();
  const db = loadDb();
  db.chats[userId] = (db.chats[userId] || []).filter((c) => c.id !== id);
  delete db.messages[id];
  saveDb(db);
  return null;
}

export async function getMessages(id) {
  await sleep(200);
  currentUserId();
  return loadDb().messages[id] || [];
}

function cannedReply(sanitizedText, model) {
  const lower = sanitizedText.toLowerCase();
  const placeholders = [...new Set(sanitizedText.match(/\[[A-Z_]+_\d+\]/g) || [])];
  const note = placeholders.length
    ? `\n\nI noticed placeholders such as ${placeholders.slice(0, 4).join(", ")} in your message. Those are the protected values PromptShield swapped in, so I never saw the originals.`
    : "";

  if (/(code|function|react|javascript|python|sql)/.test(lower)) {
    return (
      `Here is a small example to get you started:\n\n` +
      "```javascript\nfunction maskEmail(email) {\n  const [user, domain] = email.split(\"@\");\n  return user[0] + \"***@\" + domain;\n}\n```\n\n" +
      `Let me know if you want it adapted to your stack.${note}`
    );
  }
  return (
    `This is a demo reply from the mock backend (${model}). With Spring Boot connected, ` +
    `your prompt would be forwarded to the selected AI provider and the real answer shown here.\n\n` +
    `What I received:\n\n> ${sanitizedText.slice(0, 280)}${sanitizedText.length > 280 ? "..." : ""}${note}`
  );
}

export async function sendMessage(chatId, { content, model, privacyMode }, { signal } = {}) {
  const userId = currentUserId();
  await sleep(250, signal);

  // Server-side sanitization is authoritative, even if the client already did it.
  const result = privacyMode === "OFF" ? { sanitizedText: content, piiCount: 0 } : detectPii(content, privacyMode);

  await sleep(900 + Math.random() * 900, signal);

  const db = loadDb();
  const chat = (db.chats[userId] || []).find((c) => c.id === chatId);
  if (!chat) throw new ApiError("Chat not found.", 404);

  const now = new Date().toISOString();
  const userMessage = {
    id: uid(),
    role: "user",
    content: result.sanitizedText,
    createdAt: now,
    privacy: { mode: privacyMode, piiCount: result.piiCount },
  };
  const assistantMessage = {
    id: uid(),
    role: "assistant",
    content: cannedReply(result.sanitizedText, model),
    createdAt: new Date().toISOString(),
    model,
  };

  db.messages[chatId] = [...(db.messages[chatId] || []), userMessage, assistantMessage];
  if (chat.title === "New chat") chat.title = result.sanitizedText.slice(0, 42) || "New chat";
  chat.updatedAt = now;
  chat.model = model;
  saveDb(db);

  return { userMessage, assistantMessage, chat };
}
