# Snap Social — Product Specification & Delivery Checklist

This document is the canonical, cumulative scope for Snap Social. New requirements are additions; do not remove previously approved features unless the product owner explicitly asks.

## Product principles
- Native Android application; polished Snapchat-inspired experience, original Snap Social identity.
- Email/password registration and verified email.
- Arabic RTL and English, with extensible localization.
- Firebase Authentication and Firestore; secure media storage; independent backend for privileged services.
- Real working controls only. Do not present simulated screens or pretend a service is live.
- E2EE for private conversations, designed and reviewed as a protocol before being advertised as enabled.
- Every release preserves completed features and adds the latest approved changes.
- APK delivery only after successful CI build, tests, and artifact verification.

## Feature requirements

### 1. Camera & home
- Launch directly into camera.
- Photo and video capture; front/rear cameras; rear flash and screen-based front illumination where supported.
- Capture timer; AR filters/lenses; face effects/beauty where technically supported.
- Text, stickers, drawing overlays; save photos/videos to Memories and device gallery.
- Camera controls must report unsupported hardware capabilities clearly.

### 2. Chat
- One-to-one and group conversations; text, photo, video, voice messages, stickers and GIFs.
- Reply to a specific message, emoji reactions, delete, pin conversations, read state.
- Configurable disappearing messages.
- E2EE with authenticated key exchange, forward secrecy, device/session handling, and security tests before production enablement.

### 3. Stories
- Photo/video stories, private story, friends stories and public stories.
- Audience controls, view list/count, replies, save to Memories.

### 4. Calls
- Voice, video and group calls.
- Camera and microphone controls, camera switching, picture-in-picture/floating minimized call.
- Signaling and media transport must be implemented and tested; UI alone is not completion.

### 5. Snap Map
- Friend location only with explicit consent; live sharing with duration and revocation.
- Ghost Mode, place discovery, public map posts.
- Minimize location retention and expose clear privacy controls.

### 6. Profile
- Avatar, username, Snapcode, friends/followers counts, saved stories, Memories, privacy settings.

### 7. Friends
- Add/search users, contacts matching with consent, suggestions, requests accept/reject, block/remove.

### 8. Memories
- Save photos/videos, albums, date search, repost, import from device.

### 9. Spotlight
- Short videos, likes, comments, sharing, creator follows, discovery feed.

### 10. AI
- Conversational assistant, questions, AI image generation, help/suggestions, in-chat assistant integration.
- Clearly disclose AI-generated media and apply service-side safety controls.

### 11. Settings & security
- Language, dark/light theme, privacy, two-factor authentication, device/session management,
  notifications, password change, account data export, user reporting.

### 12. Plus
- Optional paid tier with additional benefits, app icon and appearance customization, extra story/friend features.
- Subscription entitlement must be verified server-side; no fake premium toggles.

## Delivery gates
- Build succeeds for the intended Android target and APK artifact exists.
- Unit tests pass; critical flows manually tested on a real Android device.
- Firebase/backend configuration and security rules reviewed.
- Permissions are requested just-in-time and denied paths remain usable.
- Privacy, E2EE, location, and media security claims match the actual implementation.
- Release notes identify completed, partial, and not-yet-implemented features honestly.

## Current implementation baseline (2026-12-25)
- Native Kotlin + Jetpack Compose shell.
- Firebase email/password auth code with email verification (requires the project's valid Android Firebase configuration).
- CameraX live preview, rear/front switch, rear flash and still-photo save to MediaStore.
- Chat and Stories currently have placeholder screens; they are not live messaging/story services.
- Video recording, E2EE, calls, map, Memories sync, Spotlight, AI and subscriptions are not yet implemented.
