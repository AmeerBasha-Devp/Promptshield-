export function formatTime(iso) {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
}

const startOfDay = (d) => new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();

/** Group chats into Today / Yesterday / Previous 7 days / Older, newest first. */
export function groupChatsByDate(chats) {
  const now = new Date();
  const today = startOfDay(now);
  const DAY = 86400000;
  const groups = [
    { label: "Today", items: [] },
    { label: "Yesterday", items: [] },
    { label: "Previous 7 days", items: [] },
    { label: "Older", items: [] },
  ];
  const sorted = [...chats].sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt));
  for (const chat of sorted) {
    const t = startOfDay(new Date(chat.updatedAt));
    if (t >= today) groups[0].items.push(chat);
    else if (t >= today - DAY) groups[1].items.push(chat);
    else if (t >= today - 7 * DAY) groups[2].items.push(chat);
    else groups[3].items.push(chat);
  }
  return groups.filter((g) => g.items.length > 0);
}

/** Split text into plain and ```fenced code``` segments. */
export function parseBlocks(text) {
  const blocks = [];
  const re = /```(\w+)?\n?([\s\S]*?)```/g;
  let last = 0;
  let m;
  while ((m = re.exec(text)) !== null) {
    if (m.index > last) blocks.push({ type: "text", value: text.slice(last, m.index) });
    blocks.push({ type: "code", lang: m[1] || "", value: m[2].replace(/\n$/, "") });
    last = re.lastIndex;
  }
  if (last < text.length) blocks.push({ type: "text", value: text.slice(last) });
  return blocks;
}

export const PII_LABELS = {
  EMAIL: "Email",
  PHONE: "Phone",
  SSN: "SSN",
  CARD: "Card number",
  API_KEY: "API key",
  IP_ADDRESS: "IP address",
  PERSON: "Name",
  ADDRESS: "Address",
  DATE_OF_BIRTH: "Date of birth",
  LOCATION: "Location",
  PASSPORT: "Passport number",
  BANK_ACCOUNT: "Bank account",
};

export const piiLabel = (type) => PII_LABELS[type] || type.replace(/_/g, " ").toLowerCase();
