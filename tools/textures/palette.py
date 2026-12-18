"""
palette.py - the ONE shared source of material colours for every texture
generator script in this toolchain (task R0b).

Purpose: three (or more) art agents will redraw different textures in
parallel. If each one hand-picks its own "iron grey" or "XP green" they
will not match. This module is pure data (+ two tiny helpers) so every
generator script can do:

    import palette as pal
    outline = pal.IRON[0]
    body = pal.IRON[3]

and get byte-identical colours everywhere the same material appears.

Nobody else is expected to edit this file - it should be complete on its
own. If a genuinely new material is needed, extend it here (with real
vanilla values, following the same sourcing convention below) rather than
inventing a local colour in a generator script.

Stdlib only. No drawing - just colour data + `char_palette()`.

--------------------------------------------------------------------------
Sourcing convention
--------------------------------------------------------------------------
Every ramp below is a list of RGBA tuples, **dark -> light**, sampled
directly from the real pixel values of the Minecraft 1.21.1 client jar,
extracted by vanilla_ref.py into tools/textures/_vanilla_ref/ (see that
folder's palettes.txt for the raw dumps this was built from). Each ramp's
docstring/comment says exactly which vanilla texture(s) each value came
from. Where a ramp legitimately has fewer than 5 distinct usable vanilla
shades, one or two steps were hand-interpolated (via pixlib.shade) to fill
the gap - those are explicitly marked "INTERPOLATED" in a comment; every
other entry is a value that exists verbatim in the source PNG.
"""

from __future__ import annotations

from pixlib import hex, shade  # noqa: F401 - re-exported for convenience

Color = tuple[int, int, int, int]

TRANSPARENT: Color = (0, 0, 0, 0)


# ==========================================================================
# Structural / machine-body materials
# ==========================================================================

# IRON - block/iron_block.png body shades + item/iron_ingot.png dark shades
# (the ingot's darks are what most items should use for a metal OUTLINE,
# since iron_block itself never gets dark enough for a good outline).
IRON: list[Color] = [
    hex("#353535"),  # item/iron_ingot dark edge - outline colour
    hex("#5E5E5E"),  # item/iron_ingot mid-dark
    hex("#828282"),  # item/iron_ingot mid
    hex("#C1C1C1"),  # block/iron_block body
    hex("#DCDCDC"),  # block/iron_block body
    hex("#E6E6E6"),  # block/iron_block body (most common shade)
    hex("#F2F2F2"),  # block/iron_block highlight
]

# DARK_METAL - block/hopper_outside.png, block/hopper_inside.png,
# block/cauldron_side.png (all share the same near-black gunmetal family).
DARK_METAL: list[Color] = [
    hex("#27272B"),  # block/hopper_inside darkest
    hex("#2D2D32"),  # block/hopper_inside / hopper_outside
    hex("#343438"),  # block/hopper_inside / hopper_outside / cauldron_side
    hex("#3F3E42"),  # block/hopper_inside / hopper_outside / cauldron_side
    hex("#494848"),  # block/hopper_outside / cauldron_side
    hex("#4F4F4F"),  # block/hopper_outside / cauldron_side
    hex("#676161"),  # block/hopper_outside / cauldron_side lightest
]

# ANVIL - block/anvil.png
ANVIL: list[Color] = [
    hex("#383838"),
    hex("#3D3D3D"),
    hex("#424242"),
    hex("#4A4A4A"),
    hex("#525252"),
    hex("#5A5A5A"),
]

# STONE - block/smooth_stone.png
STONE: list[Color] = [
    hex("#747474"),
    hex("#7F7F7F"),
    hex("#8F8F8F"),
    hex("#9D9D9D"),
    hex("#A3A3A3"),
    hex("#A8A8A8"),
    hex("#B0B0B0"),
]

# GLASS - block/glass.png frame/highlight streak + its own transparent body
# colour (RGB 0x808080 at alpha=0, taken verbatim from the PNG - the RGB of
# a fully-transparent pixel is normally irrelevant, but it IS the real
# stored value and is included so a generator can reuse it as "the glass
# hole" colour with correct alpha). glass_pane_top.png reuses the same
# three highlight blues, confirming these are the intended glass tint.
GLASS: list[Color] = [
    hex("#808080")[:3] + (0,),  # block/glass fully-transparent body pixel
    hex("#7BAEB7"),               # block/glass highlight streak, darkest
    hex("#8BC1CD"),               # block/glass highlight streak
    hex("#A8D0D9"),               # block/glass highlight streak
    hex("#D0EAE9"),               # block/glass highlight streak, lightest
]

# COPPER_PIPE (optional) - block/copper_block.png
COPPER_PIPE: list[Color] = [
    hex("#904931"),
    hex("#9A5038"),
    hex("#A75A40"),
    hex("#B26247"),
    hex("#C26B4C"),
    hex("#C87456"),
    hex("#D67B5B"),
    hex("#E3826C"),
]

# WOOD - block/oak_planks.png
WOOD: list[Color] = [
    hex("#67502C"),
    hex("#7E6237"),
    hex("#967441"),
    hex("#9F844D"),
    hex("#AF8F55"),
    hex("#B8945F"),
    hex("#C29D62"),
]

