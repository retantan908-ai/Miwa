# Anibu

Android app prototype built with Java + WebView.

## Google login integration

The login button now starts the native Google Sign-In flow and exchanges the Google ID token with Firebase Authentication. The app also shows the signed-in Google account and supports sign-out.

### Required Firebase setup (owner action)

1. Create a Firebase project in the Firebase Console.
2. Add an Android app with package name `id.anibu.app`.
3. In Firebase Authentication → Sign-in method, enable **Google**.
4. Download the Android `google-services.json` file and place it at:
   `Anibu/app/google-services.json`
5. Register the SHA-1 certificate fingerprint for the APK's signing key in Firebase Project settings → Your apps. Google Sign-In will reject an APK whose signing certificate is not registered.
6. Re-run the **Build Anibu APK** GitHub Actions workflow.

Do not upload service-account private keys or paste OAuth secrets into chat. The `google-services.json` file is app configuration, but should still only be committed to a repository you control. If using a custom signing key for distributable APKs, register its SHA-1 and keep the keystore/password in GitHub Actions Secrets.

Until `google-services.json` is present, the project still builds, but the app will display a Firebase setup message instead of pretending login works.

## Build

In GitHub open Actions → Build Anibu APK → Run workflow. Download artifact `anibu-debug-apk` after the run succeeds.

## Included

- Liquid-glass inspired home screen
- Native Google Sign-In + Firebase Authentication integration (requires Firebase project configuration)
- Android Gradle project and GitHub Actions debug APK workflow

## Planned features

Anime catalog/player and source fallback, clan chat/management, Anicoin, achievements, custom profiles, anime collection, clan ranking, Creator Studio, item rarity, watch party, anime identity, profile showcase, anime discussion, and user reputation.
