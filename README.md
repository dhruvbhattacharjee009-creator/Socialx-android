# SOCIALX for Android

Native Android client for SOCIALX, built with Kotlin and Jetpack Compose.

## Direction
- Native Android UI (no WebView wrapper)
- Kotlin + Jetpack Compose + Material 3
- MVVM with repositories and Retrofit
- Reuse the existing SOCIALX API and Neon-backed account system
- Mobile-first performance, including lower-memory Android devices

## Build
Open this repository in Android Studio and run the `app` configuration. GitHub Actions will build a debug APK on pushes to `main`.

## Backend
The app will connect to the existing SOCIALX deployment/API. Configure the API base URL through Gradle configuration; do not put credentials or private keys in the APK.

## Status
Foundation scaffold in progress. Authentication and API contracts will be connected before enabling production account flows.
