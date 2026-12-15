# Chat AI setup

Firebase Authentication and Firestore remain the account and profile-metadata services. Profile photos are stored in Cloudflare R2 through the existing Chat AI Worker; Firebase Storage is no longer used.

## One-time Cloudflare setup for profile images

1. In Cloudflare, open **R2 Object Storage** and create a bucket named `chat-ai-profile-images` (or another name you choose).
2. Open **Workers & Pages**, select the Worker that serves `https://chatbot.mohsenmosen213.workers.dev/`, and open **Settings > Bindings**.
3. Add an **R2 bucket binding**:
   - Variable name: `PROFILE_BUCKET`
   - Bucket: `chat-ai-profile-images` (or your chosen bucket)
4. Under Worker **Settings > Variables and Secrets**, add the variable `FIREBASE_API_KEY` with the Firebase Web API key for project `webchat-e4b06`. The Worker uses it to validate Firebase ID tokens with Firebase Authentication. Do not add any R2 access key to the app.
5. Keep the existing `GEMINI_API_KEY` secret configured.
6. Deploy the updated source in `cloudflare-worker/worker.js` to that same Worker. The Worker must have the `PROFILE_BUCKET` binding and `FIREBASE_API_KEY` variable before uploads will work.

The Worker validates the Firebase ID token before accepting uploads. It accepts JPEG, PNG, and WEBP files up to 4 MiB, checks the actual file signature, and writes them under `users/{uid}/profile/`. Profile image URLs are served read-only by the Worker; no R2 write credentials are exposed to the APK.

## Firebase setup

1. In Firebase Console, open Authentication > Sign-in method and enable **Email/Password**.
2. Open Firestore Database and create the database if it does not exist.
3. In Firestore > Rules, publish the root `firestore.rules` file (the path configured in `firebase.json`).

Firebase Storage is not required for profile photos.

## What is synced

Profile name, email, account creation date, and approved profile image URLs/paths are stored under `users/{Firebase Auth UID}/profile/main`. Image bytes are stored in the user's own R2 prefix. Conversation IDs, titles, timestamps, roles and message text are stored under `users/{Firebase Auth UID}/conversations/{conversationId}`.

Passwords are handled by Firebase Authentication and are not stored by Chat AI. Conversation attachments remain local on the device in this iteration.

## Image moderation

Cover images continue to pass through the existing AI image-screening step before upload. Automated image screening can make mistakes and is not a guarantee of perfect detection.
