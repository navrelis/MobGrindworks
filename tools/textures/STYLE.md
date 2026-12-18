# Mob Grindworks — texture style guide

This is the art brief for redrawing every texture in the mod as true 32x
pixel art. It applies to all block, item, gui, particle and tiles (entity
model UV sheet) textures under
`src/main/resources/assets/obscuras_mob_grinder/textures/`.

## Target

**"Mojang could have shipped this."** Vanilla Minecraft shapes and reading
distance, in the Jappa (1.14+) style, at **32x** — twice the pixel density
of vanilla's 16x. Think "vanilla shapes with a bit more room for detail,"
**not**:

- a 16x texture upscaled with nearest-neighbour (too blocky/undetailed for
  32x), and
- **not** the current textures downscaled (they are 64x soft-gradient /
  quasi-photographic renders and must not be used as a base — redraw from
  scratch, using them only as a rough reference for silhouette/layout).

## Hand-placed pixels only

- No gradients, blur, noise filters, anti-aliasing, soft shadows, or any
  form of downscaling/resampling of old art.
- Every colour used comes from a small, hand-picked ramp (see Palettes
  below) — never a computed gradient between two colours.

## Palettes

- 4–7 shades per material. Sample from, or closely match, vanilla:
  iron block, hopper/cauldron dark metal, anvil, smooth stone, glass,
  redstone, XP-orb/XP-bottle greens, gold. Run `vanilla_ref.py` and read
  `_vanilla_ref/palettes.txt` for actual hex values pulled from the
  installed Minecraft 1.21.1 client jar.
