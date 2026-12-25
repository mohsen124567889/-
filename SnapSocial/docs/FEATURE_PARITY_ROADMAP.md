# Snap Social — Feature Parity Roadmap

This roadmap describes an independently branded social camera and messaging app inspired by common Snapchat workflows. It is not affiliated with Snap Inc. and does not copy Snapchat branding, proprietary assets, or private APIs.

## Product principles
- Native Android experience (Kotlin, Jetpack Compose), camera-first navigation.
- Real account, friend, media, chat, and notification services; no fake demo data presented as live.
- Privacy by default, explicit permissions, user-controlled location sharing, reporting and blocking.
- End-to-end encryption only after integrating and reviewing a maintained, audited protocol implementation. Do not label messages encrypted until verified.
- Ship in gated milestones; every release must pass build, automated tests, device tests, and security review.

## Feature map

### 1. Camera and capture
- Rear/front camera preview, photo capture, press-and-hold video recording.
- Flash, camera switch, zoom, timer, focus/exposure controls.
- Gallery import with Android Photo Picker; media preview, crop, rotate, draw, text, stickers.
- Permission-denied and camera-unavailable states; lifecycle-safe camera release.
- Lens/AR effects are a separate integration milestone; do not simulate them with static buttons.

### 2. Friends and identity
- Email sign-up/sign-in, email verification, password reset, session management.
- Username/profile, avatar, friend requests, contacts discovery only with explicit consent.
- Add by username/QR/link, accept/ignore, remove, block, report.
- Friendship profile and favorites/best-friend controls.

### 3. Chat and Snaps
- One-to-one and group conversations, text, photo/video Snaps, voice notes, reactions.
- Delivery/read states, typing/presence, reply, edit/delete where supported, pin and search.
- Per-message expiry and conversation retention settings, screenshot notice where OS permits.
- Media upload/download authorization; private encrypted media storage.
- Push notifications must not expose message content.

### 4. Stories and discovery
- Friend Stories with ordered media, view progress, expiry and audience controls.
- Public Stories and creator subscriptions only with moderation/reporting and abuse controls.
- Spotlight-style vertical feed, likes/favorites, creator profile and upload review.
- Content safety, rate limits, moderation queue and appeals before public launch.

### 5. Map and location
- Optional location sharing, granular friend audience, timed sharing and Ghost Mode.
- No background location collection by default.
- Clear consent and Android runtime permission flows; location is never required for chat.

### 6. Calls
- Voice/video calls, incoming-call notifications, mute/speaker/camera controls.
- WebRTC signaling, short-lived TURN credentials, reconnect and network transition handling.
- Group calling only after one-to-one calls are stable and load-tested.

### 7. Memories and profile
- Private media archive, albums, search, save/export and story creation.
- Profile settings, privacy controls, blocked users, data export and account deletion.

### 8. Backend and security
- Firebase Authentication for email identity; backend validates ID tokens.
- Cloudflare Workers as the only public API edge; PostgreSQL via Hyperdrive.
- Private R2 media with short-lived scoped authorization; client-side encryption where supported.
- FCM for opaque event notifications; Durable Objects/WebSockets for realtime state.
- Android Keystore for device keys; reviewed cryptographic libraries only.
- Abuse prevention: throttling, spam controls, report handling, audit logs with minimized metadata.

## Release gates
- No mock backend or fake successful states.
- Unit, integration, and UI tests for each shipped flow.
- Test on physical Android devices, including the target Black Shark device.
- Validate privacy permissions, data deletion, auth/session expiry, upload authorization, and encryption claims.
- Resolve all critical/high security findings before production.
- Keep signing keys and production secrets out of Git and CI logs.

## Current milestone status
The current branch is a buildable Android foundation only. Camera capture, account flows, friends, messaging, Stories, Map, calls, Memories, and production E2EE are not implemented yet. Passing the current APK build is not evidence that those product features work.
