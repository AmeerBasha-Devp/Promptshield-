# PromptShield Chat (Module 2)

React chat interface for PromptShield. In backend mode, the browser only talks to Spring Boot.
No AI provider key, SDK or URL exists in this codebase. The backend currently stores sanitized
messages and returns a clearly labeled local demo reply; live AI provider calls are not configured.

## Run

```bash
npm install
cp .env.example .env.local
npm run dev            # http://localhost:5173
```

- `VITE_USE_MOCK=false` (default in `.env.example`): use Spring Boot and PostgreSQL.
- `VITE_USE_MOCK=true`: use the in-browser mock backend, no server needed.
  Sign in with `demo@promptshield.dev` / `Demo@1234`. Replies are canned.
- `VITE_USE_MOCK=false`: real Spring Boot. Vite proxies `/api` to `VITE_PROXY_TARGET` (default `http://localhost:8080`).

## Folder structure

```
src/
  main.jsx, App.jsx, config.js
  services/            API service layer
    apiClient.js         fetch wrapper: JWT header, clears expired sessions, ApiError
    tokenStore.js        token persistence (sessionStorage)
    authService.js       login / register / me / logout
    chatService.js       models, chats, messages, send
    privacyService.js    sanitize (backend privacy engine)
  mocks/mockBackend.js  demo backend mirroring the contract (toggle with VITE_USE_MOCK)
  context/             state management (Context + useReducer)
    AuthContext.jsx      user + session status
    ThemeContext.jsx     light/dark
    chatReducer.js       chat state shape and transitions
    ChatContext.jsx      actions: send, retry, stop, select, rename, delete, privacy prefs
  hooks/               usePrivacyPreview (debounced, abortable), useCopy
  components/
    common/              Icons, Modal (focus trap), CopyButton, Spinner
    layout/              Sidebar, ChatListItem, Header, Brand
    chat/                ChatWindow, MessageList, MessageBubble, MessageContent,
                         MessageInput, TypingIndicator, EmptyState, ModelSelect
    privacy/             PrivacyMenu, SanitizedPreview, ReviewModal
    auth/                AuthForm, RouteGuards
  pages/                 LoginPage, RegisterPage, ChatPage
  styles/index.css       design tokens, light/dark themes, responsive rules
```

## How the privacy flow works

1. While typing, `usePrivacyPreview` calls `POST /api/privacy/sanitize` (debounced) and shows
   the PII count, the types found, and the sanitized text.
2. On send, the prompt is sanitized again (never trusting a stale preview).
3. If "Review before sending" is on and PII was found, `ReviewModal` shows original vs sanitized.
   The sanitized text is editable; edits are re-sanitized before sending.
4. Only the sanitized text is sent to `POST /api/chats/{id}/messages`. The transcript shows what was sent.
5. Fail closed: if the sanitize call fails, nothing is sent.
6. Spring Boot must sanitize again server-side. The client check is for UX, not enforcement.

## Spring Boot contract

All routes except `/api/auth/login` and `/api/auth/register` need `Authorization: Bearer <jwt>`.

| Method | Path | Body | Response |
|---|---|---|---|
| POST | `/api/auth/login` | `{email, password}` | `{accessToken, refreshToken?, user:{id,name,email}}` |
| POST | `/api/auth/register` | `{name, email, password}` | same as login |
| GET | `/api/users/me` | | `{id,name,email}` |
| POST | `/api/auth/logout` | | 204 |
| GET | `/api/models` | | `[{id,name,provider,description?}]` |
| GET | `/api/chats` | | `[{id,title,updatedAt}]` |
| POST | `/api/chats` | `{title?, model}` | `{id,title,updatedAt}` |
| PATCH | `/api/chats/{id}` | `{title}` | `{id,title,updatedAt}` |
| DELETE | `/api/chats/{id}` | | 204 |
| GET | `/api/chats/{id}/messages` | | `[Message]` |
| POST | `/api/chats/{id}/messages` | `{content, model, privacyMode, reviewed}` | `{userMessage, assistantMessage, chat?}` |
| POST | `/api/privacy/sanitize` | `{text, mode}` | `{sanitizedText, piiCount, detections:[{type,placeholder}]}` |

`Message = {id, role:"user"|"assistant", content, createdAt, model?, privacy?:{mode, piiCount}}`
`mode` / `privacyMode` is one of `STRICT`, `BALANCED`, `OFF`. Errors: JSON `{message}` with a proper status.

The listed model choices are labels for the local demo response at this stage. Provider integrations,
refresh tokens, and real AI completions are not implemented. The development backend uses PostgreSQL
for account and conversation storage; Hibernate creates the new chat tables in development mode.

### Spring Boot notes

Using the Vite proxy in dev needs no CORS config. For a separate production origin:

```java
@Bean
CorsConfigurationSource corsConfigurationSource() {
  var c = new CorsConfiguration();
  c.setAllowedOrigins(List.of("https://app.promptshield.example.com"));
  c.setAllowedMethods(List.of("GET","POST","PATCH","DELETE","OPTIONS"));
  c.setAllowedHeaders(List.of("Authorization","Content-Type"));
  c.setAllowCredentials(true);   // required if authentication later uses httpOnly cookies
  var s = new UrlBasedCorsConfigurationSource();
  s.registerCorsConfiguration("/api/**", c);
  return s;
}
```

Controller shape for the send endpoint (provider call stays server-side):

```java
@PostMapping("/api/chats/{id}/messages")
SendResult send(@PathVariable UUID id, @Valid @RequestBody SendRequest req, Principal user) {
  var clean = privacyService.sanitize(req.content(), req.privacyMode());   // authoritative
  var userMsg = chatService.saveUserMessage(id, user, clean);
  var reply = aiGateway.complete(req.model(), chatService.history(id), clean.text()); // provider call
  var aiMsg = chatService.saveAssistantMessage(id, reply, req.model());
  return new SendResult(userMsg, aiMsg, chatService.touch(id));
}
```

## Notes

- Tokens live in `sessionStorage`. For stronger protection, have Spring Boot set the refresh
  token as an httpOnly, Secure, SameSite cookie; the client already sends `credentials: "include"`.
- Message text is rendered as React text (never `dangerouslySetInnerHTML`), so model output cannot inject markup.
- Accessibility: labelled controls, `role="log"` transcript, focus-trapped modal, visible focus rings,
  skip link, reduced-motion support.
