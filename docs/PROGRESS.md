# PromptShield Project Progress

Last updated: 2026-12-17

This tracker records verified project status. Never store passwords, JWTs, or other real credentials here.

## Module status

| Module | Status | Current evidence / remaining work |
|---|---|---|
| 1. Authentication and account management | Implemented; core flows manually verified | Backend connected to PostgreSQL and started locally. Registration, login, authenticated profile access, and logout passed manual checks. The standalone auth frontend production build passed. The current automated tests focus on Modules 5 and 7; the broader security checklist in the root README remains unverified. |
| 2. AI chat interface | Connected to backend; provider flow partially live-tested | Authenticated chat, history, model selection, and backend send calls are wired. The frontend production build passes. The user reported receiving a Gemini reply; independent live verification was unavailable during the 2026-12-17 check because localhost:8080 was not listening. |
| 3. AI model selection and provider management | Provider selection and routing implemented | The UI and backend catalog include Gemini, OpenAI, Claude, Meta Muse Spark, and Grok. Credentials are read from backend environment variables. Each provider still needs a successful live account test. |
| 4. Prompt processing | Server-side sanitization and forwarding implemented | Chat send re-sanitizes prompts on the server, stores the sanitized user message, and passes sanitized text to the selected provider. Automated coverage checks fictional name, PIN, and email placeholders. |
| 5. PII detection engine | Backend v1 implemented; automated and manual checks pass | Authenticated `POST /api/privacy/sanitize` detects API-key-like strings, Luhn-valid cards, SSN-shaped values, labeled PIN/passcodes, emails, supported phone formats, valid IPv4 addresses, and names after supported context phrases. Names are intentionally left unmasked in BALANCED mode. The regex detector does not find every contextual PII value. |
| 6. Risk assessment and privacy settings | Partial UI / mock | Privacy modes and controls exist in the chat UI. No persistent backend privacy-settings API is implemented. |
| 7. Data masking and placeholder management | Backend v1 implemented; automated and manual checks pass | Values are replaced with type-based placeholders. Repeated values reuse the placeholder within a request while each occurrence is counted. The response does not include original detected values. No reversible mapping is stored. |
| 8. Secure communication and encryption | Partial foundation | JWT authentication is implemented. Encrypted PII mappings, production HTTPS configuration, and secure provider-key storage are not implemented. |
| 9. AI provider integration gateway | Implemented; live provider checks are partial | Backend clients route requests to Gemini, OpenAI, Anthropic, Meta, and xAI. Gemini gateway tests pass and the user reported a live response. Anthropic returned HTTP 400 with an insufficient-credit message; OpenAI returned HTTP 429 for quota/rate limiting. Meta and xAI live calls remain unverified. |
| 10. AI response processing | Basic response parsing and persistence implemented | Provider text is extracted and saved as the assistant message. Local restoration of placeholders is not implemented; responses retain placeholders when the model repeats them. |
| 11. Database and conversation management | First version implemented | Conversations and messages are persisted; tests check CRUD operations, message history, and user ownership. Production migrations, retention controls, and account-deletion cleanup remain. |
| 12. Privacy dashboard and monitoring | Not implemented | No backend metrics or dashboard module is present. |

## Verified environment and checks

- Local environment reported: Windows 11, Java 26.0.2, Maven 3.10.3, PostgreSQL 18.7.
- Baseline on 2026-12-14: backend `mvn test` passed 22 tests (10 sanitizer service tests, 7 privacy API tests, and 5 chat integration tests); this predates the current provider changes.
- Latest focused backend run on 2026-12-17: 16 tests passed (10 sanitization unit tests, 2 additional-provider client tests, and 4 Gemini gateway tests); 0 failures, 0 errors, 0 skipped. Backend test compilation also passed after recompiling the updated sources.
- The updated `ChatControllerTest` now covers synthetic name, ATM PIN, and email masking and asserts the provider receives only placeholders. It compiled, but the test run stalled after Spring context startup in this session, so the updated API integration test is not yet recorded as passing.
- API tests are configured with the Spring Security/JWT chain and an isolated H2 database; they do not require a running PostgreSQL instance.
- Backend startup and manual registration, login, profile, logout, and privacy sanitization requests succeeded locally.
- `frontend` auth app `npm run build`: **passed**.
- `promptshield-chat`: `npm run build` **passed** on 2026-12-17. npm reported 4 dependency audit findings (2 moderate, 2 high); they have not been reviewed or changed.
- Live provider notes on 2026-12-17: Anthropic’s direct response identified an insufficient API credit balance. OpenAI returned HTTP 429, whose exact cause (rate limit vs. account/project quota or spend limit) remains unconfirmed. A live localhost API test could not be run because port 8080 was not listening during this check. No real PII was used in automated testing.
- Real local credentials are intentionally omitted from this tracker.

## Next steps

1. Resolve Anthropic API credits and determine the OpenAI 429 cause from OpenAI Platform billing, usage, and limit details.
2. With backend and database running, test the authenticated chat flow against live Gemini, then Meta and Grok, using synthetic PII in STRICT mode.
3. Re-run the updated chat API integration test and the full backend suite; the latest chat-controller run did not complete in this environment.
4. Expand detector coverage and false-positive / false-negative cases; person-name detection remains context-based and regex-limited.
5. Add local placeholder restoration only if desired; keep the current privacy-first behavior as the default.

## Progress notes

- 2026-12-14: Implemented backend Modules 5 and 7 with authenticated `/api/privacy/sanitize`, validated request/response DTOs, STRICT/BALANCED/OFF modes, regex detection, Luhn and IPv4 validation, and per-request placeholder masking. Manual STRICT-mode sanitization passed.
- 2026-12-14: Added 8 service unit tests and 7 API integration tests. API tests use the real Spring Security/JWT chain and an isolated H2 database. Full `mvn test` passed: 15 tests, 0 failures, 0 errors, 0 skipped.
- 2026-12-14: Connected the chat frontend contract to Spring Boot. Added secured model/chat endpoints, PostgreSQL-backed conversations/messages with per-user access checks, and server-side re-sanitization before storage. Backend demo replies state live provider integration is not configured.
- 2026-12-14: Added 5 chat API integration tests and updated frontend backend-mode auth paths/config. Full `mvn test` passed: 20 tests, 0 failures, 0 errors, 0 skipped. `promptshield-chat` production build passed after installing lockfile dependencies.
- 2026-12-14: Expanded person-name context phrases and added labeled PIN/passcode masking in the backend and mock detector. Full `mvn test` passed: 22 tests, 0 failures, 0 errors, 0 skipped. Chat frontend production build passed.
- 2026-12-17: Added the first provider gateway integrations for Gemini, OpenAI, Anthropic Claude, Meta Muse Spark, and xAI Grok, with backend-only environment key configuration and model selection in the chat UI. Added/updated provider client and gateway tests. Focused backend tests passed: 16 tests, 0 failures, 0 errors, 0 skipped; updated backend test sources compiled. The frontend production build passed. User-reported live results: Gemini returned a response; Anthropic requires API credits; OpenAI returned 429. Meta and xAI have not been live-tested. The updated authenticated chat test covers fictional name, PIN, and email masking but did not complete during this session; no live request was possible because localhost:8080 was not listening when checked. Changes remain local and uncommitted.
