# M Vibe — Android

M Vibe is an Android short-video social app foundation using Kotlin and Jetpack Compose.

## Build
The GitHub Actions workflow `.github/workflows/m-vibe-android.yml` builds a debug APK and uploads it as the `M-Vibe-debug-apk` artifact.

## Current foundation
- Dark and violet Android UI
- Feed shell and navigation
- Local video picker and preview
- Profile, discovery, and inbox placeholder screens

## Backend still required
This first build is a UI and device-integration foundation. Public accounts, authentication, cloud video upload, comments, follows, and messaging are not yet live. Those require a configured Firebase project (or another backend), storage rules, and service configuration. Do not put private service-account keys in the app or repository.
