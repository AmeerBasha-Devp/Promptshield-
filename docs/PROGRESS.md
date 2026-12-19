# PromptShield Project Progress

Last updated: 2026-12-19

This tracker records verified project status. Never store passwords, JWTs, or other real credentials here.

## Module status

| Module | Status | Current evidence / remaining work |
|---|---|---|
| 1. Authentication and account management | Implemented; core flows manually verified | Backend connected to PostgreSQL and started locally. Registration, login, authenticated profile access, and logout passed manual checks. The standalone auth frontend production build passed. The current automated tests focus on Modules 5 and 7; the broader security checklist in the root README remains unverified. |
| 2. AI chat interface | Connected to backend; provider flow partially live-tested | Authenticated chat, history, model selection, and backend send calls are wired. The frontend production build passes. The user reported receiving a Gemini reply; independent live verification was unavailable during the 2026-12-17 check because localhost:8080 was not listening. |
| 3. AI model selection and provider management | Provider selection and routing implemented | The UI and backend catalog include Gemini, OpenAI, Claude, Meta Muse Spark, and Grok. Credentials are read from backend environment variables. Each provider still needs a successful live account test. |
| 4. Prompt processing | Server-side sanitization and forwarding implemented | Chat send re-sanitizes prompts on the server, stores the sanitized user message, and passes sanitized text to the selected provider. Automated coverage checks fictional name, PIN, and email placeholders. |
| 5. PII detection engine | Backend v1 implemented; automated and manual checks pass | Authenticated `POST /api/privacy/sanitize` detects API-key-like strings, Luhn-valid cards, SSN-shaped values, labeled PIN/passcodes, emails, supported phone formats, valid IPv4 addresses, and names after supported context phrases. Names are intentionally left unmasked in BALANCED mode. The regex detector does not find every contextual PII value. |
| 6. Risk assessment and privacy settings | Implemented locally; unit and API tests pass | Authenticated `GET/PUT /api/privacy/settings` persists each user's mode and review-before-send preference with STRICT/true defaults. Sanitization responses return a 0–100 risk score, severity, and recommendation; OFF mode leaves content unchanged while reporting detected risk. UI loads and saves settings through the backend and displays risk. Focused settings/risk/sanitization unit tests and all 10 privacy API tests passed on 2026-12-19. |
| 7. Data masking and placeholder management | Backend v1 implemented; automated and manual checks pass | Values are replaced with type-based placeholders. Repeated values reuse the placeholder within a request while each occurrence is counted. The public sanitize response omits original values. Module 8 stores the temporary reversible map separately as encrypted data. |
| 8. Secure communication and encryption | Implemented locally; automated checks added | Chat PII placeholder maps are encrypted at rest with AES-256-GCM, bound to owner/chat/message/expiry, expire after 30 minutes, and are purged every 5 minutes or when a chat is deleted. UI sends original text only to the authenticated PromptShield backend for server-side masking; provider and transcript receive sanitized text. JWT remains required, HSTS is emitted on HTTPS, CORS allows required methods, and Nginx reverse-proxy configuration is prepared. A focused encrypted-mapping chat API integration test passed on 2026-12-19. Public certificate issuance and live TLS verification await a real domain and deployment server. |
| 9. AI provider integration gateway | Implemented; live provider checks are partial | Backend clients route requests to Gemini, OpenAI, Anthropic, Meta, and xAI. Gemini gateway tests pass and the user reported a live response. Anthropic returned HTTP 400 with an insufficient-credit message; OpenAI returned HTTP 429 for quota/rate limiting. Meta and xAI live calls remain unverified. |
| 10. AI response processing | Basic response parsing and persistence implemented | Provider text is extracted and saved as the assistant message. Local restoration of placeholders is not implemented; responses retain placeholders when the model repeats them. |
| 11. Database and conversation management | First version implemented | Conversations and messages are persisted; tests check CRUD operations, message history, and user ownership. Production migrations, retention controls, and account-deletion cleanup remain. |
| 12. Privacy dashboard and monitoring | Not implemented | No backend metrics or dashboard module is present. |

## Verified environment and checks

