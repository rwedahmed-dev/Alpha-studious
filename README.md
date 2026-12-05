# EDIT Studio

An independent photo and typography editor project for Android and Windows.

## Project targets
- Android application: Kotlin + Jetpack Compose.
- Windows desktop application: Kotlin + Compose Desktop, packaged as an MSI installer by GitHub Actions.

## Windows desktop editor currently implemented
- Import PNG, JPG, JPEG and BMP images.
- Add, select, hide and remove text layers.
- Edit layer text, family, size and HEX color.
- Text treatments: Glow, Neon, 3D, Shadow and Outline.
- Brightness adjustment.
- Export the composition as a full-resolution PNG.
- Save and reopen `.editproject` project files.
- Install TTF/OTF fonts for the current desktop session.
- Bundled open-license Arabic font families: Alexandria, Beiruti and Kufam (OFL notices are packaged).

## Android app
The Android target remains the earlier Compose prototype at this stage. It supports photo import, text overlay controls, a few font choices, video preview and PNG export. It does **not yet have feature parity** with the Windows editor.

## Current limitations — important
- This is an original EDIT application; it does not unlock paid fonts or subscriptions in other apps.
- Only fonts whose licenses permit redistribution are bundled. User-provided commercial fonts must be checked against their license before being bundled or shared.
- Desktop editing currently targets still images. Video editing/export, Apple Live Photo pair handling, advanced adjustment stacks, masks, stickers, and cross-device project sync are not implemented yet.
- Windows build output is an MSI installer. Android build output is a debug APK; it is not a Play Store release-signed APK.

## Build artifacts
Push to `feature/edit-studio-cross-platform` or run the **EDIT Cross-platform builds** workflow manually. Download:
- `EDIT-Android-debug` for the Android APK.
- `EDIT-Windows-installer` for the Windows MSI installer.
