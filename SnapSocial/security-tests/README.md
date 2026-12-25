# Security test plan

Run automated checks in CI and add dynamic testing before release.

- Authentication: missing, expired, malformed, wrong-audience and revoked tokens.
- Authorization: user A cannot enumerate/read/write user B's conversations, messages, stories or media.
- E2EE: ciphertext-only server persistence; altered ciphertext fails authentication; replay and duplicate client IDs are rejected.
- Media: private bucket; guessed object IDs fail; expired and cross-user signed URLs fail.
- Abuse: rate limits for login, friend requests, messages, upload intents and reports.
- Data leakage: scan logs, push payloads, analytics and crash reports for tokens, plaintext and signed URLs.
- Mobile: Android backup disabled for key material; exported components reviewed; cleartext traffic disabled; secrets absent from APK.
- Supply chain: dependency review, lockfile audit, secret scanning and SBOM.

No security test is considered passed until it runs against the deployed configuration and its evidence is retained.
