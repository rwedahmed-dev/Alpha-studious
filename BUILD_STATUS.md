# Build status

- Windows MSI: built successfully with Gradle 8.9 and JDK 17.
- Android APK: not built here. Google requires acceptance of the Android SDK license before installing the Android platform/build tools; the license was left unaccepted.
- Android workflow: `.github/workflows/android.yml` builds an APK after the SDK workflow runs in GitHub Actions.
- Windows workflow: `.github/workflows/windows.yml` builds an MSI.
