# Sakura Moon gift media assets

The Sakura Moon gift overlay expects these three files in this directory:

- `sakura_moon_sorceress_alpha.webp` — animated WebP with alpha transparency (80 frames, 320×568, 8 seconds).
- `sakura_moon_sorceress_poster.png` — transparent static catalogue poster.
- `sakura_moon_sorceress_sound.mp3` — original audio extracted from the generated 8-second video.

Upload the three generated files here before merging this branch. The app references the raw GitHub URLs under `gift-assets/`. On Android 9 and newer the animated WebP is used; older Android versions show the transparent poster.
