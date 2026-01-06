## Development

### Tech stack
- **Language**: Kotlin
- **Min SDK**: 25
- **Playback**: AndroidX **Media3 ExoPlayer**
- **UI**: View-based `PlayerView` + transparent `GLSurfaceView` overlay

### Key modules / files
- **Main Activity**: `app/src/main/java/xyz/ilmpc/fireplace/MainActivity.kt`
  - Full-screen immersive mode + keep-screen-on
  - Remote handling:
    - DPAD_CENTER toggles mute + icon
    - DPAD_LEFT/RIGHT switches videos
    - Back handled via `OnBackPressedDispatcher` (gesture back compatible)
- **Playback**: `app/src/main/java/xyz/ilmpc/fireplace/PlaybackController.kt`
  - Media3 ExoPlayer setup
  - Repeat-one loop
  - Audio focus via `AudioAttributes` (`USAGE_MEDIA`)
  - Two-item playlist: `R.raw.fire_free`, `R.raw.fire_fobos`
- **Overlay**:
  - `app/src/main/java/xyz/ilmpc/fireplace/overlay/FireOverlayGLSurfaceView.kt`
  - `app/src/main/java/xyz/ilmpc/fireplace/overlay/FireOverlayRenderer.kt`

### Layout
- `app/src/main/res/layout/activity_main.xml`
  - Video: `androidx.media3.ui.PlayerView`
  - Overlay: `FireOverlayGLSurfaceView` (transparent, on top)
  - Mute icon: top-left `ImageView`

### Build / run
Open the project in Android Studio and run the `app` configuration on:
- an Android TV device, or
- an emulator (AVD)

If Gradle complains about Java, ensure Android Studio is using a valid JDK:
- Android Studio: **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**

### Troubleshooting
- **No audio**
  - Ensure the source media has an audio stream
  - Prefer MP4 with AAC audio (see `docs/ASSETS.md`)
- **Back gesture not exiting on new Android**
  - App uses `OnBackPressedDispatcher` to support predictive back/gesture back.


