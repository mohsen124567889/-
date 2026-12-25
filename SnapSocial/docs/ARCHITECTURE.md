# Architecture Decision Record

## Selected topology
- Android app: Kotlin + Jetpack Compose.
- Identity: Firebase Authentication with email/password and verified email.
- API: Cloudflare Workers; every private route validates Firebase ID tokens (issuer, audience, signature, expiry).
- Database: managed PostgreSQL accessed only from Workers through Cloudflare Hyperdrive. The mobile app never connects directly.
- Media: private R2 bucket; client-side encryption before upload; short-lived scoped upload/download authorization.
- Push: Firebase Cloud Messaging with opaque event IDs only; never message bodies, attachment contents or decryption keys.
- Realtime: authenticated WebSocket or Durable Objects for presence and delivery events.
- Calls: WebRTC with short-lived server-issued signaling authorization; TURN credentials are ephemeral.

## E2EE design constraints
- Do not implement cryptographic primitives manually.
- Do not store plaintext message bodies or private media keys on the server.
- Use an independently reviewed protocol/library with a documented Android integration and audited key lifecycle. Evaluate Signal Protocol for 1:1 sessions and MLS for groups before choosing the production implementation.
- Device identity keys and private prekeys are generated on device and protected with Android Keystore where supported.
- Key backup/recovery is opt-in and must be end-to-end encrypted with a user-controlled recovery secret.
- Multi-device enrollment requires explicit device verification and key transparency/auditable device list.
- Server stores ciphertext, routing metadata and minimal delivery state only.
- Message expiry is a retention policy, not a guarantee against screenshots or external recording.

## Trust boundaries
1. Android device and local encrypted storage.
2. Cloudflare edge/API.
3. PostgreSQL metadata store.
4. Private R2 object store.
5. Firebase identity and push services.
6. Other users' devices.

## Data minimization
Collect only fields needed for account, delivery, safety and legal obligations. Do not log credentials, ID tokens, message plaintext, media contents, encryption keys or full signed URLs.