- Local environment reported: Windows 11, Java 26.0.2, Maven 3.10.3, PostgreSQL 18.7.
- Baseline on 2026-12-14: backend `mvn test` passed 22 tests (10 sanitizer service tests, 7 privacy API tests, and 5 chat integration tests); this predates the current provider changes.
- Latest focused backend run on 2026-12-17: 16 tests passed (10 sanitization unit tests, 2 additional-provider client tests, and 4 Gemini gateway tests); 0 failures, 0 errors, 0 skipped. Backend test compilation also passed after recompiling the updated sources.
- Full backend `mvn test` passed when run by the user on 2026-12-19: 32 tests, 0 failures, 0 errors, 0 skipped. This includes authenticated privacy API tests and chat encrypted-mapping integration coverage.
- API tests are configured with the Spring Security/JWT chain and an isolated H2 database; they do not require a running PostgreSQL instance.
- Backend startup and manual registration, login, profile, logout, and privacy sanitization requests succeeded locally.
- `frontend` auth app `npm run build`: **passed**.
- `promptshield-chat`: `npm run build` **passed** on 2026-12-17. npm reported 4 dependency audit findings (2 moderate, 2 high); they have not been reviewed or changed.
- On 2026-12-19, `promptshield-chat` and the standalone `frontend` production builds both passed. Focused backend tests passed 20 tests (11 sanitization, 2 additional provider, 4 Gemini, and 3 encryption tests), 0 failures/errors/skips. The user's subsequent full backend suite passed 32 tests, 0 failures/errors/skips.
- Module 6 development check on 2026-12-19: backend `test-compile` passed; 16 focused unit tests passed (3 risk assessment, 11 sanitization, 2 settings service), 0 failures/errors/skips; chat UI production build passed. User then ran `PrivacyControllerTest`: 10 tests passed, 0 failures/errors/skips, including authenticated settings persistence and validation.
- Live provider notes on 2026-12-17: Anthropic’s direct response identified an insufficient API credit balance. OpenAI returned HTTP 429, whose exact cause (rate limit vs. account/project quota or spend limit) remains unconfirmed. A live localhost API test could not be run because port 8080 was not listening during this check. No real PII was used in automated testing.
- Real local credentials are intentionally omitted from this tracker.

## Next steps

1. Resolve Anthropic API credits and determine the OpenAI 429 cause from OpenAI Platform billing, usage, and limit details.
2. With backend and database running, test the authenticated chat flow against live Gemini, then Meta and Grok, using synthetic PII in STRICT mode.
3. Re-run the updated chat API integration test and the full backend suite; the latest chat-controller run did not complete in this environment.
4. Expand detector coverage and false-positive / false-negative cases; person-name detection remains context-based and regex-limited.
5. Add local placeholder restoration only if desired; keep the current privacy-first behavior as the default.

## Progress notes

- 2026-12-19: Implemented Module 8 foundations: authenticated backend handling of original prompt for sanitization, encrypted ephemeral placeholder mappings (AES-256-GCM, 32-byte Base64 key, 30-minute default TTL), scheduled expiration cleanup and chat deletion cleanup, HSTS, CORS PATCH support, and production/direct TLS configuration. Focused crypto/sanitization tests passed; the user then ran the encrypted-mapping chat API integration test (1 passed) and full backend suite (32 passed, 0 failures/errors/skips). Both frontend builds passed.
- 2026-12-19: Implemented Module 6 persistent backend privacy settings and risk assessment, connected them to the chat UI, and verified 16 focused unit tests plus 10 privacy API tests. Project review still confirms Module 10 placeholder restoration and Module 12 monitoring/dashboard are absent. Production HTTPS requires real certificate/proxy setup and was not runtime-tested. Added same-host Nginx reverse-proxy example and Certbot deployment guide; trusted certificate issuance awaits a real domain and deployment server.
- 2026-12-19: Added a same-host Nginx reverse-proxy example and deployment guide for Certbot/Let's Encrypt; production backend profile binds to localhost. No trusted certificate was created because a real domain, DNS, and public deployment host are required.

- 2026-12-14: Implemented backend Modules 5 and 7 with authenticated `/api/privacy/sanitize`, validated request/response DTOs, STRICT/BALANCED/OFF modes, regex detection, Luhn and IPv4 validation, and per-request placeholder masking. Manual STRICT-mode sanitization passed.
- 2026-12-14: Added 8 service unit tests and 7 API integration tests. API tests use the real Spring Security/JWT chain and an isolated H2 database. Full `mvn test` passed: 15 tests, 0 failures, 0 errors, 0 skipped.
- 2026-12-14: Connected the chat frontend contract to Spring Boot. Added secured model/chat endpoints, PostgreSQL-backed conversations/messages with per-user access checks, and server-side re-sanitization before storage. Backend demo replies state live provider integration is not configured.
- 2026-12-14: Added 5 chat API integration tests and updated frontend backend-mode auth paths/config. Full `mvn test` passed: 20 tests, 0 failures, 0 errors, 0 skipped. `promptshield-chat` production build passed after installing lockfile dependencies.
- 2026-12-14: Expanded person-name context phrases and added labeled PIN/passcode masking in the backend and mock detector. Full `mvn test` passed: 22 tests, 0 failures, 0 errors, 0 skipped. Chat frontend production build passed.
- 2026-12-17: Added the first provider gateway integrations for Gemini, OpenAI, Anthropic Claude, Meta Muse Spark, and xAI Grok, with backend-only environment key configuration and model selection in the chat UI. Added/updated provider client and gateway tests. Focused backend tests passed: 16 tests, 0 failures, 0 errors, 0 skipped; updated backend test sources compiled. The frontend production build passed. User-reported live results: Gemini returned a response; Anthropic requires API credits; OpenAI returned 429. Meta and xAI have not been live-tested. The updated authenticated chat test covers fictional name, PIN, and email masking but did not complete during this session; no live request was possible because localhost:8080 was not listening when checked. Changes remain local and uncommitted.
