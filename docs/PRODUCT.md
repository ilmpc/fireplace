## Product Specification (MVP)

### Goal

**Fireplace** is a lightweight Android TV app that plays a local looping fireplace video **with audio**, and adds subtle non-repeating variation via a GPU overlay (**embers + warm flicker**). It’s designed to start fast and run smoothly on low-end TVs.

### Target Platform / Constraints

- **Android TV**, **minSdk 25** (Android 7.1.1)
- Designed for low-end CPU/GPU/RAM and long-running playback
- **Local playback** (no streaming, no AI generation)
- Keep base app small; support future asset upgrades

### User Experience

- Launch app → starts playing automatically (no visible UI by default)
- Full-screen immersive mode, screen kept awake

### Remote Controls

- **DPAD_CENTER / ENTER**: toggle **mute**
  - Shows a small **mute icon** (top-left) while muted
- **DPAD_LEFT / DPAD_RIGHT**: switch fireplace video
  - Cycles between `fire_free` and `fire_fobos`
- **Back gesture / Back button**: exit app

### MVP Features Implemented

- **Looping local video with audio** (Media3 ExoPlayer, repeat-one)
- **GPU overlay**
  - Ember particles: subtle, low-count, screen-wide “ambient embers”
  - Flicker: very low alpha warm tint
- **TV-friendly lifecycle**
  - Auto-resume when foregrounded
  - Uses AndroidX `OnBackPressedDispatcher` for gesture back compatibility
