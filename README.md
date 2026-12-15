# SOCIALX for Android

Native Android client for SOCIALX, built with Kotlin, Jetpack Compose and Material 3.

## Included in the native v1

- Sign in and register with existing SOCIALX accounts
- Session cookies stored with Android encrypted preferences (memory-only fallback if encryption is unavailable)
- Discover and Following feeds
- Create text posts, like posts, comment and repost
- Search members and follow / unfollow
- View and edit your profile
- Direct messages and group chat creation
- Conversation search, profile photos and contact nicknames
- Seen receipts, message refresh, 72-hour expiry notice and silent unsend for your own messages
- Paper-inspired light theme and matching dark theme

## Backend

Uses the existing production SOCIALX API at `https://socialx-architect-320f.vercel.app/` and the existing account/database system. This Android app does not create a separate user database.

## Build and install

GitHub Actions builds a debug APK on every push to `main`. Open the latest successful workflow run in the Actions tab and download the `SOCIALX-Android-debug` artifact.

For local builds, open the repository in Android Studio and run the `app` configuration with JDK 17 and Gradle 8.13.

## Still outside native v1

Media uploads/attachments, notifications UI, Moments, richer project/build-log tools, and collaboration features still need native implementation and/or additional backend work. The APK has passed CI compilation; it still needs hands-on testing on physical Android devices before a public release.
