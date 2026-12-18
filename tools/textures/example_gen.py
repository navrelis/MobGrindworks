"""
example_gen.py - complete, runnable example of authoring a texture with pixlib.

This is documentation-by-example for STYLE.md: it draws a small 32x32 item
icon (a stylised iron gear/cog) entirely from a hand-picked palette and an
ASCII pixel map, in the "Mojang could have shipped this" vanilla style -
flat hand-placed pixels, no gradients, top-left light source, a 1px outline
that is a darker shade of the material rather than pure black.

It writes ONLY into tools/textures/_preview/ (never into src/), both the
native 32x32 PNG and an upscaled, checkerboarded preview so you can look at
it without extra tooling.

Run:
    py tools/textures/example_gen.py
"""

from __future__ import annotations

from pathlib import Path

import pixlib as pl

OUT_DIR = Path(__file__).resolve().parent / "_preview"


def main() -> None:
    # --- 1. Hand-pick a small palette (<= ~10 colours for a simple item). ---
    # Base iron colour sampled/matched from vanilla iron_block/iron_ingot greys.
    iron_mid = pl.hex("#D8D8D8")
    iron_hi = pl.shade(iron_mid, 1.18)          # top-left highlight: lighter
    iron_lo = pl.shade(iron_mid, 0.72)          # bottom-right shadow: darker
    iron_deep = pl.shade(iron_mid, 0.45)        # deep shadow / recess
    # Outline: a darker, slightly cooler shade of the material - NOT pure black.
    outline = pl.hue_shift(iron_deep, deg=-6, sat_mul=1.3, val_mul=0.6)
    # A small warm accent (like a brass rivet/bolt) for visual interest.
    rivet_hi = pl.hex("#E8C468")
    rivet_lo = pl.shade(rivet_hi, 0.65)

    palette = {
        ".": (0, 0, 0, 0),   # transparent (convention)
        "o": outline,
        "H": iron_hi,
        "M": iron_mid,
        "L": iron_lo,
        "D": iron_deep,
        "R": rivet_hi,
        "r": rivet_lo,
    }

    # --- 2. A 32x32 ASCII pixel map: a simple gear/cog icon. ---
    # Light comes from the top-left (H near top/left edges, L/D bottom/right).
    rows = [
        "................................",
        "................................",
        "..........ooooooooo.............",
        ".........oHHHHHHHLLo............",
        "........ooHHHHHHHLLoo...........",
        "......oooHHMMMMMMMLLoooo........",
        ".....oHHHMMMMMMMMMMMLLLoo.......",
        "....oHHHHMMMDDDDDMMMLLLLo.......",
        "....oHHHMMMDD...DDMMMLLLo.......",
        "...oHHHMMMD..RRR..DMMMLLo.......",
        "...oHHMMMD..RRRRR..DMMLLo.......",
        "...oHHMMMD..RrrrR..DMMLLo.......",
        "...oHHMMMD..RrrrR..DMMLLo.......",
        "...oHHMMMD..RRRRR..DMMLLo.......",
        "...oHHMMMD..RRR..DDMMLLo........",
        "....oHHMMMDD...DDMMMLLo.........",
        "....ooHHMMMDDDDDMMMLLoo.........",
        ".....ooHHMMMMMMMMMLLoo..........",
        "......ooHHMMMMMMMLLoo...........",
        ".......oooHHMMMMLLooo...........",
        "..........ooooooooo.............",
        "................................",
        "................................",
        "................................",
        "................................",
        "................................",
        "................................",
        "................................",
        "................................",
        "................................",
        "................................",
        "................................",
    ]

    img = pl.from_map(rows, palette)
    assert img.width == 32 and img.height == 32

    # --- 3. Save native-resolution output + an upscaled preview. ---
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    native_path = OUT_DIR / "example_gen_output.png"
    img.save(native_path)

    preview = pl.Image.new(img.width * 8, img.height * 8, (0, 0, 0, 0))
    for y in range(0, preview.height, 8):
        for x in range(0, preview.width, 8):
            parity = ((x // 8) + (y // 8)) % 2
            c = (200, 200, 200, 255) if parity == 0 else (140, 140, 140, 255)
            preview.fill_rect(x, y, 8, 8, c)
    preview.blit(img.scale_nearest(8), 0, 0, alpha_aware=True)
    preview_path = OUT_DIR / "example_gen_preview.png"
    preview.save(preview_path)

    colors = img.unique_colors()
    opaque = [c for c, _n in colors if c[3] == 255]
    print(f"wrote {native_path}")
    print(f"wrote {preview_path}")
    print(f"distinct colours: {len(colors)} total, {len(opaque)} opaque")


if __name__ == "__main__":
    main()
