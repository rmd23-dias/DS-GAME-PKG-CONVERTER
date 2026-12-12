# DS GAME PKG CONVERTER – RMD

Android utility for inspecting PS3 PKG files and extracting supported user-accessible archive packages.

## Features in this starter version
- Select a file using Android Storage Access Framework (SAF).
- Inspect file size and PS3 PKG magic header.
- Extract only genuine ZIP archives (not ordinary encrypted retail PS3 PKGs).
- Choose an output folder, including USB OTG locations exposed by Android.
- ZIP path traversal protection and extraction limits.

## Important compatibility note
A normal retail PS3 PKG is not a ZIP file. Inspecting its header or extracting a generic archive does not convert an encrypted/licensed retail game into a runnable folder game. This app does not bypass licenses, decrypt protected packages, patch signatures, or circumvent console protections. CFW/HEN compatibility is not guaranteed by extraction.

## Build
Open in Android Studio, use JDK 17, sync Gradle, then Build > Build APK(s).

- Minimum Android: API 26
- Target SDK: 35
- Kotlin
- App credit: RMD / DS GAME

Initial starter project; test only with homebrew/test archives you own and are permitted to process.
