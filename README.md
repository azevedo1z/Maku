<p align="center">
  <img src="docs/readme/icon.png" alt="Maku" width="160"/>
</p>

<h1 align="center">Maku</h1>

<p align="center">
  A pocket MiniDV camcorder for Android.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android" alt="Android 7.0+"/>
  <img src="https://img.shields.io/badge/OpenGL_ES-2.0-5586A4?logo=opengl" alt="OpenGL ES 2.0"/>
  <img src="https://img.shields.io/badge/APK-~65_KB-informational" alt="APK size"/>
</p>

---

A **featherweight camera app** that shoots photos and video through a live old-camcorder filter, inspired by Roman Carax's MiniDV-style camera in [**Cyberpunk: Edgerunners II**](https://press.cdprojektred.com/en/news/1786/cyberpunk-edgerunners-2-officially-announced), the anime by CD PROJEKT RED and Studio TRIGGER for Netflix.

It was built for a Samsung Galaxy A10, so performance comes first. The whole release APK is about **65 KB**, it uses no AndroidX, and every camera frame is filtered exactly once on the GPU.

<p align="center">
  <img src="docs/readme/edgerunners2-logo.jpg" alt="Cyberpunk: Edgerunners II logo" width="640"/>
  <br/>
  <sub>Cyberpunk: Edgerunners II logo reveal, from the <a href="https://press.cdprojektred.com/en/news/1786/cyberpunk-edgerunners-2-officially-announced">CD PROJEKT RED press site</a></sub>
</p>

## Roman's camera

Roman Carax is one of the four leads of Edgerunners II. The show's [official account](https://x.com/edgerunners/status/2071866334150042038) describes him as a young cinephile who documents the truth while the rest of the world watches braindances. The washed-out footage from his camera, with soft blown highlights, cyan shadows and color bleed, is the look Maku chases.

<p align="center">
  <img src="docs/readme/edgerunners2-poster-roman.jpg" alt="Roman holding his camera on the Edgerunners II poster" width="420"/>
  <br/>
  <sub>Roman and his camera at the center of the Edgerunners II poster, from the <a href="https://press.cdprojektred.com/en/news/1786/cyberpunk-edgerunners-2-officially-announced">CD PROJEKT RED press site</a></sub>
</p>

## The look

The filter recreates that handheld camcorder footage:

- **Washed-out exposure**: lifted blacks, low contrast, highlights that bloom into a soft white glow
- **Night City color**: cyan-tinted shadows, warm highlights, saturated blues, pastel skin
- **DV chroma bleed**: sharp luma with color smeared sideways, like 4:1:1 tape
- **Grain and scanlines**: animated sensor noise and very subtle interlace lines
- **Rare glitches**: a few times a minute, a frame tears with an RGB split
- **Viewfinder frame**: the image sits in a rounded 4:3 window inside a noisy gray surround (viewfinder only, never burned into your files)

## Features

- **Live filtered viewfinder**: what you see is exactly what gets saved
- **Volume buttons as triggers**: volume up takes a photo, volume down starts and stops recording
- **Photo during recording**: grab a still without stopping the tape
- **Lo-fi audio**: video sound is band-limited with a faint hiss, like a camcorder mic
- **Torch**: a continuous light, like a camcorder video lamp (hidden when the phone has no flash)
- **REC indicator**: a red dot with a running timer
- **Last-capture thumbnail**: tap it to open the shot in your gallery
- **No settings, no splash, no onboarding**: the app opens straight into the viewfinder
- **Private by design**: no internet permission, no location, no analytics, no accounts

## Controls

| Input | Action |
|-------|--------|
| Volume up / white button | Take a photo (1280x960 JPEG) |
| Volume down / red button | Start or stop recording (640x480, 30 fps, H.264 + AAC) |
| Lightning button | Toggle the torch |
| Thumbnail | Open the last capture in the gallery |

