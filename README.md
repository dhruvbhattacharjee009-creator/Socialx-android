# SOCIALX for Android

Native Android client for SOCIALX, built with Kotlin, Jetpack Compose and Material 3.

## Included

- Existing SOCIALX account sign-in and registration
- Persistent session cookies stored with Android encrypted preferences
- Discover and Following feeds
- Create text posts and appreciate posts
- Search members and follow / unfollow
- Profile viewing and editing
- Native direct messages with member search
- Conversation search, profile photos, contact nicknames and read receipts
- Message refresh, 72-hour expiry notice and silent unsend for your own messages
- Paper-inspired light theme and a matching dark theme

## Backend

Uses the existing production SOCIALX API at `https://socialx-architect-320f.vercel.app/` and the existing account/database system. This Android app does not create a separate user database.

## Build

GitHub Actions builds a debug APK on every push to `main`. Open the latest successful workflow run in the Actions tab and download the `SOCIALX-Android-debug` artifact.

For local builds, open the repository in Android Studio and run the `app` configuration with JDK 17 and Gradle 8.13.

## Current scope

The native client is a focused mobile version of the core SOCIALX experience. Advanced features that need additional backend/API work (for example media uploads, message attachments, group chat creation, comments and notifications UI) are not represented as completed features yet. Test the APK on a real Android device before public release.
