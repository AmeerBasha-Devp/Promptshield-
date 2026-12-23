# PromptShield

PromptShield is a privacy-aware, multi-provider AI chat application. Users chat through a React interface; a Spring Boot backend authenticates requests, sanitizes prompts, routes sanitized text to configured AI providers, and stores conversations in PostgreSQL.

## Current project status

Modules 1–12 have working first-version foundations, with tracked gaps in provider validation, placeholder restoration, production lifecycle policy, and deployment. The latest backend suite passed **59 tests with 0 failures, errors, or skips**, including auth role/hash/safe-log checks, the client role-override test, and the expanded detector corpus. Flyway migration and retention tests also passed, with the migration verified on PostgreSQL 18.7. See [docs/PROGRESS.md](docs/PROGRESS.md) for current evidence and remaining work.

The architecture document in `docs/PROJECT_ARCHITECTURE.md` describes the broader proposed design. Some parts, including a separate Python/Presidio service, are plans rather than current implementation.

## Repository layout

- `backend/` — Java 17+ Spring Boot REST API, security, privacy engine, persistence, and provider gateway.
- `promptshield-chat/` — canonical integrated React/Vite application for registration, login, chat, and privacy controls.
- `frontend/` — compatibility Vite entrypoint that serves `promptshield-chat/`; it is not a separate current product UI.
- `database/schema.sql` — PostgreSQL schema reference.
- `deploy/` — example Nginx reverse-proxy configuration.
- `docs/` — architecture proposal, progress tracker, and security/deployment notes.

## Local development

### 1. Start PostgreSQL

Create a database and user, for example:

```sql
CREATE USER promptshield WITH PASSWORD 'change_me';
CREATE DATABASE promptshield OWNER promptshield;
```

The development profile uses Hibernate `ddl-auto: update`. Production is configured to validate the schema and run Flyway. For a new production database, apply the complete base schema in `database/schema.sql` first; Flyway then records and applies versioned updates, including the dashboard event table migration. Existing databases with the schema already installed are baselined at version 0, and the dashboard migration is safe to apply when that table already exists.

Dashboard request event metadata is retained for 90 days by default and purged daily at 03:15 UTC. Configure `MONITORING_RETENTION_DAYS` (minimum 1) and `MONITORING_RETENTION_CRON` in the backend environment to change the window or schedule. The policy applies to completed, failed, and stale processing events. It does not affect chat messages or encrypted PII mappings.

### 2. Configure and start the backend

Use Java 17 or newer and Maven. Set these variables in the same terminal or IDE run configuration. Do not commit real secrets.

```powershell
$env:DB_PASSWORD = 'change_me'
$env:JWT_SECRET = '<base64-encoded secret of at least 32 bytes>'
$env:PII_ENCRYPTION_KEY = '<base64-encoded 32-byte AES key>'
```

Provider keys are optional until you use that provider. Set them only in the backend environment: `GEMINI_API_KEY`, `OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `MODEL_API_KEY` (Meta), and `XAI_API_KEY`. Model IDs can be overridden with the corresponding `*_MODEL` variables in `backend/.env.example`.

```powershell
cd backend
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. `DB_PASSWORD` and `JWT_SECRET` must be set. The encryption key is needed for storing reversible placeholder mappings.

### 3. Start the integrated frontend

```powershell
cd promptshield-chat
npm ci
npm run dev
```

Open `http://localhost:5173`. The default frontend configuration uses the Spring Boot API through Vite's `/api` proxy. Set `VITE_USE_MOCK=true` in `promptshield-chat/.env.local` to use the browser-only demo backend and canned replies. `frontend/` is a compatibility entrypoint to the same integrated application; it can select another port if 5173 is already taken.

## End-to-end request flow

1. The user registers or logs in; the backend returns a JWT. Protected requests use `Authorization: Bearer <token>`.
2. The frontend loads models, chats, and saved privacy settings.
3. During typing, the frontend requests a sanitized preview. The review UI can show detected types and let the user edit the sanitized text.
4. On send, the browser sends the original prompt to the authenticated PromptShield backend for authoritative sanitization, along with the reviewed text when applicable. The backend sanitizes again and stores the sanitized user message.
5. The backend sends only sanitized text to the selected provider client. Provider credentials remain on the backend.
6. The assistant response is stored and returned to the chat. Eligible placeholder mappings are stored separately with AES-256-GCM encryption and expire by default after 30 minutes; chat deletion removes its mappings.

The sanitizer is currently Java regex/pattern based. It covers selected API-key-like values, Luhn-valid card numbers, SSN-shaped values, labeled PIN/passcodes, labeled passport/bank-account numbers and birth dates, email, supported phone formats, street-address patterns, contextual locations, valid IPv4 addresses, and common name candidates with or without an introduction phrase. Uncued name detection uses a common-given-name lexicon to reduce false positives. This is broader heuristic coverage, not comprehensive PII detection: uncommon names, international address formats, and other contextual values can still be missed. STRICT, BALANCED, and OFF modes affect sanitization behavior.

## Main API routes

All routes below require a Bearer JWT except registration and login.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Create an account or sign in |
| POST | `/api/auth/logout` | Revoke the current token |
| GET / PUT | `/api/users/me` | Read or update the profile |
| GET | `/api/models` | List configured provider models |
| GET / POST | `/api/chats` | List or create conversations |
| PATCH / DELETE | `/api/chats/{id}` | Rename or delete a conversation |
| GET / POST | `/api/chats/{id}/messages` | Read history or send a message |
| POST | `/api/privacy/sanitize` | Preview sanitization and risk |
| GET / PUT | `/api/privacy/settings` | Read or save privacy preferences |
| GET | `/api/dashboard` | Read the authenticated user's privacy and request activity dashboard |

## Checks

Backend tests are run from `backend/` with `mvn test`. Frontend production builds are run from `promptshield-chat/` with `npm run build`; the compatibility frontend can also be built from `frontend/`. The latest recorded results and their dates are in [docs/PROGRESS.md](docs/PROGRESS.md); those historical results do not guarantee current live provider availability.

Latest recorded checks (2026-12-23): the full backend suite passed **59 tests, 0 failures, 0 errors, 0 skipped** after the latest Module 1, Module 5, and Module 12 changes. Both `promptshield-chat` and `frontend` completed `npm run build` successfully. Flyway migration `20261223.01` was exercised on disposable PostgreSQL 18.7. See the progress tracker for remaining live provider, production deployment, and broader detector evaluation work.

## Deployment

Deployment notes and the Nginx example are in `docs/MODULE-8-SECURITY.md` and `deploy/nginx/promptshield.conf.example`. Production needs a real domain, TLS certificate, secret injection, exact CORS origin, and PostgreSQL TLS configuration. A live production TLS setup is not included in this repository.