Photos land in `Pictures/Maku`, videos in `Movies/Maku`.

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Kotlin (Android Gradle Plugin 9.5.3 built-in Kotlin) |
| Build | Gradle 9.9.3 wrapper, R8 minify and resource shrinking |
| UI | Plain Android Views, landscape only, no status bar, navigation bar always visible |
| Camera | Camera2, a single continuous preview stream |
| Rendering | OpenGL ES 2.0 on a dedicated render thread, EGL "recordable" context |
| Video | MediaCodec H.264 drawn straight from the GPU into the encoder's input surface |
| Audio | AudioRecord (camcorder source) into a biquad lo-fi filter, then MediaCodec AAC |
| Container | MediaMuxer MP4 |
| Storage | MediaStore on Android 10+, public folder plus media scan on Android 7 to 9 |
| Dependencies | None at runtime; JUnit for unit tests |

## Architecture

```
app/src/main/
├── assets/shaders/
│   ├── grade.vert / grade.frag        # Pass 1: chroma bleed + color grade from the camera texture
│   ├── blur.vert / bloom_extract.frag # Pass 2: highlight extraction at 1/4 resolution
│   ├── blur.frag                      # Passes 3-5: separable blur for the wide halo
│   ├── composite.frag                 # Pass 6: bloom, grain, scanlines, vignette, glitch
│   ├── present.frag                   # Viewfinder only: rounded 4:3 window + gray surround
│   ├── copy.frag                      # Final frame into the video encoder
│   └── quad.vert                      # Shared full-screen quad
└── java/io/github/azevedo1z/maku/
    ├── OutputFormat.kt                # Fixed capture formats (sizes, bitrates, sample rate)
    ├── ui/
    │   ├── CameraActivity.kt          # Permissions, volume keys, views
    │   ├── CameraScreenController.kt  # Orchestrates renderer, camera, photo and recording
    │   ├── RecordingCoordinator.kt    # Recording state, encoder hookup, REC timer
    │   ├── DisplayRotationWatcher.kt  # Detects 180° flips between the two landscapes
    │   ├── CaptureSounds.kt           # System shutter and record sounds
    │   └── NavigationBarInsets.kt     # Keeps the controls clear of the navigation bar
    ├── camera/
    │   ├── CameraCatalog.kt           # Finds the back camera and reads its capabilities
    │   ├── CameraController.kt        # Opens Camera2 and keeps the repeating preview request
    │   ├── CameraOrientation.kt       # Display rotation and upright aspect math
    │   ├── PreviewSizeSelector.kt     # Smallest 4:3 stream that covers the photo size
    │   └── FpsRange.kt                # Prefers a fixed 30 fps range
    ├── render/
    │   ├── ViewfinderRenderer.kt      # Render-thread facade used by the UI
    │   ├── ViewfinderPipeline.kt      # GL state: filter once, present to screen and encoder
    │   ├── LookPipeline.kt            # Passes 1-6 at a fixed resolution
    │   ├── LookParameters.kt          # Every look value, injected into shaders as #defines
    │   ├── GlitchScheduler.kt         # Random, rare glitch events
    │   └── ...                        # EGL, programs, passes, offscreen targets
    ├── capture/
    │   ├── PhotoSaver.kt              # Pixels to JPEG with EXIF
    │   ├── VideoSession.kt            # One recording: encoders, muxer, finalization
    │   ├── VideoEncoder.kt            # H.264 from a Surface
    │   ├── AudioEncoder.kt            # Mic to AAC with sample-accurate timestamps
    │   ├── LoFiAudioFilter.kt         # Camcorder-mic sound (biquad high-pass + low-pass + hiss)
    │   └── MuxerSink.kt               # Thread-safe MP4 muxer shared by both encoders
    ├── storage/                       # MediaStore (Android 10+) and legacy file outputs
    └── geometry/                      # Resolutions and aspect-fit math, pure Kotlin
```

### How a frame travels

Camera2 streams into a `SurfaceTexture` → the render thread runs passes 1-6 once at 640x480 → the result is presented to the screen through `present.frag` and, while recording, copied into the MediaCodec input surface → photos re-run passes 1-6 at 1280x960 without glitches and read the pixels back into a JPEG on a background thread.

### How a recording works

Volume down → `RecordingCoordinator` asks `VideoRecorder` for a new `VideoSession` off the main thread → the session's encoder surface is attached to the render thread → `AudioEncoder` and `VideoEncoder` feed `MuxerSink`, which starts once both tracks exist and waits for a key frame → volume down again detaches the surface, signals end of stream, and the file is published to the gallery.

### Why it's fast

