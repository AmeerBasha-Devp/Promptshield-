# Module 8: Secure communication and encryption

## Local setup

Run this in the same PowerShell window used to start the backend. It creates a random 256-bit AES key without printing it:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:PII_ENCRYPTION_KEY = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Keep the environment variable stable while mappings need to be decrypted. If the key is lost or rotated, outstanding mappings cannot be decrypted; they expire after 30 minutes by default. Do not put real keys in `.env.example`, source control, chat, or logs. For repeat runs, configure the secret through a private VS Code launch configuration or your operating system's user environment, then restart the terminal and backend.

`PII_MAPPING_TTL` accepts an ISO-8601 duration (default `PT30M`); `PII_MAPPING_CLEANUP_INTERVAL` defaults to `PT5M`. Chat deletion removes the chat's mappings immediately. There is no endpoint that returns original values; the decrypt operation is internal service functionality for future response restoration.

The encrypted table can be added to an existing PostgreSQL database with the DDL in `database/schema.sql`. Hibernate's local development mode (`ddl-auto: update`) creates it automatically. Production uses `ddl-auto: validate` and therefore requires the schema to be applied first.

## HTTPS

- Local development remains HTTP on port 8080.
- For direct TLS, provide a private PKCS#12 keystore outside the repo and set `TLS_KEYSTORE_PATH`, `TLS_KEYSTORE_PASSWORD`, and `TLS_KEY_ALIAS`, then run with Spring profile `tls` (HTTPS on port 8443).
- For deployment, terminate HTTPS at Nginx and run the backend with profile `prod`. A starter site is in `deploy/nginx/promptshield.conf.example`; build `promptshield-chat` and publish its `dist` directory at `/var/www/promptshield`. Set `CORS_ORIGINS` to the exact HTTPS frontend origin, keep backend port 8080 private, configure Nginx to overwrite forwarded headers, and use PostgreSQL TLS (`sslmode=verify-full`) in `DB_URL`.
- HSTS is returned on HTTPS requests. The application does not ship certificates or API credentials.

### Ubuntu host with a real domain

1. Create DNS A/AAAA records for the domain pointing to the deployment server. Allow inbound TCP ports 80 and 443 in the server firewall and cloud firewall.
2. Build the UI (`npm ci; npm run build` from `promptshield-chat`) and copy `dist/` to `/var/www/promptshield/`. Install Nginx and publish the example site config after replacing `promptshield.example.com` with the real domain. Run `sudo nginx -t` and reload Nginx.
3. Install Certbot using the [official Certbot Nginx instructions](https://certbot.eff.org/instructions?os=snap&ws=nginx), then request and install the public certificate with `sudo certbot --nginx -d your-real-domain.example`. Certbot validates domain control and configures Nginx for HTTPS.
4. Test renewal with `sudo certbot renew --dry-run`, then visit `https://your-real-domain.example` and verify the browser reports a valid certificate.

Do not request a certificate for the example hostname. Certificate issuance and a real TLS handshake cannot be completed from this project workspace: they require a domain under your control, DNS pointing to the deployed host, and that host accessible on port 80/443.

## What is protected

Original prompt text reaches the authenticated PromptShield backend only so it can be sanitized. The backend stores the sanitized user message and sends only that sanitized text to the selected provider. For unchanged reviewed prompts, the placeholder-to-original map is stored separately using AES-256-GCM with a fresh random IV; owner, conversation, message, and expiration are authenticated as associated data. The public API never returns this map. Edited prompts are sanitized again and do not retain a potentially ambiguous original mapping.

Provider API keys continue to be read from backend environment variables. Production should inject them from a deployment secret manager. Do not use frontend environment variables for provider credentials.
