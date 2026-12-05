# EDIT — Photo & Motion Studio

An independent Android photo editor built with Kotlin and Jetpack Compose.

## Included in this build
- Import a photo from the phone.
- Add Arabic or English text with live preview.
- Bundled open-license Arabic font families: Alexandria, Beiruti and Kufam.
- Text size, color, bold and shadow controls.
- Import and loop-preview video clips / motion-photo companion videos (MOV/MP4 when supported by Android).
- Export the current photo composition as a PNG into Pictures/EDIT.

## Current limitations
- Apple Live Photos are typically a still image plus a paired motion video. Import the still and MOV companion separately if Android does not expose the pair together.
- Video preview is supported; current export applies only to still images.
- Advanced layer management, full video editing/export, and advanced Glow/3D effect stacks are not yet implemented.
- The app is independent and does not unlock proprietary fonts or subscriptions in other apps.

## Build
Push to `feature/edit-pro-editor` or `main`, then download the `edit-debug-apk` artifact from a successful **EDIT Android APK** Actions run.
