# PromptShield Project Progress

Last updated: 2026-12-14

This tracker records verified project status. Never store passwords, JWTs, or other real credentials here.

## Module status

| Module | Status | Current evidence / remaining work |
|---|---|---|
| 1. Authentication and account management | Implemented; core flows manually verified | Backend connected to PostgreSQL and started locally. Registration, login, authenticated profile access, and logout passed manual checks. The standalone auth frontend production build passed. The current automated tests focus on Modules 5 and 7; the broader security checklist in the root README remains unverified. |
| 2. AI chat interface | UI implemented; mock mode only | Separate React chat app has chat, model selection, and privacy preview UI plus a local mock backend. It is not integrated with backend chat APIs. Its production build was blocked because Vite was unavailable in that app's local environment. |
| 3. AI model selection and provider management | Planned / partial UI | Mock model choices exist. No backend model endpoint or live provider configuration is implemented. |
| 4. Prompt processing | Not implemented in backend | No chat prompt endpoint or orchestration flow exists. |
| 5. PII detection engine | Backend v1 implemented; automated and manual checks pass | Authenticated `POST /api/privacy/sanitize` detects API-key-like strings, Luhn-valid cards, SSN-shaped values, emails, supported phone formats, valid IPv4 addresses, and names introduced by limited phrases. A local STRICT-mode call detected a sample name, email, card, and phone. Eight service tests and API tests pass. The regex detector does not find every contextual PII value. |
| 6. Risk assessment and privacy settings | Partial UI / mock | Privacy modes and controls exist in the chat UI. No persistent backend privacy-settings API is implemented. |
| 7. Data masking and placeholder management | Backend v1 implemented; automated and manual checks pass | Values are replaced with type-based placeholders. Repeated values reuse the placeholder within a request while each occurrence is counted. The response does not include original detected values. No reversible mapping is stored. |
| 8. Secure communication and encryption | Partial foundation | JWT authentication is implemented. Encrypted PII mappings, production HTTPS configuration, and secure provider-key storage are not implemented. |
| 9. AI provider integration gateway | Not implemented | No provider calls or backend gateway are present. Mock replies are canned. |
| 10. AI response processing | Not implemented | No real provider response or local placeholder restoration flow is present. |
| 11. Database and conversation management | Partial | PostgreSQL persists authentication data. Chat/conversation entities and APIs are not implemented. |
| 12. Privacy dashboard and monitoring | Not implemented | No backend metrics or dashboard module is present. |

## Verified environment and checks

- Local environment reported: Windows 11, Java 26.0.2, Maven 3.10.3, PostgreSQL 18.7.
- Backend `mvn test`: **BUILD SUCCESS**, 15 tests passed (8 sanitizer service tests and 7 API integration tests); 0 failures, 0 errors, 0 skipped.
- API tests use the actual Spring Security/JWT chain and an isolated H2 database; they do not require a running PostgreSQL instance.
- Backend startup and manual registration, login, profile, logout, and privacy sanitization requests succeeded locally.
- `frontend` auth app `npm run build`: **passed**.
- `promptshield-chat` `npm run build`: blocked because its local Vite executable was unavailable. Install its dependencies in that folder before retrying.
- Real local credentials are intentionally omitted from this tracker.

## Next steps

1. Expand detector coverage and false-positive / false-negative cases; the current person-name patterns only recognize a few context phrases.
2. Add automated auth tests for registration, profile authorization, logout/token revocation, validation, and duplicate email handling.
3. Install chat app dependencies and build `promptshield-chat`; implement backend chat APIs before connecting it to production services.
4. Add provider integrations only after server-side sanitization remains authoritative in the chat send flow.

## Progress notes

- 2026-12-14: Implemented backend Modules 5 and 7 with authenticated `/api/privacy/sanitize`, validated request/response DTOs, STRICT/BALANCED/OFF modes, regex detection, Luhn and IPv4 validation, and per-request placeholder masking. Manual STRICT-mode sanitization passed.
- 2026-12-14: Added 8 service unit tests and 7 API integration tests. API tests use the real Spring Security/JWT chain and an isolated H2 database. Full `mvn test` passed: 15 tests, 0 failures, 0 errors, 0 skipped.
