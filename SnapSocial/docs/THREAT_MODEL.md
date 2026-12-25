# Initial Threat Model

## Assets
Account credentials and sessions; device identity keys; message ciphertext; media ciphertext; friend graph; private stories; profile data; recovery material; push tokens.

## Threat actors
Unauthenticated internet users, abusive authenticated users, compromised devices, malicious clients, credential-stuffing operators, storage URL guessers and compromised third-party dependencies.

## Primary risks and controls
- Broken object-level authorization: authorize every conversation, story and media operation server-side against the authenticated UID and membership.
- Token theft/replay: short-lived access tokens, secure device storage, revocation and session inventory.
- Credential stuffing: provider protections, rate limits, abuse detection and MFA/passkeys roadmap.
- IDOR/media exposure: private buckets, opaque object IDs, scoped expiring URLs, ownership checks.
- Plaintext leakage: E2EE before network transmission; redact application and infrastructure logs.
- Malicious uploads: size/type allowlists, content validation, malware scanning where feasible, quotas and safe rendering.
- Dependency compromise: lockfiles, automated dependency review, SBOM and vulnerability scanning.
- API abuse: per-user/IP quotas, schema validation, pagination limits and anti-automation controls.
- Lost device: remote session revocation; encrypted local database; Android Keystore-backed keys.

## Release blockers
Any critical/high exploitable finding, cross-account data access, plaintext private content on server, public private-media object, exposed production secret, or failed account deletion/export workflow blocks release.
