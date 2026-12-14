# PromptShield – Module 1: Authentication & Account Management

## Project progress

See [docs/PROGRESS.md](docs/PROGRESS.md) for the current module status, completed checks, and next steps. The tracker records verified results without storing passwords, JWTs, or other credentials.

## Run it

### 1. Database
```sql
-- psql -U postgres
CREATE USER promptshield WITH PASSWORD 'change_me';
CREATE DATABASE promptshield OWNER promptshield;
```
Tables are created automatically on first start (`ddl-auto: update`). `database/schema.sql` shows the exact design.

### 2. Backend (Java 17+, Maven)
```bash
export DB_PASSWORD=change_me
export JWT_SECRET=$(openssl rand -base64 32)
cd backend
mvn spring-boot:run          # http://localhost:8080
```
Missing `DB_PASSWORD` or `JWT_SECRET` makes the app refuse to start (intentional).

### 3. Frontend (Node 18+)
```bash
cd frontend
npm install
npm run dev                  # http://localhost:5173
```

## API
| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | /api/auth/register | public | create account, returns JWT |
| POST | /api/auth/login | public | returns JWT |
| POST | /api/auth/logout | Bearer | revokes the token |
| GET | /api/users/me | Bearer | profile |
| PUT | /api/users/me | Bearer | update name |

## curl tests
```bash
curl -i -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Asha Rao","email":"asha@example.com","password":"Strong123"}'
curl -i -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"Strong123"}'
TOKEN=<accessToken>
curl -i localhost:8080/api/users/me -H "Authorization: Bearer $TOKEN"
curl -i -X POST localhost:8080/api/auth/logout -H "Authorization: Bearer $TOKEN"
curl -i localhost:8080/api/users/me -H "Authorization: Bearer $TOKEN"   # now 401
```

## Security test checklist
- [ ] `SELECT password_hash FROM users;` shows `$2a$12$...` hashes only.
- [ ] Duplicate email (also with different capitals) returns 409.
- [ ] Wrong password and unknown email return the identical 401 message.
- [ ] `/api/users/me` with no token, a garbage token, or a token with one character changed returns 401.
- [ ] Token reused after logout returns 401.
- [ ] Register with `"role":"ADMIN"` in the body: still created as USER.
- [ ] Name `<script>alert(1)</script>` is rejected (400).
- [ ] Start backend without `JWT_SECRET`: it fails to start.
- [ ] Grep logs: no passwords or tokens.

## Known limits (future work)
- No login rate limiting / lockout (add Bucket4j or a failed-attempt counter).
- No password change / reset / email verification.
- Token in sessionStorage; production should use an HttpOnly cookie.
- `ddl-auto: update` is for development; use Flyway migrations later.
