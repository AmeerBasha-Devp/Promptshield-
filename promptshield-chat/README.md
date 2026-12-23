# PromptShield integrated chat frontend

This is the canonical React/Vite application for PromptShield. It includes account registration and login, chat history, provider/model selection, privacy settings, sanitized prompt preview, optional review before sending, and a privacy dashboard. The overall architecture and local setup are documented in the repository [README](../README.md); module status and recorded checks are in [docs/PROGRESS.md](../docs/PROGRESS.md).

Latest recorded verification (2026-12-23): this app and the `frontend/` compatibility entrypoint both completed their production builds successfully. The full backend suite also passed 50 tests, including dashboard, authenticated privacy API, and fake-provider chat integration coverage. See the progress tracker for remaining work.

The dashboard is available at `/dashboard` from the sidebar. It loads authenticated, per-user totals and recent request activity from `GET /api/dashboard`. Monitoring records request status, model, privacy mode, detected entity count, timestamps, and generic failure details; it does not store prompt/response content or raw provider error text.

## Run locally

Start PostgreSQL and the Spring Boot backend first. Follow the repository README to configure the required backend environment variables.

```powershell
npm ci
npm run dev
```

Vite serves the app at `http://localhost:5173` and proxies `/api` to `http://localhost:8080` by default.

Copy `.env.example` to `.env.local` to change frontend settings:

- `VITE_USE_MOCK=false` uses the Spring Boot API (default).
- `VITE_USE_MOCK=true` uses the in-browser demo backend with canned replies and no server.
- `VITE_PROXY_TARGET` changes the development API proxy target.
- `VITE_API_BASE_URL` changes the API base path or production API URL.

The mock backend is for UI development; it does not call AI providers or persist data in PostgreSQL.

## Privacy and chat flow

1. While typing, `usePrivacyPreview` debounces calls to authenticated `POST /api/privacy/sanitize` and displays sanitized text, detected types, count, and risk information.
2. When the user sends, the frontend submits the original text to the authenticated PromptShield backend for server-side sanitization. If review is enabled and PII is found, the user can edit the sanitized text before sending.
3. The backend sanitizes again, stores sanitized content, and sends only sanitized content to the selected provider. The frontend preview is a user aid, not the enforcement boundary.
4. If preview sanitization fails, the UI does not continue with sending. The backend is still authoritative and rechecks every submitted prompt.

Privacy modes are `STRICT`, `BALANCED`, and `OFF`. The Java pattern detector now covers common street addresses, contextual locations, labeled dates of birth/passports/bank-account numbers, and uncued common name candidates in STRICT mode. The preview lists each detected category and uses readable labels such as Address, Location, and Date of birth. Detection remains heuristic: it can miss uncommon names and international address formats. Original values are not shown in the public sanitization response. Encrypted temporary mappings are managed by the backend, not this frontend.

## Frontend structure

```text
src/
  App.jsx, main.jsx, config.js
  services/       API client plus auth, chat, and privacy calls
  context/        auth, theme, and chat state
  hooks/          privacy preview and copy behavior
  components/     auth, chat, privacy, common, and layout UI
  pages/          login, registration, and chat pages
  mocks/          browser-only demo backend
  styles/         themes and responsive application styles
```

## Backend API contract

All routes below require `Authorization: Bearer <jwt>` except registration and login.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Register or authenticate |
| POST | `/api/auth/logout` | Revoke the session token |
| GET | `/api/users/me` | Load the signed-in profile |
| GET | `/api/models` | Load backend-configured models |
| GET / POST | `/api/chats` | Load or create chats |
| PATCH / DELETE | `/api/chats/{id}` | Rename or delete chats |
| GET / POST | `/api/chats/{id}/messages` | Load messages or send a prompt |
| POST | `/api/privacy/sanitize` | Sanitize preview and risk assessment |
| GET / PUT | `/api/privacy/settings` | Load or save privacy settings |
| GET | `/api/dashboard` | Load the signed-in user's privacy and request activity metrics |

The send request contains `content`, `reviewedContent` when available, `model`, `privacyMode`, and `reviewed`. Responses contain the persisted `userMessage`, `assistantMessage`, and chat summary. See backend DTOs and the root README for implementation details.

## Security and current limitations

- Provider API keys and provider calls belong to the backend; this frontend has no provider credentials.
- The access token is held in `sessionStorage` by the current client implementation.
- Chat text is rendered as React text rather than injected HTML.
- Provider integrations are implemented in the backend, but live availability depends on valid provider credentials and account quota. See the progress tracker for recorded live-check status.
- Placeholder restoration is not implemented. The dashboard event table has a Flyway migration, and metadata is purged after a configurable 90-day default retention period. The migration has been exercised against a disposable PostgreSQL 18.7 database; the full backend suite still needs a fresh rerun after the retention changes.

Build the frontend with `npm run build`. The compatibility `frontend/` directory starts this same application through its Vite configuration.
