## Assets / Encoding

### Current shipped assets (MVP)

Located in `app/src/main/res/raw/`:

- `fire_free.mp4`
- `fire_fobos.mp4`

The app references them by resource ID:

- `R.raw.fire_free`
- `R.raw.fire_fobos`

### Why MP4 (H.264 + AAC)

Older/low-end Android TV devices (and sometimes emulators) can fail to decode **WebM audio** (often Opus/Vorbis). MP4 with H.264 video and AAC audio is the most compatible baseline.

### Recommended encode settings

Baseline-friendly:

- **Video**: H.264 (AVC), `yuv420p`, ~30fps, 1080p (or source resolution)
- **Audio**: AAC-LC, stereo, 48kHz, 128–192kbps

### FFmpeg command used

This is the command used to convert the previously shipped WebMs to MP4:

```bash
ffmpeg -y -threads 12 -i fire_free.webm \
  -c:v libx264 -preset slow -crf 18 -profile:v high -level 4.1 -pix_fmt yuv420p \
  -c:a aac -b:a 192k -ac 2 -ar 48000 \
  fire_free.mp4
```

Repeat the same for `fire_fobos.webm`.

### Notes

- Keep filenames stable (e.g., `fire_free.mp4`) so the resource IDs stay stable (`R.raw.fire_free`).
- If you add more clips, update the playlist in `PlaybackController`.
