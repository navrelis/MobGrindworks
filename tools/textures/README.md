# tools/textures/

Texture authoring toolchain for the 32x pixel-art remaster of Mob
Grindworks' textures. **Not shipped in the mod jar** — this is a build-time /
art-authoring aid only, invoked with the Windows `py` launcher, standard
library only (no Pillow, no ImageMagick, no network access, nothing to
install).

## Files

- `pixlib.py` — stdlib PNG reader/writer + `Image` class + small drawing
  primitives + ASCII pixel-map authoring (`from_map`/`paste_map`) + colour
  helpers (`hex`/`shade`/`hue_shift`) + animation strip helpers
  (`stack_frames`/`split_frames`). This is the library every texture
  generator script imports.
- `vanilla_ref.py` — locates the Minecraft 1.21.1 client jar in the local
  Gradle/Loom caches and extracts a reference subset of vanilla textures
  into `_vanilla_ref/` (gitignored — Mojang assets are never committed),
  plus a `_vanilla_ref/palettes.txt` summary of dominant colours per
  reference texture.
- `gen_blocks.py` - draws every `textures/block` file except
  `xp_fluid.png`, and writes the block animation `.mcmeta` files.
- `make_logo.py` - the mod icon (`icon.png`) and `logo_400.png`; needs the
  ringglow skill's scripts (see its docstring).
- `preview.py` - CLI to build viewable contact sheets: `sheet` (grid of
  upscaled, labelled, checkerboarded textures), `compare` (old vs. new, side by
  side), `tiled` (3x3 tiling check), `blocks` (isometric view of every block,
  rendered from the real model JSON).
- `validate.py` - checks the texture table (sizes, colour counts, alpha,
  "gradient smell") and the blockstates and models (references, state coverage,
  overlapping faces, UV range, bounds against `getShape`).
- `STYLE.md` — the art style guide + "how to author a texture" API guide.
- `example_gen.py` — a complete, runnable example generator script.
- `_vanilla_ref/`, `_preview/` — generated/scratch output, gitignored, safe
  to delete at any time.

## Commands

```
py tools/textures/vanilla_ref.py
py tools/textures/preview.py sheet <out.png> <file-or-glob-or-dir>...
py tools/textures/preview.py compare <out.png> <old-dir> <new-dir>
py tools/textures/preview.py tiled <out.png> <file>
py tools/textures/gen_blocks.py
py tools/textures/make_logo.py
py tools/textures/preview.py blocks blocks.png
py tools/textures/validate.py [--blocks]
py tools/textures/example_gen.py
```

Run everything from the project root. The Windows shell does not expand
globs, so `preview.py sheet` does its own glob expansion (quote the
pattern) and also accepts a bare directory (recurses for `*.png`).
