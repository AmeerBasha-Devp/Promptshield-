# PromptShield Project Progress

Last updated: 2026-12-14

This tracker records verified project status. Never store passwords, JWTs, or other real credentials here.

## Module status

| Module | Status | Current evidence / remaining work |
|---|---|---|
| 1. Authentication and account management | Implemented; core flows manually verified | Backend connected to PostgreSQL and started locally. Registration, login, authenticated profile access, and logout passed manual checks. The standalone auth frontend production build passed. The current automated tests focus on Modules 5 and 7; the broader security checklist in the root README remains unverified. |
| 2. AI chat interface | Connected to backend for local demo | Chat UI can use secured Spring Boot model/chat endpoints. Conversations persist in the database with per-user ownership checks. The frontend production build passes. Replies are local demo text; live AI completion is not configured. |
| 3. AI model selection and provider management | Demo catalog implemented | Backend exposes three UI model choices, but they are labels for local demo responses. Provider configuration and live model connections remain unimplemented. |
| 4. Prompt processing | Basic backend flow implemented | Chat send endpoint re-sanitizes content server-side, stores the sanitized message, and returns a local demo reply. No provider orchestration is implemented. |
| 5. PII detection engine | Backend v1 implemented; automated and manual checks pass | Authenticated `POST /api/privacy/sanitize` detects API-key-like strings, Luhn-valid cards, SSN-shaped values, labeled PIN/passcodes, emails, supported phone formats, valid IPv4 addresses, and names after supported context phrases. Names are intentionally left unmasked in BALANCED mode. The regex detector does not find every contextual PII value. |
| 6. Risk assessment and privacy settings | Partial UI / mock | Privacy modes and controls exist in the chat UI. No persistent backend privacy-settings API is implemented. |
| 7. Data masking and placeholder management | Backend v1 implemented; automated and manual checks pass | Values are replaced with type-based placeholders. Repeated values reuse the placeholder within a request while each occurrence is counted. The response does not include original detected values. No reversible mapping is stored. |
| 8. Secure communication and encryption | Partial foundation | JWT authentication is implemented. Encrypted PII mappings, production HTTPS configuration, and secure provider-key storage are not implemented. |
| 9. AI provider integration gateway | Not implemented | No provider calls or backend gateway are present. Mock replies are canned. |
| 10. AI response processing | Not implemented | No real provider response or local placeholder restoration flow is present. |
| 11. Database and conversation management | First version implemented | Conversations and messages are persisted; tests check CRUD operations, message history, and user ownership. Production migrations, retention controls, and account-deletion cleanup remain. |
| 12. Privacy dashboard and monitoring | Not implemented | No backend metrics or dashboard module is present. |

## Verified environment and checks

- Local environment reported: Windows 11, Java 26.0.2, Maven 3.10.3, PostgreSQL 18.7.
- Backend `mvn test`: **BUILD SUCCESS**, 22 tests passed (10 sanitizer service tests, 7 privacy API tests, and 5 chat integration tests); 0 failures, 0 errors, 0 skipped.
- API tests use the actual Spring Security/JWT chain and an isolated H2 database; they do not require a running PostgreSQL instance.
- Backend startup and manual registration, login, profile, logout, and privacy sanitization requests succeeded locally.
- `frontend` auth app `npm run build`: **passed**.
- `promptshield-chat`: dependencies installed from the lockfile and `npm run build` **passed**. npm reported 4 dependency audit findings (2 moderate, 2 high); they have not been reviewed or changed.
- Real local credentials are intentionally omitted from this tracker.

## Next steps

1. Run the chat app with `VITE_USE_MOCK=false` and verify sign-in, conversation history, send, rename, delete, and sign-out in the browser.
2. Expand detector coverage and false-positive / false-negative cases; person-name detection remains context-based and regex-limited.
3. Add automated auth tests for registration, profile authorization, logout/token revocation, validation, and duplicate email handling.
4. Implement live provider integration and response handling before describing these model choices as real AI services.

## Progress notes

- 2026-12-14: Implemented backend Modules 5 and 7 with authenticated `/api/privacy/sanitize`, validated request/response DTOs, STRICT/BALANCED/OFF modes, regex detection, Luhn and IPv4 validation, and per-request placeholder masking. Manual STRICT-mode sanitization passed.
- 2026-12-14: Added 8 service unit tests and 7 API integration tests. API tests use the real Spring Security/JWT chain and an isolated H2 database. Full `mvn test` passed: 15 tests, 0 failures, 0 errors, 0 skipped.
- 2026-12-14: Connected the chat frontend contract to Spring Boot. Added secured model/chat endpoints, PostgreSQL-backed conversations/messages with per-user access checks, and server-side re-sanitization before storage. Backend demo replies state live provider integration is not configured.
- 2026-12-14: Added 5 chat API integration tests and updated frontend backend-mode auth paths/config. Full `mvn test` passed: 20 tests, 0 failures, 0 errors, 0 skipped. `promptshield-chat` production build passed after installing lockfile dependencies.
- 2026-12-14: Expanded person-name context phrases and added labeled PIN/passcode masking in the backend and mock detector. Full `mvn test` passed: 22 tests, 0 failures, 0 errors, 0 skipped. Chat frontend production build passed.