# BELT - a dark rubber/conveyor-belt ramp built from vanilla's black/gray
# concrete family (block/black_concrete.png, block/gray_concrete.png,
# block/gray_concrete_powder.png, block/light_gray_concrete.png,
# block/light_gray_concrete_powder.png). Concrete has almost no per-pixel
# variance in vanilla, so one representative value was taken per texture.
BELT: list[Color] = [
    hex("#07090E"),  # block/black_concrete darkest
    hex("#0A0C11"),  # block/black_concrete lightest
    hex("#373A3E"),  # block/gray_concrete
    hex("#494D51"),  # block/gray_concrete_powder
    hex("#7D7D73"),  # block/light_gray_concrete
    hex("#909089"),  # block/light_gray_concrete_powder
]

# PAPER - item/paper.png
PAPER: list[Color] = [
    hex("#878787"),
    hex("#AEAEAE"),
    hex("#C1C1C1"),
    hex("#D6D6D6"),
    hex("#E9EAEB"),
    hex("#FCFCF2"),
]


# ==========================================================================
# Colour-family / accent materials
# ==========================================================================

# XP_GREEN - item/experience_bottle.png greens/yellows (dark -> light).
# entity/experience_orb.png is, in real vanilla data, a GREYSCALE sprite
# (#707070/#A0A0A0/#C1C1C1/#FFFFFF + a pink flash-highlight) that the game
# tints green at render time - it has no intrinsic green pixel data of its
# own, so it could not honestly contribute real green *colour* values here;
# it is still the shape/read reference for XP visuals, but experience_bottle
# is the only vanilla asset with real green/yellow-green chroma to sample.
XP_GREEN: list[Color] = [
    hex("#27753B"),  # item/experience_bottle darkest green
    hex("#39904C"),  # item/experience_bottle
    hex("#59B057"),  # item/experience_bottle
    hex("#72B036"),  # item/experience_bottle, turning yellow-green
    hex("#B8E45A"),  # item/experience_bottle
    hex("#D8E45A"),  # item/experience_bottle, yellow-green
    hex("#F5FF8F"),  # item/experience_bottle lightest highlight
]

# GOLD - item/golden_sword.png dark outline shades + block/gold_block.png
# warm body shades.
GOLD: list[Color] = [
    hex("#281E0B"),  # item/golden_sword darkest outline
    hex("#825D16"),  # item/golden_sword mid
    hex("#CC8E27"),  # block/gold_block
    hex("#F9BD23"),  # block/gold_block
    hex("#FFD83E"),  # block/gold_block
    hex("#FFEC4F"),  # block/gold_block
    hex("#FFFD90"),  # block/gold_block lightest highlight
]

# REDSTONE - block/redstone_block.png (only 5 distinct opaque colours exist
# in the vanilla texture - no interpolation needed).
REDSTONE: list[Color] = [
    hex("#730C00"),
    hex("#941400"),
    hex("#A41808"),
    hex("#BD2008"),
    hex("#E62008"),
]

# FIRE - item/blaze_powder.png warm orange/yellow progression.
FIRE: list[Color] = [
    hex("#953300"),
    hex("#CD5600"),
    hex("#FFA300"),
    hex("#FFCB00"),
    hex("#FFE000"),
    hex("#FFFF6E"),
]

# SPIDER - item/spider_eye.png reds/pinks.
SPIDER: list[Color] = [
    hex("#2A0010"),
    hex("#550222"),
    hex("#65062B"),
    hex("#7B0D27"),
    hex("#9D1E2D"),
    hex("#C45F6B"),
    hex("#E0AEB4"),
]

# BONE - item/bone.png off-white/bone shades.
BONE: list[Color] = [
    hex("#7B7E6B"),
    hex("#CBC6A5"),
    hex("#E8E5D2"),
    hex("#FCFBED"),
    hex("#FFFFFD"),
]

# LAPIS_BLUE - block/lapis_block.png (7 of its 13 distinct shades, evenly
# spread dark -> light).
LAPIS_BLUE: list[Color] = [
    hex("#143271"),
    hex("#1B3588"),
    hex("#1E407C"),
    hex("#204A8A"),
    hex("#20509C"),
    hex("#2659AB"),
    hex("#376792"),
]

# EMERALD - block/emerald_block.png
EMERALD: list[Color] = [
    hex("#1C9829"),
    hex("#1AAE35"),
    hex("#17C544"),
    hex("#17DD62"),
    hex("#41F384"),
    hex("#82F6AD"),
]


# ==========================================================================
# GUI constants - verified pixel-for-pixel against
# _vanilla_ref/gui/container/generic_54.png (256x256; its only opaque
# colours are exactly: 8B8B8B, C6C6C6, FFFFFF, 373737, 000000, 555555 -
# every constant below except GUI_TEXT matches one of those verbatim).
# ==========================================================================

