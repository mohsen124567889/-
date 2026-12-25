# Snap Social

Native Android social app foundation. This repository path is independent from the legacy SnapTik prototype.

## Product decisions
- Android native: Kotlin + Jetpack Compose.
- Email sign-in: Firebase Authentication (to be connected after the Firebase project is provisioned).
- Private messaging: end-to-end encryption; no plaintext message bodies on the API or database.
- API edge: Cloudflare Workers.
- Relational data: PostgreSQL through Cloudflare Hyperdrive.
- Media: private Cloudflare R2 objects; encrypted on-device before upload.
- Push: Firebase Cloud Messaging; push payloads contain no message text or private media URLs.

## Modules
- `app/`: Android application.
- `backend/worker/`: Cloudflare Worker API.
- `backend/db/migrations/`: PostgreSQL schema migrations.
- `docs/`: architecture, threat model, release gates.
- `security-tests/`: security test plan and automation entry points.

## Local Android build
```bash
cd SnapSocial
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

## Worker
```bash
cd backend/worker
npm ci
npm test
npx wrangler dev
```

## Important
This is a foundation milestone, not a production-ready social network. Authentication provider configuration, audited E2EE implementation, media upload signing, PostgreSQL provisioning, calls, stories and abuse-prevention workflows must be completed and tested before launch. Never commit service credentials, signing keys, Firebase Admin keys, R2 secrets or production connection strings.