The filter always runs at a fixed internal resolution and only the last pass scales to the screen. Bloom works at quarter resolution, and the render loop allocates nothing per frame. All look values are compile-time `#define`s, so tuning costs nothing at runtime.

## Getting Started

Requirements: JDK 17+, Android SDK platform 36, and a phone on Android 7.0 or newer. Gradle comes with the wrapper.

```bash
git clone https://github.com/azevedo1z/Maku.git
cd Maku
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Signed release build

The debug build installs as is. For a signed, optimized release build:

1. Create a key, and keep both the file and the password, because you can't update the app without them:

   ```bash
   keytool -genkeypair -v -keystore maku-release.jks -alias maku -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Add `keystore.properties` to the project root (it's git-ignored):

   ```properties
   storeFile=maku-release.jks
   storePassword=...
   keyAlias=maku
   keyPassword=...
   ```

3. Build, check the 150 KB size budget, and install:

   ```bash
   ./gradlew checkReleaseApkSize
   adb install -r app/build/outputs/apk/release/app-release.apk
   ```

### Releases

Every push to `master` goes through the [auto release workflow](.github/workflows/auto-release.yml), which runs the tests and then uses [azevedo1z/auto-release](https://github.com/azevedo1z/auto-release). The commits since the last tag choose the version:

| Commit | Version |
|--------|---------|
| `type!: ...` or a `BREAKING CHANGE:` footer | major |
| `feat: ...` | minor |
| `fix: ...` or `perf: ...` | patch |
| anything else | no release |

When there is a release, the workflow writes `versionName` and raises `versionCode` by one in `app/build.gradle.kts`, commits `chore(release): vX.Y.Z`, pushes the tag `vX.Y.Z` and starts the [release workflow](.github/workflows/release.yml): it checks that the tag matches `versionName`, tests, builds the signed APK and publishes a GitHub Release with `Maku-vX.Y.Z.apk` attached and notes built from the commit messages.

The workflow signs with the same key as your local builds, read from four repository secrets:

| Secret | Value |
|--------|-------|
| `MAKU_KEYSTORE_BASE64` | The `.jks` file as base64 (`base64 -w0 maku-release.jks`) |
| `MAKU_KEYSTORE_PASSWORD` | Keystore password |
| `MAKU_KEY_ALIAS` | Key alias (`maku`) |
| `MAKU_KEY_PASSWORD` | Key password |

## Tuning the Look

Every number behind the filter lives in [`LookParameters.kt`](app/src/main/java/io/github/azevedo1z/maku/render/LookParameters.kt): exposure, black lift, contrast, shadow and highlight tints, saturation, chroma bleed, bloom, grain, scanlines, vignette, glitch rate, and the viewfinder frame. Change a value, rebuild, and the shaders pick it up.

## Tests

- `./gradlew testDebugUnitTest`: pure logic, covering aspect fit and crop, preview size and FPS selection, orientation, glitch scheduling, the lo-fi audio filter, file naming, and shader defines.
- `./gradlew lintDebug`: Android lint.
- Camera, GPU, and encoders need a real phone. The emulator doesn't represent real GPU performance.

## About Cyberpunk: Edgerunners II

<p align="center">
  <img src="docs/readme/edgerunners2-key-visual.jpg" alt="Cyberpunk: Edgerunners II key visual" width="640"/>
  <br/>
  <sub>Key visual with the four leads, from the <a href="https://press.cdprojektred.com/en/news/1831/cyberpunk-edgerunners-2-gets-new-trailer-and-fall-2026-release-window">CD PROJEKT RED press site</a></sub>
</p>

**Cyberpunk: Edgerunners II** is the second anime set in the world of Cyberpunk 2077, made by CD PROJEKT RED and Studio TRIGGER for Netflix. It was announced at Anime Expo in July 2025 with Kai Ikarashi as director, and it is a standalone story with a new crew, so David Martinez's story is not continued. CD PROJEKT RED set a Fall 2026 release window on Netflix.

## Disclaimer

Maku is an independent fan project. It is not affiliated with or endorsed by CD PROJEKT RED, Studio TRIGGER, or Netflix. Cyberpunk: Edgerunners, its logo, characters and artwork belong to CD PROJEKT S.A. and their respective owners; the images above are official press materials used for reference and credit.
