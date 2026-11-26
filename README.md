# WA STATUS VAULT

**WhatsApp Status Saver for Android** — save photo and video statuses from
WhatsApp and WhatsApp Business into your gallery before they disappear
after 24 hours.

The app is designed to feel like a natural companion to WhatsApp itself:
the same dark surfaces, the same greens, story rings for recent statuses,
and fast, springy animations throughout.

## Features

- **Recent story rings** — the latest statuses in a story-style row.
  A bright green ring means new, a grey ring means already saved.
- **WhatsApp + WhatsApp Business** — connect either or both, switch
  between them with one tap.
- **Search and filters** — find statuses by file name, or filter by
  All / Photos / Videos.
- **Staggered photo grid** — every status shown at its real aspect ratio,
  with a duration pill on videos and a Saved tick on anything you kept.
- **Full-screen preview** — swipe through statuses, videos play in-app.
  Save, Repost straight into WhatsApp, or Share from one place.
- **Multi-select** — long-press to select several statuses and save them
  all at once.
- **Saved tab** — everything you saved, with bulk share and delete.
- **Direct Chat** — message any number without saving it as a contact.
- **No storage permission** — the app never asks for broad file access.

## How it works

Modern Android versions do not let apps read WhatsApp's status folder
directly, so WA STATUS VAULT uses the **Storage Access Framework**:

1. On first run, the app opens the system folder picker already pointing
   at WhatsApp's `.Statuses` folder
   (`Android/media/com.whatsapp/WhatsApp/Media/.Statuses`, and the
   equivalent `com.whatsapp.w4b` path for WhatsApp Business).
2. You tap **"Use this folder"** once. The app keeps that permission and
   reads statuses through it from then on.
3. Saving copies the file through **MediaStore** into
   `Pictures/WAStatusVault` (photos) and `Movies/WAStatusVault` (videos),
   so saved statuses appear in your gallery immediately — again with no
   storage permission.

Only statuses you have viewed in WhatsApp exist in that folder, and
WhatsApp removes them after 24 hours — which is exactly why saving them
matters. Nothing is uploaded anywhere; everything happens on your phone.

## Build

Requirements: JDK 17 and the Android SDK (or just push to GitHub and let
Actions build it).

```bash
gradle assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Every push to `main` builds the APK in GitHub Actions and uploads it as
the `wa-status-vault-apk` artifact. Pushing a `v*` tag additionally
publishes a GitHub Release with `wa-status-vault.apk` attached.

## Tech

- Kotlin + Jetpack Compose + Material 3
- Coil for image and video-frame thumbnails
- Media3 ExoPlayer for video preview
- MVVM-lite, minSdk 29 (Android 10), targetSdk 34