- **Shadows** shift hue slightly **cooler** and **more saturated**.
  **Highlights** shift slightly **warmer** and **less saturated** — this is
  what vanilla does, and it's why vanilla ramps don't look like flat
  brightness scaling. Use `pixlib.hue_shift()` to help build these ramps by
  hand (pick the result, don't automate the whole ramp).
- A whole 32x32 texture is usually **≤ 24 colours** total.

## Lighting

- Light comes from the **top-left**.
- Top and left edges get the **highlight** shade; bottom and right edges
  get the **shadow** shade.
- Bevels/frames are **1–2 px**.
- Rivets/bolts are **2x2**, with one highlight pixel and one shadow pixel
  (never a flat 2x2 block of a single shade).

## Surfaces

- Large, calm colour clusters with sparse, deliberate texture pixels —
  vanilla-style iron-block banding, or small 2–3 px flecks.
- **No** single-pixel random noise, and **no** checkerboard/ordered
  dithering over large areas.

## Alpha

- Binary (0 or 255) everywhere **except**: fluids, glass panes of tanks,
  particles, and GUI "ghost" icons (disabled slot overlays etc). Those may
  use partial alpha for translucency.

## Layout and behaviour

- File names, canvas sizes and animation timing are the table in
  `validate.py` (which checks them).
- Block textures are small atlases: the hand-written models pick regions by UV
  (1 UV unit = 2 texels). `gen_blocks.py` documents the regions; change a
  region and the model together, then check with `preview.py blocks`.
- Tileable faces must **tile seamlessly** - check with
  `preview.py tiled <out.png> <file>`.

## Items

- Vanilla item conventions: a **1px outline** that is a **darker shade of
  the adjacent material** (not pure black), a top-left highlight, sitting
  in the 32x32 canvas with roughly **2px margin**, and a fully transparent
  background.

## GUIs

- Exact vanilla container colours; layouts are drawn by `gen_gui.py`:
  - panel: `#C6C6C6`
  - slot fill: `#8B8B8B`
  - slot dark edge: `#373737`
  - slot light edge: `#FFFFFF`
  - panel border: black / white / `#555555`, as in vanilla's
    `gui/container/generic_54.png` (also extracted to `_vanilla_ref/`).

## Shared palette (read this before drawing anything)

Multiple art agents are redrawing different textures in parallel. To keep
materials consistent across every texture, **art scripts MUST take their
material colours from `tools/textures/palette.py`**, not from hand-picked
hex codes. `palette.py` is pure data: named ramps (`IRON`, `DARK_METAL`,
`ANVIL`, `STONE`, `GLASS`, `COPPER_PIPE`, `WOOD`, `BELT`, `PAPER`,
`XP_GREEN`, `GOLD`, `REDSTONE`, `FIRE`, `SPIDER`, `BONE`, `LAPIS_BLUE`,
`EMERALD`), each dark→light and sampled from real vanilla pixel values, plus
verified GUI constants (`GUI_PANEL`, `GUI_SLOT`, `GUI_SLOT_DARK`,
`GUI_SLOT_LIGHT`, `GUI_BORDER_DARK`, `GUI_BLACK`, `GUI_TEXT`) and a
`char_palette(ramp, chars)` helper for wiring a ramp straight into
`pixlib.from_map`. Run `py tools/textures/palette.py` to regenerate
`_preview/palette_swatches.png` and eyeball every ramp at a glance.

Extra **local** colours are allowed only for small one-off **accents**
(a single unique gem, a warning light, etc.) that don't belong in a shared
material ramp — and any such colours must be declared in a short list at
the top of the generator script (e.g. `LOCAL_ACCENTS = {...}`), not
scattered inline, so a reviewer can see at a glance what isn't from the
shared palette.

## Size targets

See `validate.py`'s table. Summary:

| group                             | size                   |
|-----------------------------------|------------------------|
| `block/*` (default)               | 32x32                  |
| `block/xp_fluid`                  | 32x512 (16 frames)     |
| `block/entity_conveyor_belt_top`  | 32x512 (16 frames)     |
| `block/mob_fan_rotor_on`          | 32x192 (6 frames)      |
| `item/*` (default)                | 32x32                  |
| `item/xp_fluid_bucket`            | 32x256 (8 frames)      |
| `particle/*`                      | 16x16                  |
| `gui/*`                           | 256x256                |
| `tiles/mob_grindwheel_wheels`     | 128x64                 |
| `tiles/vacuum_collector_*`        | 64x32                  |


---

## How to author a texture

Every generator is a small stdlib-only Python script that:

1. Builds a **palette** — a `dict` mapping single characters to colours
   (either `(r, g, b, a)` tuples or `"#RRGGBB"` / `"#RRGGBBAA"` strings).
2. Draws the texture as a **list of equal-length ASCII strings** ("pixel
   map"), one character per pixel, and turns it into an `Image` with
   `pixlib.from_map(rows, palette)`. `.`/` ` mean transparent by
   convention (unless you map them to something else).
3. Optionally uses the `Image` drawing primitives (`fill_rect`,
   `rect_outline`, `hline`/`vline`, `blit`) for repetitive structure —
   e.g. drawing a GUI's slot grid — instead of typing every pixel.
4. Saves straight into the mod's texture path (or, while iterating, into
   `_preview/`) with `img.save(path)`.
5. Uses `preview.py sheet` / `tiled` / `compare` to check the result
   (labels + checkerboard so transparency is visible) before considering
   the texture done.

### pixlib.py API surface

```python
# Colours (all return (r, g, b, a) tuples, 0-255 each)
hex(code: str) -> Color                              # "#RRGGBB" or "#RRGGBBAA"
shade(color: Color, factor: float) -> Color           # scale brightness
hue_shift(color, deg=0.0, sat_mul=1.0, val_mul=1.0) -> Color

# Building images from ASCII maps
from_map(rows: list[str], palette: dict) -> Image
paste_map(img: Image, x: int, y: int, rows: list[str], palette: dict) -> None

# Image class
Image.new(w, h, fill=(0,0,0,0)) -> Image
Image.load(path) -> Image                             # == load_png(path)
img.save(path)                                         # == save_png(img, path)
img.get(x, y) -> Color
img.set(x, y, color) -> None
img.fill_rect(x, y, w, h, color)
img.rect_outline(x, y, w, h, color, thickness=1)
img.hline(x, y, length, color)
img.vline(x, y, length, color)
img.blit(src, x, y, alpha_aware=True)                  # paste, source-over compositing
img.crop(x, y, w, h) -> Image
img.flip_h() -> Image
img.flip_v() -> Image
img.rot90(k=1) -> Image                                # 90° CCW, k times
img.tile(nx, ny) -> Image                              # repeat nx across, ny down
img.scale_nearest(factor: int) -> Image
img.replace_color(old, new, tolerance=0)
img.unique_colors() -> list[(Color, count)]            # sorted by count desc
img.copy() -> Image

# Animation strips
stack_frames(frames: list[Image]) -> Image             # vertical strip
split_frames(img: Image, frame_h: int) -> list[Image]
```

### Complete example

See `example_gen.py` (run with `py tools/textures/example_gen.py`) for a
full, runnable script that builds a 32x32 icon from a hand-picked palette
and an ASCII map, and writes both the native PNG and an upscaled
checkerboarded preview into `_preview/`. Excerpt:

```python
import pixlib as pl

iron_mid = pl.hex("#D8D8D8")
iron_hi = pl.shade(iron_mid, 1.18)                       # top-left highlight
iron_lo = pl.shade(iron_mid, 0.72)                       # bottom-right shadow
outline = pl.hue_shift(pl.shade(iron_mid, 0.45), deg=-6, sat_mul=1.3, val_mul=0.6)

palette = {".": (0, 0, 0, 0), "o": outline, "H": iron_hi, "M": iron_mid, "L": iron_lo}

rows = [
    "................................",
    "..........ooooooooo.............",
    #  ... 32 rows total, each exactly 32 characters ...
]

img = pl.from_map(rows, palette)
img.save("src/main/resources/assets/obscuras_mob_grinder/textures/item/example.png")
```

### Checking your work

```
py tools/textures/preview.py sheet _preview/check.png "src/main/.../textures/item/*.png"
py tools/textures/preview.py tiled  _preview/tiled.png "src/main/.../textures/tiles/mob_grindwheel_wheels.png"
py tools/textures/preview.py compare _preview/diff.png _old_textures_backup item_new_dir
py tools/textures/validate.py
```

`validate.py` will flag size mismatches (expected until a texture is
remastered), non-binary alpha outside the allow-list, and "gradient smell"
(> 48 distinct opaque colours in a 32x32 texture — a sign a gradient or
photographic source slipped through).
