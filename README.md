# Note by Thiri — Android floating pen overlay

A minimal Android Studio project for HONOR Pad V9 / Android tablets.

## Features
- Floating draggable pink pen bubble (always on top)
- Tap bubble to show/hide a compact toolbar
- Draw over other apps, including PDF readers
- Pen colors, custom hex color, adjustable brush width
- Eraser mode, undo, redo, clear all
- No PDF reader is bundled: annotate on top of your existing PDF app

## Build APK
1. Open this folder in Android Studio (Giraffe or newer).
2. Allow Gradle to download the Android Gradle Plugin and Gradle 8.7.
3. Wait for project sync.
4. Build > Build Bundle(s) / APK(s) > Build APK(s).
5. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## First launch
1. Open Note by Thiri.
2. Tap "Allow display over other apps", then enable permission.
3. Return to app and tap "Start floating pen".
4. Open any PDF app. Tap the floating pink pen bubble.
5. Choose pen/color/size and draw over the current screen.

## Important Android behavior
- Android requires the special "Display over other apps" permission.
- Some secure apps, DRM screens, banking apps, or protected video surfaces may block overlays.
- The drawing is a transparent overlay, not embedded into the PDF file. It is intended for temporary on-screen annotation. It does not save ink into the original PDF.
- To hide drawing tools, tap the floating bubble; to stop completely, reopen the app and tap Stop floating pen.
- This is a source project, not a precompiled APK. It must be built with Android Studio/Android SDK.

## HONOR Pad V9 / MagicOS note
If the bubble disappears after locking the screen or after the system cleans background apps, allow Note by Thiri to run in the background / disable battery optimization for it in MagicOS settings. Keep the floating-window permission enabled. Exact menu names can vary by MagicOS version.

## Limitations
- The app draws in a transparent overlay above the screen. Ink is not saved into a PDF and will disappear when the overlay service is stopped or the app process is killed.
- While the drawing layer is active it captures touch gestures, so close/hide the tool panel to interact with the underlying PDF again.
- This first build is a lightweight overlay pen, not a full PDF editor or screen recorder.
