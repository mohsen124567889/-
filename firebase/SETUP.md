# Firebase setup for Chat AI

Project: `webchat-e4b06`

## Required one-time console setup
1. In Firebase Console, open Authentication > Sign-in method and enable **Email/Password**.
2. Open Firestore Database and create the database if it does not exist.
3. In Firestore > Rules, publish the root `firestore.rules` file (the path configured in `firebase.json`).
4. In Firebase Console, enable Storage, then publish the root `storage.rules` file.
5. Rebuild and install the APK. Open Settings > Account and cloud sync, create an account, then sign in on another device to load synced text conversations and the saved profile.

## What is synced
Profile name, email, account creation date and approved profile cover metadata are stored under `users/{Firebase Auth UID}/profile/main`. The cover image is stored in Firebase Storage under the user's own profile folder.

Conversation IDs, titles, timestamps, roles and message text are stored under:
`users/{Firebase Auth UID}/conversations/{conversationId}`

Rules restrict each account to its own conversation documents. Passwords are handled by Firebase Authentication and are not stored by Chat AI.

## Current limitations
Conversation attachments remain local on the device in this iteration; they are not copied to Firestore. Profile cover uploads require Firebase Storage to be enabled. Cover screening currently uses the AI image-analysis gateway and rejects uncertain results; automated image screening is not a guarantee of perfect detection, so a production launch should add a dedicated server-side moderation service before publishing user-uploaded images. The Gemini/Cloudflare Worker remains the AI gateway; its API key must stay in Cloudflare Worker Secrets, never in this app.
