# Anibu
Android starter prototype using Java + WebView.

## Included
- Liquid-glass inspired home screen
- Google sign-in entry screen (UI only; Firebase OAuth not connected)
- Android Gradle project and GitHub Actions debug APK workflow

## Build
In GitHub open Actions → Build Anibu APK → Run workflow. Download artifact `anibu-debug-apk` when the run succeeds.

## Google sign-in setup
Create a Firebase project, register Android package `id.anibu.app`, enable Google under Authentication, then add Firebase configuration and integrate Firebase Auth. Do not commit service-account private keys.

## Planned features
Anime catalog/player and source fallback, clan chat/management, Anicoin, achievements, custom profiles, anime collection, clan ranking, Creator Studio, item rarity, watch party, anime identity, profile showcase, anime discussion, and user reputation.
