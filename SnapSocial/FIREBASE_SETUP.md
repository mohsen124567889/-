# Firebase Android configuration

This Android app uses Firebase Authentication (email/password) with verified email.

1. In Firebase Console, open the intended Firebase project.
2. Add an Android app with package name `com.mohsen.snapsocial`.
3. Enable Email/Password in Authentication > Sign-in method.
4. Download that app's `google-services.json` and place it at `SnapSocial/app/google-services.json`.
5. Do not commit this file to a public repository. Add it as a protected repository secret/file in the CI environment or keep it locally for a local build.
6. Re-run the Android workflow. The Gradle build applies Google Services only when this file exists.

The current source intentionally builds without the Firebase config so the UI can be previewed. Authentication actions stay disabled with an explicit setup message until the correct app config is installed. Never reuse a config registered for a different Android package.
