# EDIT — Photo & Motion Studio

An independent Android editor built with Kotlin and Jetpack Compose.

## Current editor features
- Import a photo from the phone.
- Add Arabic or English text with live preview.
- Built-in Android font-family presets with a font preview screen.
- Text size, color, bold and shadow controls.
- Import and loop-preview video clips / motion-photo companion videos (MOV/MP4 when supported by Android).
- Export the current photo composition as a PNG into Pictures/EDIT.

## Live Photo note
Apple Live Photos are usually stored as a still image plus a paired motion video. On Android, import the still image and its MOV companion separately if the phone does not expose the pair as one item. Video preview is supported; the current PNG export applies only to still images.

## Build
Push to `feature/edit-pro-editor` or `main`, then open **Actions → EDIT Android APK** and download the `edit-debug-apk` artifact after a successful run.

## Font licensing
The app provides font-family presets using fonts available on the Android device. It does not bundle proprietary paid fonts or unlock fonts from other apps. Additional open-license font files can be bundled in later builds.
