# Firebase setup for Chat AI

Project: `webchat-e4b06`

## Required one-time console setup
1. In Firebase Console, open Authentication > Sign-in method and enable **Email/Password**.
2. Open Firestore Database and create the database if it does not exist.
3. In Firestore > Rules, publish the contents of `firebase/firestore.rules`.
4. Rebuild and install the APK. Open Settings > Account and cloud sync, create an account, then sign in on another device to load synced text conversations.

## What is synced
Conversation IDs, titles, timestamps, roles and message text are stored under:
`users/{Firebase Auth UID}/conversations/{conversationId}`

Rules restrict each account to its own conversation documents. Passwords are handled by Firebase Authentication and are not stored by Chat AI.

## Current limitations
Image binary data and uploaded attachments remain local on the device in this iteration; they are not copied to Firestore. Enable Firebase Storage and add authenticated Storage rules before claiming cross-device image/attachment sync. The Gemini/Cloudflare Worker remains the AI gateway; its API key must stay in Cloudflare Worker Secrets, never in this app.