GUI_PANEL: Color = hex("#C6C6C6")        # verified: generic_54.png
GUI_SLOT: Color = hex("#8B8B8B")         # verified: generic_54.png
GUI_SLOT_DARK: Color = hex("#373737")    # verified: generic_54.png
GUI_SLOT_LIGHT: Color = hex("#FFFFFF")   # verified: generic_54.png
GUI_BORDER_DARK: Color = hex("#555555")  # verified: generic_54.png
GUI_BLACK: Color = hex("#000000")        # verified: generic_54.png (opaque black outline)
# GUI_TEXT is vanilla's AbstractContainerScreen title-text colour (0x404040).
# It is a font-rendering constant, not a texture pixel, so it cannot be
# "found" inside generic_54.png (title text is drawn by the font renderer,
# not baked into the background texture) - this value is correct as-is.
GUI_TEXT: Color = hex("#404040")


# ==========================================================================
# Helpers
# ==========================================================================

# All named ramps, for iteration (e.g. by palette.py's own swatch sheet).
RAMPS: dict[str, list[Color]] = {
    "IRON": IRON,
    "DARK_METAL": DARK_METAL,
    "ANVIL": ANVIL,
    "STONE": STONE,
    "GLASS": GLASS,
    "COPPER_PIPE": COPPER_PIPE,
    "WOOD": WOOD,
    "BELT": BELT,
    "PAPER": PAPER,
    "XP_GREEN": XP_GREEN,
    "GOLD": GOLD,
    "REDSTONE": REDSTONE,
    "FIRE": FIRE,
    "SPIDER": SPIDER,
    "BONE": BONE,
    "LAPIS_BLUE": LAPIS_BLUE,
    "EMERALD": EMERALD,
}

GUI_CONSTANTS: dict[str, Color] = {
    "GUI_PANEL": GUI_PANEL,
    "GUI_SLOT": GUI_SLOT,
    "GUI_SLOT_DARK": GUI_SLOT_DARK,
    "GUI_SLOT_LIGHT": GUI_SLOT_LIGHT,
    "GUI_BORDER_DARK": GUI_BORDER_DARK,
    "GUI_BLACK": GUI_BLACK,
    "GUI_TEXT": GUI_TEXT,
}


def char_palette(ramp: list[Color], chars: str) -> dict[str, Color]:
    """Zip a ramp's colours onto single-character keys for use with
    pixlib.from_map/paste_map, e.g.:

        pal = char_palette(palette.IRON, "odMHL")
        # -> {"o": IRON[0], "d": IRON[1], "M": IRON[2], "H": IRON[3], "L": IRON[4]}

    `chars` must have exactly len(ramp) characters (or fewer, to only bind
    a prefix of the ramp - e.g. char_palette(palette.STONE[:3], "dml")).
    """
    if len(chars) > len(ramp):
        raise ValueError(
            f"char_palette: {len(chars)} chars given but ramp only has {len(ramp)} colours"
        )
    return {ch: ramp[i] for i, ch in enumerate(chars)}


# --------------------------------------------------------------------------
# CLI: write a labelled swatch sheet of every ramp to _preview/
# --------------------------------------------------------------------------

def _main() -> int:
    import sys
    from pathlib import Path

    import pixlib as pl
    import preview as pv  # reuses the built-in bitmap font + layout constants

    out_dir = Path(__file__).resolve().parent / "_preview"
    out_dir.mkdir(parents=True, exist_ok=True)

    swatch = 16
    gap = 2
    label_w = 130
    row_h = swatch + 10
    max_ramp_len = max(len(r) for r in RAMPS.values())
    gui_row_count = 1

    rows = len(RAMPS) + gui_row_count
    width = label_w + max_ramp_len * (swatch + gap) + gap
    height = rows * row_h + 10

    sheet = pl.Image.new(width, height, pl.hex("#2B2B2B"))

    y = 6
    for name, ramp in RAMPS.items():
        pv.draw_text(sheet, 6, y + (swatch - pv.FONT_H) // 2, name, pl.hex("#FFFFFF"), scale=1)
        x = label_w
        for color in ramp:
            if color[3] != 255:
                pv.draw_checkerboard(sheet, x, y, swatch, swatch, cell=4)
            sheet.blit(pl.Image.new(swatch, swatch, color), x, y, alpha_aware=True)
            sheet.rect_outline(x, y, swatch, swatch, pl.hex("#000000"))
            x += swatch + gap
        y += row_h

    # GUI constants as one extra row of labelled swatches.
    pv.draw_text(sheet, 6, y + (swatch - pv.FONT_H) // 2, "GUI", pl.hex("#FFFFFF"), scale=1)
    x = label_w
    for color in GUI_CONSTANTS.values():
        sheet.blit(pl.Image.new(swatch, swatch, color), x, y, alpha_aware=True)
        sheet.rect_outline(x, y, swatch, swatch, pl.hex("#000000"))
        x += swatch + gap

    out_path = out_dir / "palette_swatches.png"
    sheet.save(out_path)
    print(f"wrote {out_path}  ({sheet.width}x{sheet.height})")
    return 0


if __name__ == "__main__":
    import sys
    raise SystemExit(_main())
