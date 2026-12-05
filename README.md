# Alpha Studio

An independent Android creative studio prototype built with Kotlin and Jetpack Compose.

## Features in this starter
- Import an image from the device.
- Add editable text overlays.
- Import TTF/OTF font files into app-private storage.
- Dark, mobile-first interface.
- GitHub Actions workflow to build a debug APK.

## Build
Push to `main`, then open **Actions → Android Debug APK**. Download the generated `alpha-studio-debug-apk` artifact from a successful workflow run.

## Notes
This is an independent project. It does not modify or unlock paid features in other apps. Only import fonts you have permission to use and redistribute. The current starter stores imported fonts but does not yet render them in the text preview; that is a follow-up implementation.
