"""
gen_items.py - task R3: redraw the mod's ITEM, XP-FLUID and PARTICLE textures
as true hand-placed 32x pixel art in the vanilla (Jappa-era) style.

Run from the project root:
    py tools/textures/gen_items.py

Owns ONLY these output files:
    item/grindwheel_{sharpness,looting,fire_aspect,smite,arthropods,beheading}_upgrade.png,
    item/fan_{range,width,height}_upgrade.png, item/collector_range_upgrade.png,
    item/grindwheel_blade.png, item/xp_fluid_bucket.png (+ .mcmeta),
    block/xp_fluid.png,
    particle/xp_fluid_0..8.png

Importing this module (``import gen_items``) performs NO file I/O - all
writing happens under ``if __name__ == "__main__"``.

--------------------------------------------------------------------------
Authoring approach
--------------------------------------------------------------------------
Every sprite in this file is a HAND-AUTHORED ASCII pixel map: one character
per pixel, outline included, fed to ``pixlib.from_map`` / ``paste_map``.
Nothing is generated from circles/rects/lines and there is no automatic
shading pass - each shade character was placed by eye, checked at 8x and at
1x/2x, and fixed over several passes (see ``_preview/r3_*.png``).

The only mechanical helpers are the ones STYLE.md explicitly allows for
repetitive structure:

  * ``draw_plate()`` stamps the identical 28x28 steel-blue upgrade plate
    (a plain bevelled rounded rect with a recessed inner field) onto all
    ten upgrade items,
  * ``roll()`` shifts a hand-drawn tile by whole pixels to make the XP
    fluid's animation frames,
  * ``over()`` composites two hand-drawn layers.

Symbol composition
  Each upgrade item = plate + one or more hand-drawn symbol maps pasted at a
  fixed offset with a per-symbol MATERIAL palette (fire = FIRE, spider =
  SPIDER, skull = BONE, clover = EMERALD, sword = IRON blade + GOLD guard +
  WOOD grip, guillotine = WOOD frame + IRON blade, arrows/arcs = GOLD, fan
  rotor = IRON/DARK_METAL) - the maps share one shading alphabet, so the
  same map can be materialised by swapping its palette.
  The plate's flat field is x/y 5..26, so 22x22 symbol maps sit at (5, 5)
  and 20x20 maps at (6, 6).

Exports
  ``SYMBOLS_16`` - dedicated, separately hand-drawn 16x16 versions of the ten
  upgrade symbols (14x14 of content, transparent background) for a later GUI
  task that recolours them into flat grey "ghost" slot icons. They are drawn
  so the silhouette alone reads; they are NOT downscales of the 32x art.
"""

from __future__ import annotations

from pathlib import Path

import palette as pal
import pixlib as pl

ROOT = Path(__file__).resolve().parents[2]
TEX = ROOT / "src" / "main" / "resources" / "assets" / "obscuras_mob_grinder" / "textures"
PREVIEW = Path(__file__).resolve().parent / "_preview"

# --------------------------------------------------------------------------
# Shared ramps - every material colour comes from palette.py.
# --------------------------------------------------------------------------
GOLD = pal.GOLD              # [0] darkest outline .. [6] lightest highlight
IRON = pal.IRON
STONE = pal.STONE
DARK_METAL = pal.DARK_METAL
XP_GREEN = pal.XP_GREEN
FIRE = pal.FIRE
SPIDER = pal.SPIDER
BONE = pal.BONE
EMERALD = pal.EMERALD
WOOD = pal.WOOD

# --------------------------------------------------------------------------
# LOCAL_ACCENTS - the only colours in this file that are NOT straight out of
# palette.py. Kept to an absolute minimum and listed here so a reviewer can
# see at a glance what isn't shared.
# --------------------------------------------------------------------------
LOCAL_ACCENTS = {
    # PLATE_BLUE - the steel/navy blue upgrade plate (owner's art direction).
    # palette.py has no blue-GUI ramp (LAPIS_BLUE is a gemstone blue and reads
    # far too purple next to vanilla items), so this is declared locally.
    # dark -> light.
    "PLATE_BLUE": [
        pl.hex("#12263D"),   # [0] outline
        pl.hex("#1B3A5C"),   # [1] shadow bevel (bottom / right)
        pl.hex("#24507F"),   # [2] recessed-field shadow line
        pl.hex("#2F659C"),   # [3] field fill
        pl.hex("#4A82B8"),   # [4] bevel light
        pl.hex("#7FAAD4"),   # [5] top-left highlight
    ],
    # XP_LIQUID - the glowing chartreuse of raw experience (owner's call:
    # the fluid must read like the XP orb / the original #AEFF00 art, not like
    # experience_bottle's pastel yellow-greens, so palette.py's XP_GREEN is
    # kept for solid XP *props* and this saturated ramp is used for the liquid
    # itself - block/xp_fluid, the bucket's liquid and the XP particles.
    # dark -> light.
    "XP_LIQUID": [
        pl.hex("#4FA31A"),   # [0] deepest, sparse accent
        pl.hex("#78CC1C"),   # [1] darker streaks
        pl.hex("#A4EA24"),   # [2] base
        pl.hex("#C6F636"),   # [3] light streaks
        pl.hex("#E6FF70"),   # [4] glint
    ],
    # blade is a hidden internal item rendered as a pale pink "ghost"
    # blade with a cold blue guard - a one-off look no other texture shares.
    "BLADE_OUTLINE": pl.hex("#A9808F"),
    "BLADE_DARK": pl.hex("#D9AEBC"),
    "BLADE_MID": pl.hex("#F0CBD6"),
    "BLADE_LIGHT": pl.hex("#FDECF1"),
    "BLADE_GUARD_LIGHT": pl.hex("#C3CBEA"),
    "BLADE_GUARD_DARK": pl.hex("#9AA3CC"),
}

TRANSPARENT = (0, 0, 0, 0)
FLUID_ALPHA = 178            # matches the original block/xp_fluid.png exactly


def _a(color, alpha: int):
    return (color[0], color[1], color[2], alpha)


# --------------------------------------------------------------------------
# Character palettes
# --------------------------------------------------------------------------

# Every symbol map uses the same shading alphabet, so a symbol is "materialised"
# purely by which palette it is pasted with:
#   o = 1px dark outline   1 = shadow   2 = mid body   3 = top-left highlight
#   A/B/C and D/E/F        = second / third material inside one symbol
#   k/g/G/W                = the fan rotor's machined-metal shades
DARK_OUTLINE = DARK_METAL[0]     # #27272B - neutral outline that works under
                                 # iron, gold, wood and bone alike

GOLD_PAL = {"o": GOLD[0], "1": GOLD[2], "2": GOLD[4], "3": GOLD[6]}

ROTOR_PAL = {
    "k": DARK_METAL[0],      # metal outline
    "g": DARK_METAL[4],      # metal shadow
    "G": IRON[2],            # metal mid
    "W": IRON[4],            # metal highlight
}

FAN_PAL = {**ROTOR_PAL, **GOLD_PAL}

# blaze-powder orange -> yellow -> near-white core, dark brown outline
FIRE_PAL = {"o": GOLD[0], "1": FIRE[1], "2": FIRE[3], "3": FIRE[5]}

# spider_eye reds: dark body, lighter legs/back so it reads on the blue plate
SPIDER_PAL = {"o": SPIDER[0], "1": SPIDER[3], "2": SPIDER[5], "3": SPIDER[6]}

# bone skull; 'o' doubles as the eye sockets / mouth line, so it must be dark
BONE_PAL = {"o": DARK_OUTLINE, "1": BONE[0], "2": BONE[2], "3": BONE[3]}

# emerald clover with a dark-green outline from the XP ramp
CLOVER_PAL = {"o": XP_GREEN[0], "1": EMERALD[0], "2": EMERALD[2], "3": EMERALD[4]}

# vanilla sword anatomy: iron blade + gold crossguard + wooden grip/pommel
SWORD_PAL = {
    "o": DARK_OUTLINE,
    "1": IRON[2], "2": IRON[4], "3": IRON[6],          # blade + droplet
    "A": GOLD[2], "B": GOLD[4], "C": GOLD[6],          # crossguard
    "D": WOOD[1], "E": WOOD[3], "F": WOOD[5],          # grip + pommel
}

# guillotine: wooden frame + iron blade
GUILLOTINE_PAL = {
    "o": DARK_OUTLINE,
    "1": WOOD[1], "2": WOOD[3], "3": WOOD[5],          # posts, beam, stock
    "A": IRON[2], "B": IRON[4], "C": IRON[6],          # slanted blade
}

# SYMBOLS_16 are recoloured into flat grey ghosts by the GUI task, so they keep
# the plain gold alphabet.
SYM_PAL = {**GOLD_PAL, **ROTOR_PAL}

# Bucket: vanilla bucket greys (STONE/IRON) + XP-green liquid.
BUCKET_PAL = {
    "k": IRON[0],            # outline
    "s": STONE[0],           # deep shadow
    "t": STONE[2],
    "u": STONE[5],           # exactly vanilla item/bucket's mid grey
    "v": IRON[3],
    "w": IRON[4],
    "W": IRON[6],            # specular streak
    "X": LOCAL_ACCENTS["XP_LIQUID"][0],   # liquid, darkest
    "Y": LOCAL_ACCENTS["XP_LIQUID"][1],
    "Z": LOCAL_ACCENTS["XP_LIQUID"][2],   # liquid body
    "Q": LOCAL_ACCENTS["XP_LIQUID"][3],
    "E": LOCAL_ACCENTS["XP_LIQUID"][4],   # liquid glint
}

BLADE_PAL = {
    "p": LOCAL_ACCENTS["BLADE_OUTLINE"],
    "q": LOCAL_ACCENTS["BLADE_DARK"],
    "r": LOCAL_ACCENTS["BLADE_MID"],
    "s": LOCAL_ACCENTS["BLADE_LIGHT"],
    "G": LOCAL_ACCENTS["BLADE_GUARD_LIGHT"],
    "g": LOCAL_ACCENTS["BLADE_GUARD_DARK"],
}

# XP fluid + particles: the bright yellow-green end of the XP ramp.
_XPL = LOCAL_ACCENTS["XP_LIQUID"]
FLUID_PAL = {
    "e": _a(_XPL[0], FLUID_ALPHA),   # #4FA31A sparse dark accent
    "a": _a(_XPL[1], FLUID_ALPHA),   # #78CC1C darker streaks
    "b": _a(_XPL[2], FLUID_ALPHA),   # #A4EA24 base
    "c": _a(_XPL[3], FLUID_ALPHA),   # #C6F636 light streaks
    "d": _a(_XPL[4], FLUID_ALPHA),   # #E6FF70 glint
}

PARTICLE_PAL = {         # same ramp as the fluid so sparks match the liquid
    "a": _XPL[1],
    "b": _XPL[2],
    "c": _XPL[3],
    "d": _XPL[4],
}


# ==========================================================================
# The upgrade plate (identical on all ten items)
# ==========================================================================

PLATE_BLUE = LOCAL_ACCENTS["PLATE_BLUE"]
PLATE_OUT = PLATE_BLUE[0]    # 1px outline
PLATE_EDGE = PLATE_BLUE[5]   # top/left bevel, outermost row
PLATE_HI = PLATE_BLUE[4]     # top/left bevel, inner row + recessed-field lit edge
PLATE_BAND = PLATE_BLUE[2]   # 1px shadow line of the recessed inner field
PLATE_MID = PLATE_BLUE[3]    # flat field
PLATE_LO = PLATE_BLUE[1]     # 2px bevel, bottom/right

_PLATE_X0, _PLATE_X1 = 2, 29     # 28x28, 2px margin in a 32x32 canvas
_PLATE_CUT = 2                   # corner bevel cut, in pixels


def _in_plate(x: int, y: int) -> bool:
    if not (_PLATE_X0 <= x <= _PLATE_X1 and _PLATE_X0 <= y <= _PLATE_X1):
        return False
    dx0, dx1 = x - _PLATE_X0, _PLATE_X1 - x
    dy0, dy1 = y - _PLATE_X0, _PLATE_X1 - y
    for a, b in ((dx0, dy0), (dx1, dy0), (dx0, dy1), (dx1, dy1)):
        if a + b < _PLATE_CUT:
            return False
    return True


def draw_plate(img: pl.Image) -> None:
    """Stamp the shared blue upgrade plate: 1px dark outline, 2px light bevel
    on top/left, 2px dark bevel on bottom/right, then a 1px recessed inner
    field (dark line top/left, lit line bottom/right - a vanilla GUI slot) and
    the flat field (x/y 5..26) the symbol sits in."""
    for y in range(32):
        for x in range(32):
            if not _in_plate(x, y):
                continue
            # distance to the shape edge in each of the 4 directions
            dl = dr = dt = db = 0
            while _in_plate(x - dl - 1, y):
                dl += 1
            while _in_plate(x + dr + 1, y):
                dr += 1
            while _in_plate(x, y - dt - 1):
                dt += 1
            while _in_plate(x, y + db + 1):
                db += 1
            d = min(dl, dr, dt, db)
            topleft = min(dl, dt) <= min(dr, db)
            if d == 0:
                c = PLATE_OUT
            elif not topleft and d <= 2:
                c = PLATE_LO
            elif d == 1:
                c = PLATE_EDGE
            elif d == 2:
                c = PLATE_HI
            elif d == 3:
                c = PLATE_BAND if topleft else PLATE_HI
            else:
                c = PLATE_MID
            img.set(x, y, c)


# ==========================================================================
# Hand-drawn symbol maps (32x art)
# --------------------------------------------------------------------------
# '.' keeps whatever is underneath (the plate). Every other character is a
# deliberately placed pixel; 'o'/'k' are the 1px dark outlines.
# ==========================================================================

# --- collector range: four chunky arrows pointing outward from a centre gap ----
M_COLLECTOR = [   # 20x20, pasted at (6, 6)
    ".........oo.........",
    "........o33o........",
    ".......o3322o.......",
    "......o332222o......",
    "......oo3221oo......",
    ".......o3221o.......",
    "...oo..oooooo..oo...",
    "..o3ooo......ooo3o..",
    ".o3333o......o3333o.",
    "o33222o......o33222o",
    "o32222o......o32222o",
    ".o2211o......o2211o.",
    "..o1ooo......ooo1o..",
    "...oo..oooooo..oo...",
    ".......o3221o.......",
    "......oo3221oo......",
    "......o222211o......",
    ".......o2211o.......",
    "........o11o........",
    ".........oo.........",
]

# --- the 4-blade fan rotor, shared by the three fan upgrades -------------
M_ROTOR = [   # 15x15 - 4 rounded paddle blades on a round hub (R6 redraw:
    # the old angular "shuriken X" read as a throwing star, not a fan)
    ".....kkkkk.....",
    "....kkWGgkk....",
    "....kWWGGgk....",
    "....kWWGggk....",
    ".kkkkkWGgkkkkk.",
    "kkggkkWGgkkWWkk",
    "kgGgggkWGWWWWWk",
    "kGGGGGWGGgGGGGk",
    "kWWWWWWGkgggGgk",
    "kkWWkkgggkkggkk",
    ".kkkkkgGWkkkkk.",
    "....kggGWWk....",
    "....kgGGWWk....",
    "....kkgGWkk....",
    ".....kkkkk.....",
]

# --- gold double-headed arrows / motion arcs for the fan upgrades ---------
M_VARROW = [   # 7x17 - vertical double-headed arrow
    "..ooo..",
    ".oo3oo.",
    "oo332oo",
    "o33221o",
    "oo322oo",
    ".o322o.",
    ".o322o.",
    ".o322o.",
    ".o322o.",
    ".o322o.",
    ".o322o.",
    ".o322o.",
    "oo322oo",
    "o32211o",
    "oo221oo",
    ".oo1oo.",
    "..ooo..",
]

M_HARROW = [   # 20x7 - horizontal double-headed arrow
    "..ooo..........ooo..",
    ".oo3oooooooooooo3ooo",
    "oo33333333333333221o",
    "o332222222222222221o",
    "oo22222222222222111o",
    ".oo1oooooooooooo1ooo",
    "..ooo..........ooo..",
]

M_ARC_L = [   # 5x9 - left motion crescent (right one is its mirror)
    ".oooo",
    "oo33o",
    "o332o",
    "o32oo",
    "o32o.",
    "o32oo",
    "o221o",
    "oo11o",
    ".oooo",
]

# --- grindwheel upgrades ---------------------------------------------------------
M_SPIDER = [   # 24x24, pasted at (4, 4) - R6 redraw: small round head in
    # front of a larger marked abdomen, 4 legs per side arcing out to a knee
    # and bending down. Legs are 1px light lines with a dark under-edge only
    # (a full ring would clump them together at this size).
    "........................",
    "........................",
    "........................",
    "...3................2...",
    "..3o3..............2o2..",
    "..3.o3...oooooo...2o.2..",
    "..o3.o3.oo3221oo.2o.2o..",
    "..3o3.o3o332211o2o.2o2..",
    "..3.o3.oo332211oo.2o.2..",
    "..o..o3.o322111o.2o..o..",
    "......o3oo3221oo2o......",
    "...33..o.oo32oo.o..22...",
    "..3oo3..oo3221oo..2oo2..",
    "..3..o3oo332211oo2o..2..",
    "..o...o3332221112o...o..",
    "....3..o32333211o..2....",
    "...3o33o32333211o22o2...",
    "..3o.oo3322332112oo.o2..",
    "..o....oo322111oo....o..",
    "........oo2211oo........",
    ".........oooooo.........",
    "........................",
    "........................",
    "........................",
]

M_GUILLOTINE = [   # 20x20, pasted at (6, 6) - WOOD frame ('1'/'2'/'3'),
    # IRON blade ('A'/'B'/'C'). R6: the blade now hangs in a visible dark slot
    # with 1px of plate showing either side of it, and the lunette is a real
    # open hole (plate blue inside a dark ring).
    "oooooooooooooooooooo",
    "o333333333333333333o",
    "o222222222222222222o",
    "o111111111111111111o",
    "oo32oooooooooooo32oo",
    ".o32o.oCCCCCCo.o32o.",
    ".o32o.oCBBBBAo.o32o.",
    ".o32o.ooCBBBAo.o32o.",
    ".o32o..ooCBBAo.o32o.",
    ".o32o...ooCBAo.o32o.",
    ".o32oooooooooooo32o.",
    ".o3333333333333331o.",
    ".o3222oooooooo2211o.",
    ".o3222o......o2211o.",
    ".o3222o......o2211o.",
    ".o3222oooooooo2211o.",
    "oo3222222222221111oo",
    "o333333333333333333o",
    "o111111111111111111o",
    "oooooooooooooooooooo",
]

M_FIRE = [   # 22x22, pasted at (5, 5)
    ".........ooo..........",
    ".........o1oo.........",
    "........oo11o.........",
    "........o112oo........",
    ".......oo1122o.ooo....",
    ".......o11221ooo1o....",
    "......oo12221oo11o....",
    "......o112222o111oo...",
    ".....oo11222221111o...",
    "..oooo112222221111o...",
    "..o1oo112223221111o...",
    ".oo11o112233221111o...",
    ".o1111o11233322111o...",
    ".o111122333332211oo...",
    ".o111223333332211o....",
    ".oo1122333333211oo....",
    "..o1122333332211o.....",
    "..oo11223332211oo.....",
    "...oo112232211oo......",
    "....oo1122211oo.......",
    ".....oo11211oo........",
    "......ooooooo.........",
]

M_CLOVER = [   # 22x22, pasted at (5, 5)
    "......oooooooooo......",
    ".....oo333oo322oo.....",
    ".....o3333222211o.....",
    ".....o3332222111o.....",
    ".oooooo33222111oooooo.",
    "oo33oooo332211oooo32oo",
    "o3332oooo3221oooo3221o",
    "o33322oooo32oooo33221o",
    "o333221ooo32ooo332211o",
    "oo333222122113322111oo",
    "oo332211121113222111oo",
    "o333221ooo32ooo332211o",
    "o33322oooo32oooo33221o",
    "o3332oooo3221oooo3221o",
    "oo33oooo332211oooo32oo",
    ".oooooo33222111oooooo.",
    ".....o3332222111o.....",
    ".....o3322221111o.....",
    ".....oo32222221oo.....",
    "......oooo21oooo......",
    ".........oo21o........",
    "..........oooo........",
]

M_SWORD = [   # 22x22, pasted at (5, 5) - IRON blade + droplet ('1'/'2'/'3'),
    # GOLD crossguard ('A'/'B'/'C'), WOOD grip and pommel ('D'/'E'/'F')
    "..................ooo.",
    ".................oo3o.",
    "................oo23o.",
    "...............oo123o.",
    "..............oo123oo.",
    ".............oo123oo..",
    "............oo123ooo..",
    "...........oo123oo3oo.",
    "..........oo123oo233o.",
    "...oooo...o123ooo122o.",
    "...oCBooooo123o.ooo1o.",
    "...ooCBoo123ooo...ooo.",
    "....ooCB123oo.........",
    "....oooBA3oo..........",
    "...ooFEoBAoo..........",
    "..ooFEoooBAoo.........",
    ".ooEDoo.ooAAo.........",
    "ooEDoo...oooo.........",
    "oFEDo.................",
    "oEEDo.................",
    "oEDoo.................",
    "oooo..................",
]

M_SKULL = [   # 22x22, pasted at (5, 5)
    ".....oooooooooooo.....",
    "...ooo3333333332ooo...",
    "..oo33333333332211oo..",
    "..o3333333333222211o..",
    ".oo3333222222222211oo.",
    ".o333oooo2222oooo111o.",
    ".o33oooooo22oooooo11o.",
    ".o33oooooo22oooooo11o.",
    ".o33oooooo22oooooo11o.",
    ".o333oooo2222oooo111o.",
    ".o333222222222222111o.",
    ".oo3332222oo2222111oo.",
    "..o332222oooo222211o..",
    "..o3332222222222111o..",
    "..oo33222222222111oo..",
    "...oooooooooooooooo...",
    "...o33o22o22o22o11o...",
    "...o33o22o22o22o11o...",
    "...o33222222222111o...",
    "...oo332222222111oo...",
    "....ooo33222111ooo....",
    "......oooooooooo......",
]


def _mirror_map(rows: list[str]) -> list[str]:
    return [r[::-1] for r in rows]


M_ARC_R = _mirror_map(M_ARC_L)


# --------------------------------------------------------------------------
# item name -> list of (map, x, y) layers drawn on top of the plate
# --------------------------------------------------------------------------
# name -> [(map, x, y, char-palette), ...]
UPGRADE_ITEMS: dict[str, list[tuple[list[str], int, int, dict]]] = {
    "collector_range_upgrade": [(M_COLLECTOR, 6, 6, GOLD_PAL)],
    "fan_height_upgrade": [(M_ROTOR, 12, 9, FAN_PAL), (M_VARROW, 5, 8, FAN_PAL)],
    "fan_width_upgrade": [(M_ROTOR, 9, 5, FAN_PAL), (M_HARROW, 6, 20, FAN_PAL)],
    "fan_range_upgrade": [(M_ROTOR, 9, 9, FAN_PAL), (M_ARC_L, 5, 12, FAN_PAL),
                          (M_ARC_R, 22, 12, FAN_PAL)],
    "grindwheel_arthropods_upgrade": [(M_SPIDER, 4, 4, SPIDER_PAL)],
    "grindwheel_beheading_upgrade": [(M_GUILLOTINE, 6, 6, GUILLOTINE_PAL)],
    "grindwheel_fire_aspect_upgrade": [(M_FIRE, 5, 5, FIRE_PAL)],
    "grindwheel_looting_upgrade": [(M_CLOVER, 5, 5, CLOVER_PAL)],
    "grindwheel_sharpness_upgrade": [(M_SWORD, 5, 5, SWORD_PAL)],
    "grindwheel_smite_upgrade": [(M_SKULL, 5, 5, BONE_PAL)],
}


def build_upgrade(name: str) -> pl.Image:
    img = pl.Image.new(32, 32, TRANSPARENT)
    draw_plate(img)
    for rows, x, y, palette in UPGRADE_ITEMS[name]:
        pl.paste_map(img, x, y, rows, palette)
    return img


# ==========================================================================
# blade - hidden internal item: a pale pink "ghost" iron sword.
# Hand-drawn at 32x from vanilla item/iron_sword's pose (tip top-right,
# pommel bottom-left), with a 4px blade instead of vanilla's 2px.
# ==========================================================================

M_BLADE = [   # 32x32
    "..........................pppp..",
    "........................pppssp..",
    ".......................ppqssrp..",
    "......................ppqssrpp..",
    ".....................ppqssrpp...",
    "....................ppqssrpp....",
    "...................ppqssrpp.....",
    "..................ppqssrpp......",
    ".................ppqssrpp.......",
    "................ppqssrpp........",
    "...............ppqssrpp.........",
    "..............ppqssrpp..........",
    ".............ppqssrpp...........",
    "............ppqssrpp............",
    "...........ppqssrpp.............",
    "..........ppqssrpp..............",
    ".....ppppppqssrpp...............",
    ".....pGGgpqssrpp................",
    ".....ppGGqssrpp.................",
    "......ppqssrpp..................",
    "......pqssrgpp..................",
    ".....pprspGGgpp.................",
    "....pprsrppGGgp.................",
    "...pprsrppppppp.................",
    "..pprsrpp.......................",
    ".pprsrpp........................",
    "pprsrpp.........................",
    "pssrrp..........................",
    "psrrqp..........................",
    "psrqpp..........................",
    "ppppp...........................",
    "................................",
]


def build_blade() -> pl.Image:
    return pl.from_map(M_BLADE, BLADE_PAL)


# ==========================================================================
# item/xp_fluid_bucket.png - 32x256, 8 frames.
# An iron pail in vanilla's bucket shape at 32x. 'L' marks the opening; the
# fluid in it is coloured per frame with diagonal waves that loop over 8 frames.
# ==========================================================================

M_BUCKET = [
    "................................",
    "................................",
    "..........kkkkkkkkkkkk..........",
    ".......kkkWWWWWWWWWWWWkkk.......",
    ".....kkWWWkkkkkkkkkkkkwwwkk.....",
    "....kWWkkkLLLLLLLLLLLLkkkwwk....",
    "....kWkkLLLLLLLLLLLLLLLLkkwk....",
    "....kWkLLLLLLLLLLLLLLLLLLkwk....",
    "....kWkLLLLLLLLLLLLLLLLLLkwk....",
    "....kWkLLLLLLLLLLLLLLLLLLkwk....",
    "....kWkkLLLLLLLLLLLLLLLLkkwk....",
    "....kWWkkkLLLLLLLLLLLLkkkuuk....",
    "....kWWWWWkkkkkkkkkkkkwwuuuk....",
    "....kWWWWWWwwwwwwwwwuuuuuttk....",
    "....kksssssssssssssssssssskk....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    ".....kWwwvvvvvvvvuuuuuuttsk.....",
    "......kWwvvvvvvvvuuuuuttsk......",
    "......kWwvvvvvvvvuuuuuttsk......",
    ".......kWwvvvvvvvuuuutssk.......",
    "........kkWvvvvvvuuutskk........",
    ".........kkkvvuuttsskkk.........",
    "............kkkkkkkk............",
    "................................",
    "................................",
]


def build_bucket_frame(frame: int) -> pl.Image:
    rows = []
    for y, row in enumerate(M_BUCKET):
        out = ""
        for x, ch in enumerate(row):
            if ch == "L":
                wave = (x + 2 * y - 2 * frame) % 16
                if M_BUCKET[y - 1][x] == "k":
                    ch = "X" if wave >= 8 else "Y"       # shadow under the rim
                else:
                    ch = "E" if wave == 2 else "Q" if wave < 6 else "Z" if wave < 13 else "Y"
            out += ch
        rows.append(out)
    img = pl.from_map(rows, BUCKET_PAL)
    bx, by = 19 - frame // 4, 10 - frame // 2 % 3       # one bubble
    img.set(bx, by, BUCKET_PAL["E"])
    if frame % 4 < 2:
        img.set(bx - 1, by, BUCKET_PAL["E"])
    return img


def build_bucket() -> pl.Image:
    return pl.stack_frames([build_bucket_frame(i) for i in range(8)])


# ==========================================================================
# block/xp_fluid.png - 32x512, 16 frames, alpha 178 on every pixel.
#
# Two hand-drawn seamless 32x32 layers: a slow BODY layer of irregular
# wavy streaks (vanilla lava_still's language) and a faster HIGHLIGHT layer
# of short bright glints. Each animation frame is the body rolled down by
# 2px/frame and the highlight rolled down 4 / right 2 px per frame. Both
# speeds divide the 16-frame loop exactly (16*2 = 32 = tile height, 16*4 =
# 64 = 2 tiles, 16*2 = 32 = tile width), so frame 16 -> frame 1 is seamless
# and every frame is just an integer offset of a seamless tile.
# ==========================================================================

M_FLUID_BODY = [   # 32x32, hand-drawn, wraps in x and y
    "bbbbbbbbbbbbbbbbcccccccccccbbbbb",
    "bbbbbbbbbbbbbbbbbbbbbbaaaaaabbbb",
    "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
    "bbbbbbbaaaaaaaaaaabbbbbbbbbbbbbb",
    "bbbbbaaaaaaeeeaaaaaabbbbbbbbbbbb",
    "bbbbbbbbaaaaaaaaabbbbbbbbbbbbbbb",
    "bbbbbbbbbbbbbbbbbbbbbbccbbbbbbbb",
    "bbcccccccbbbbbbbbbbbbbbbbbbbbbbb",
    "cccccccbbbbbbbbbbbbbbbbbbbcccccc",
    "ccccddcccbbbbbbbbbbbbbbbcccccccc",
    "ccccccbbbbbbbbbbbbbbbbbbbbbccccc",
    "bbbaaaaaaabbbbbbbbbbbbbbbbbbbbbb",
    "bbbbbbeebbbbbbbbbbbbbbbbbbbbbbbb",
    "bbbbbbbbbbbaaaaaaaaaaaaabbbbbbbb",
    "bbbbbbbbbaaaaaaeeeaaaaaaaabbbbbb",
    "bbbbbbbbbbbbaaaaaaaaaaabbbbbbbbb",
    "ccbbbbbbbbbbbbbbbbbbbbbbbbbbcccc",
    "cbbbbbbbbbbbbbbbbbbbbbbbbbbbbccc",
    "ccccccccccbbbbbbbbbbbbbbbbbbbccc",
    "ccccddccccccbbbbbbbbbbbbbbbccccc",
    "ccccccccbbbbbbbbbbbbbbbbbbbbbbcc",
    "bbbbbbbbbbbbbbaaaaaaabbbbbbbbbbb",
    "bbbbbbbbbbbbbbbbbbeebbbbbbbbbbbb",
    "bbbbbbaaaaaaaaaaabbbbbbbbbbbbbbb",
    "bbbbaaaaaeeeaaaaaaabbbbbbbbbbbbb",
    "bbbbbbbaaaaaaaaabbbbbbbbbbbbbbbb",
    "bbbbbbbbbbbbbbbbbbbbccccccccbbbb",
    "bbbbbbbbbbbbbbbbbbbbbbccccbbbbbb",
    "bbbbbbbbbbaabbbbbbbbbbbbbbbbbbbb",
    "bbbbcccccccbbbbbbbbbbbbbbbbbbbbb",
    "bbbbbbbbbbbbbbbbcccccccccccbbbbb",
    "bbbbbbbbbbbbbbccccccdddccccccbbb",
]

M_FLUID_GLINT = [   # 32x32, transparent where the body shows through
    ".....ccc..........cccc..........",
    "....ccdcc.........cddc..........",
    ".....ccc...........cc...........",
    "................................",
    "..............ccccc.............",
    ".............ccddcc.............",
    "..............ccc...............",
    "................................",
    "..ccc.....................cccc..",
    ".ccdc.....................cddc..",
    "..cc.......................cc...",
    "................................",
    ".........ccccc..................",
    "........ccddccc.................",
    ".........cccc...................",
    "................................",
    "....................cccc........",
    "...................ccddc........",
    "....................ccc.........",
    "cc.........................ccccc",
    "dc.........................ccccd",
    "c..ccc......................ccc.",
    "..ccdcc...............cccc......",
    "...ccc................cddcc.....",
    ".......................ccc......",
    "................................",
    "..............ccccc.............",
    ".............ccddcc.............",
    "..............ccc...............",
    "................................",
    ".....cccc.......................",
    "....ccddc.......................",
]


def roll(img: pl.Image, dx: int, dy: int) -> pl.Image:
    """Cyclically shift an image by whole pixels (keeps a seamless tile
    seamless - this is the only 'animation' operation used by the fluid)."""
    out = pl.Image.new(img.width, img.height, TRANSPARENT)
    for y in range(img.height):
        for x in range(img.width):
            out.set((x + dx) % img.width, (y + dy) % img.height, img.get(x, y))
    return out


def over(base: pl.Image, top: pl.Image) -> pl.Image:
    """Hard (non-blending) composite: any non-transparent top pixel wins."""
    out = base.copy()
    for y in range(base.height):
        for x in range(base.width):
            c = top.get(x, y)
            if c[3] != 0:
                out.set(x, y, c)
    return out


FLUID_BODY_SPEED = (0, 2)     # (dx, dy) per frame
FLUID_GLINT_SPEED = (2, 4)
FLUID_FRAMES = 16


def build_fluid_frames() -> list[pl.Image]:
    body = pl.from_map(M_FLUID_BODY, FLUID_PAL)
    glint = pl.from_map(M_FLUID_GLINT, FLUID_PAL)
    frames = []
    for i in range(FLUID_FRAMES):
        b = roll(body, FLUID_BODY_SPEED[0] * i, FLUID_BODY_SPEED[1] * i)
        g = roll(glint, FLUID_GLINT_SPEED[0] * i, FLUID_GLINT_SPEED[1] * i)
        frames.append(over(b, g))
    return frames


def build_fluid() -> pl.Image:
    return pl.stack_frames(build_fluid_frames())


# ==========================================================================
# particle/xp_fluid_0..8.png - 16x16 each.
#
# ParticleFluidXP calls Particle#pickSprite(SpriteSet), i.e. each particle
# picks ONE of these nine sprites AT RANDOM when it spawns (they are NOT an
# age-ordered animation), and then tints it by 0xFFFF00 with a +/-20% per
# channel jitter - so the blue channel is multiplied out and a bright
# yellow-green texture renders as a warm XP-yellow spark.
#
# The nine originals are random variants that also run small -> large
# (~4x4 up to ~11x11) and alternate blobs with 4-/8-point sparkles; that
# read is reproduced here, in vanilla particle/glitter_* / spark_* style:
# small hard-pixel sparkles, well inside the 16x16 canvas.
# ==========================================================================

M_PARTICLES = [
    [   # 0 - tiny spark, 3x3
        "bdb",
        "ddd",
        "bdb",
    ],
    [   # 1 - small square mote, 4x4
        "bccb",
        "cddc",
        "cddc",
        "bccb",
    ],
    [   # 2 - small four-point star, 5x5
        "..c..",
        ".ccc.",
        "ccdcc",
        ".ccc.",
        "..c..",
    ],
    [   # 3 - small round blob, 5x5
        ".ccc.",
        "ccdcc",
        "cdddc",
        "ccdcc",
        ".ccc.",
    ],
    [   # 4 - four-point star, 7x7
        "...b...",
        "..bcb..",
        ".bcdcb.",
        "bcdddcb",
        ".bcdcb.",
        "..bcb..",
        "...b...",
    ],
    [   # 5 - wide blob, 8x6
        "..bccb..",
        ".bcddcb.",
        "bcddddcb",
        "bcddddcb",
        ".bcddcb.",
        "..bccb..",
    ],
    [   # 6 - eight-point sparkle, 9x9
        "cc.....cc",
        ".cc...cc.",
        "..cc.cc..",
        "...ccc...",
        "..ccdcc..",
        "...ccc...",
        "..cc.cc..",
        ".cc...cc.",
        "cc.....cc",
    ],
    [   # 7 - tall droplet blob, 9x9
        "...ccc...",
        "..ccccc..",
        ".ccdddcc.",
        "ccdddddcc",
        "cdddddddc",
        "ccdddddcc",
        ".ccdddcc.",
        "..ccccc..",
        "...ccc...",
    ],
    [   # 8 - big sparkle burst, 11x11
        "cc.......cc",
        "ccc.....ccc",
        ".ccc...ccc.",
        "..ccc.ccc..",
        "...ccccc...",
        "..ccdddcc..",
        "...ccccc...",
        "..ccc.ccc..",
        ".ccc...ccc.",
        "ccc.....ccc",
        "cc.......cc",
    ],
]


def build_particle(index: int) -> pl.Image:
    rows = M_PARTICLES[index]
    w, h = len(rows[0]), len(rows)
    img = pl.Image.new(16, 16, TRANSPARENT)
    pl.paste_map(img, (16 - w) // 2, (16 - h) // 2, rows, PARTICLE_PAL)
    return img


# ==========================================================================
# SYMBOLS_16 - separately hand-drawn 16x16 versions of the ten upgrade
# symbols (14x14 of content, transparent background). A later GUI task
# recolours these into flat grey ghost slot icons, so each one is drawn to
# read from its silhouette alone rather than from its shading.
# ==========================================================================

_SYM16_MAPS: dict[str, list[str]] = {
    "collector_range": [
        "................",
        "................",
        ".......33.......",
        "......3322......",
        ".......32.......",
        ".......32.......",
        "...3........2...",
        "..3322....2233..",
        "..3322....2233..",
        "...3........2...",
        ".......32.......",
        ".......32.......",
        "......3222......",
        ".......22.......",
        "................",
        "................",
    ],
    "fan_height": [
        "................",
        "................",
        "................",
        "...3............",
        "..333....332....",
        "...3.....332....",
        "...3...3333222..",
        "...3...3333222..",
        "...3...3332222..",
        "...3.....322....",
        "..333....322....",
        "...3............",
        "................",
        "................",
        "................",
        "................",
    ],
    "fan_range": [
        "................",
        "................",
        "................",
        "................",
        "....332....333..",
        "....332....33...",
        "..3333222..33...",
        "..3333222..33...",
        "..3332222..33...",
        "....322....33...",
        "....322....333..",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    "fan_width": [
        "................",
        "................",
        "......332.......",
        "......332.......",
        "....3333222.....",
        "....3333222.....",
        "....3332222.....",
        "......322.......",
        "......322.......",
        "................",
        "................",
        "...3........2...",
        "..333333222222..",
        "...3........2...",
        "................",
        "................",
    ],
    "arthropods": [
        "................",
        "................",
        "..3..........2..",
        "...3........2...",
        "....3..33..2....",
        "..3..3.33.2..2..",
        "...3...33...2...",
        "....3.3223.3....",
        ".....332233.....",
        "....33322233....",
        "....33322233....",
        ".....332233.....",
        "....2......2....",
        "...2........2...",
        "................",
        "................",
    ],
    "beheading": [
        "................",
        "................",
        "..333333333333..",
        "..33........11..",
        "..33.222222.11..",
        "..33..22222.11..",
        "..33....222.11..",
        "..33........11..",
        "..333333333311..",
        "..332......211..",
        "..332......211..",
        "..332......211..",
        "..332......211..",
        "..333333333311..",
        "................",
        "................",
    ],
    "fire_aspect": [
        "................",
        "................",
        "......1.........",
        "......11...1....",
        ".....111..11....",
        ".....1122.11....",
        ".....122211.....",
        "....1223211.....",
        "...12233211.....",
        "...122333211....",
        "...122333211....",
        "....12332211....",
        ".....122211.....",
        "......1221......",
        "................",
        "................",
    ],
    "looting": [
        "................",
        "................",
        "...3333..3333...",
        "..33333..33333..",
        "..333332233333..",
        "...3332222333...",
        "....32222223....",
        ".....222222.....",
        ".....222222.....",
        "....32222223....",
        "...3332222333...",
        "..333332233333..",
        "..33333..33333..",
        "...3333..3333...",
        "................",
        "................",
    ],
    "sharpness": [
        "................",
        "................",
        "............33..",
        "...........33...",
        "..........33....",
        ".........33.....",
        "........33......",
        "...2...33.......",
        "....2.33........",
        ".....33.........",
        "....2.2.........",
        "...2...2........",
        "..22............",
        "..22............",
        "................",
        "................",
    ],
    "smite": [
        "................",
        "................",
        "....33333322....",
        "...3333333221...",
        "..33..3322..11..",
        "..33..2222..11..",
        "..333222222211..",
        "...332..22211...",
        "...3322222211...",
        "................",
        "...3.2.2.2.11...",
        "...3.2.2.2.11...",
        "....33222211....",
        ".....322211.....",
        "................",
        "................",
    ],
}

SYMBOLS_16: dict[str, pl.Image] = {
    name: pl.from_map(rows, SYM_PAL) for name, rows in _SYM16_MAPS.items()
}


# ==========================================================================
# Self-checks
# ==========================================================================

def _check_map(name: str, rows: list[str], w: int | None = None, h: int | None = None) -> None:
    width = len(rows[0])
    for i, r in enumerate(rows):
        assert len(r) == width, f"{name}: row {i} is {len(r)} chars, expected {width}"
    if w is not None:
        assert width == w, f"{name}: width {width}, expected {w}"
    if h is not None:
        assert len(rows) == h, f"{name}: height {len(rows)}, expected {h}"


def _binary_alpha(img: pl.Image) -> bool:
    return all(c[3] in (0, 255) for c, _n in img.unique_colors())


def _frame_color_counts(img: pl.Image, frame_h: int) -> list[int]:
    return [len(f.unique_colors()) for f in pl.split_frames(img, frame_h)]


def _edge_seam_score(img: pl.Image) -> tuple[float, float, float, float]:
    """Mean abs RGB difference across the wrap seam vs across interior
    neighbours, for columns and rows. A seamless tile has a wrap difference
    in the same ballpark as its interior differences."""
    def col_diff(a: int, b: int) -> float:
        return sum(
            abs(img.get(a, y)[i] - img.get(b, y)[i]) for y in range(img.height) for i in range(3)
        ) / (img.height * 3)

    def row_diff(a: int, b: int) -> float:
        return sum(
            abs(img.get(x, a)[i] - img.get(x, b)[i]) for x in range(img.width) for i in range(3)
        ) / (img.width * 3)

    wrap_x = col_diff(img.width - 1, 0)
    inner_x = sum(col_diff(x, x + 1) for x in range(img.width - 1)) / (img.width - 1)
    wrap_y = row_diff(img.height - 1, 0)
    inner_y = sum(row_diff(y, y + 1) for y in range(img.height - 1)) / (img.height - 1)
    return wrap_x, inner_x, wrap_y, inner_y


def run_checks(items: dict[str, pl.Image], bucket: pl.Image, blade: pl.Image,
               fluid: pl.Image, particles: list[pl.Image]) -> None:
    for name, img in items.items():
        assert (img.width, img.height) == (32, 32), f"{name}: {img.width}x{img.height}"
        n = len(img.unique_colors())
        assert n <= 24, f"{name}: {n} colours (max 24)"
        assert _binary_alpha(img), f"{name}: non-binary alpha"

    assert (blade.width, blade.height) == (32, 32)
    assert len(blade.unique_colors()) <= 24
    assert _binary_alpha(blade), "blade: non-binary alpha"

    assert (bucket.width, bucket.height) == (32, 256), f"bucket {bucket.width}x{bucket.height}"
    bframes = pl.split_frames(bucket, 32)
    assert len(bframes) == 8
    for i, f in enumerate(bframes):
        assert len(f.unique_colors()) <= 24, f"bucket frame {i}: too many colours"
        assert _binary_alpha(f), f"bucket frame {i}: non-binary alpha"
    body0 = [r.replace("L", ".") for r in M_BUCKET]
    for i, f in enumerate(bframes[1:], 1):
        same = all(f.get(x, y) == bframes[0].get(x, y)
                   for y in range(32) for x in range(32) if body0[y][x] != ".")
        assert same, f"bucket frame {i}: body differs from frame 0"

    assert (fluid.width, fluid.height) == (32, 512), f"fluid {fluid.width}x{fluid.height}"
    fframes = pl.split_frames(fluid, 32)
    assert len(fframes) == FLUID_FRAMES
    for i, f in enumerate(fframes):
        cols = f.unique_colors()
        assert len(cols) <= 24, f"fluid frame {i}: {len(cols)} colours"
        assert all(c[3] == FLUID_ALPHA for c, _n in cols), f"fluid frame {i}: alpha != 178"
    # the loop closes: applying one more frame-step to the last frame must
    # reproduce frame 0 exactly (both speeds divide the 16-frame loop).
    assert FLUID_FRAMES * FLUID_BODY_SPEED[1] % 32 == 0
    assert FLUID_FRAMES * FLUID_GLINT_SPEED[1] % 32 == 0
    assert FLUID_FRAMES * FLUID_GLINT_SPEED[0] % 32 == 0
    # each frame is exactly an integer roll of the hand-drawn tiles
    body = pl.from_map(M_FLUID_BODY, FLUID_PAL)
    glint = pl.from_map(M_FLUID_GLINT, FLUID_PAL)
    for i, f in enumerate(fframes):
        want = over(roll(body, FLUID_BODY_SPEED[0] * i, FLUID_BODY_SPEED[1] * i),
                    roll(glint, FLUID_GLINT_SPEED[0] * i, FLUID_GLINT_SPEED[1] * i))
        assert all(f.get(x, y) == want.get(x, y) for y in range(32) for x in range(32)), \
            f"fluid frame {i} is not an integer roll of the tile"
    # statistical wrap check on frame 0 (rolls preserve it for every frame)
    wx, ix, wy, iy = _edge_seam_score(fframes[0])
    assert wx <= ix * 2.0 + 1.0, f"fluid: x wrap seam {wx:.2f} vs interior {ix:.2f}"
    assert wy <= iy * 2.0 + 1.0, f"fluid: y wrap seam {wy:.2f} vs interior {iy:.2f}"

    for i, p in enumerate(particles):
        assert (p.width, p.height) == (16, 16), f"particle {i}: {p.width}x{p.height}"
        assert len(p.unique_colors()) <= 24
        xs = [x for y in range(16) for x in range(16) if p.get(x, y)[3] != 0]
        ys = [y for y in range(16) for x in range(16) if p.get(x, y)[3] != 0]
        bw, bh = max(xs) - min(xs) + 1, max(ys) - min(ys) + 1
        assert bw <= 12 and bh <= 12, f"particle {i}: footprint {bw}x{bh} too big"

    for name, img in SYMBOLS_16.items():
        assert (img.width, img.height) == (16, 16), f"SYMBOLS_16[{name}]"
        xs = [x for y in range(16) for x in range(16) if img.get(x, y)[3] != 0]
        ys = [y for y in range(16) for x in range(16) if img.get(x, y)[3] != 0]
        bw, bh = max(xs) - min(xs) + 1, max(ys) - min(ys) + 1
        assert bw <= 14 and bh <= 14, f"SYMBOLS_16[{name}]: content {bw}x{bh} (max 14x14)"


# map sanity at import time (cheap, no I/O)
for _n, _m in (("M_COLLECTOR", M_COLLECTOR), ("M_ROTOR", M_ROTOR), ("M_VARROW", M_VARROW),
               ("M_HARROW", M_HARROW), ("M_ARC_L", M_ARC_L), ("M_SPIDER", M_SPIDER),
               ("M_GUILLOTINE", M_GUILLOTINE), ("M_FIRE", M_FIRE), ("M_CLOVER", M_CLOVER),
               ("M_SWORD", M_SWORD), ("M_SKULL", M_SKULL)):
    _check_map(_n, _m)
_check_map("M_BLADE", M_BLADE, 32, 32)
_check_map("M_BUCKET", M_BUCKET, 32, 32)
_check_map("M_FLUID_BODY", M_FLUID_BODY, 32, 32)
_check_map("M_FLUID_GLINT", M_FLUID_GLINT, 32, 32)
for _n, _m in _SYM16_MAPS.items():
    _check_map(f"SYMBOLS_16[{_n}]", _m, 16, 16)


# ==========================================================================
# Previews
# ==========================================================================

OUT_ITEM_NAMES = sorted(UPGRADE_ITEMS) + ["xp_fluid_bucket", "grindwheel_blade"]


def _checkerboarded(img: pl.Image, factor: int):
    import preview as pv
    s = img.scale_nearest(factor)
    canvas = pl.Image.new(s.width, s.height, TRANSPARENT)
    pv.draw_checkerboard(canvas, 0, 0, s.width, s.height, cell=max(4, factor))
    canvas.blit(s, 0, 0, alpha_aware=True)
    return canvas


def build_previews(items, bucket, blade, fluid, particles) -> None:
    import preview as pv
    PREVIEW.mkdir(parents=True, exist_ok=True)

    # ---- r3_items_sheet.png : 8x grid + 1x/2x readability rows ----------
    big = []
    for name in sorted(items):
        big.append((_checkerboarded(items[name], 8), name))
    big.append((_checkerboarded(blade, 8), "blade"))
    for i, f in enumerate(pl.split_frames(bucket, 32)):
        big.append((_checkerboarded(f, 8), f"bucket_f{i}"))
    pv.build_grid_sheet(big, PREVIEW / "_r3_big.png", columns=5)

    small = []
    for name in sorted(items):
        small.append((_checkerboarded(items[name], 1), f"{name}_1x"))
        small.append((_checkerboarded(items[name], 2), f"{name}_2x"))
    small.append((_checkerboarded(blade, 1), "blade_1x"))
    small.append((_checkerboarded(blade, 2), "blade_2x"))
    small.append((_checkerboarded(pl.split_frames(bucket, 32)[0], 1), "bucket_1x"))
    small.append((_checkerboarded(pl.split_frames(bucket, 32)[0], 2), "bucket_2x"))
    pv.build_grid_sheet(small, PREVIEW / "_r3_small.png", columns=12)

    a = pl.load_png(PREVIEW / "_r3_big.png")
    b = pl.load_png(PREVIEW / "_r3_small.png")
    w = max(a.width, b.width)
    sheet = pl.Image.new(w, a.height + b.height, pl.hex("#2B2B2B"))
    sheet.blit(a, 0, 0, alpha_aware=False)
    sheet.blit(b, 0, a.height, alpha_aware=False)
    sheet.save(PREVIEW / "r3_items_sheet.png")
    (PREVIEW / "_r3_big.png").unlink()
    (PREVIEW / "_r3_small.png").unlink()
    print(f"wrote {PREVIEW / 'r3_items_sheet.png'}")

    # ---- r3_symbols16_sheet.png ----------------------------------------
    flat = dict(SYM_PAL)
    for ch in "123":
        flat[ch] = pal.STONE[4]
    for ch in "gGW":
        flat[ch] = pal.STONE[4]
    flat["o"] = flat["k"] = pal.DARK_METAL[1]
    s16 = []
    for name, rows in _SYM16_MAPS.items():
        gold = pl.from_map(rows, SYM_PAL).scale_nearest(10)
        ghost = pl.from_map(rows, flat).scale_nearest(5)
        cell = pl.Image.new(gold.width + ghost.width + 8, gold.height, PLATE_MID)
        cell.blit(gold, 0, 0, alpha_aware=True)
        cell.blit(ghost, gold.width + 8, 0, alpha_aware=True)
        s16.append((cell, name))
    pv.build_grid_sheet(s16, PREVIEW / "r3_symbols16_sheet.png", columns=5)

    # ---- r3_fluid_tiled.png : 3x3 of frame 1 at 8x ----------------------
    f0 = pl.split_frames(fluid, 32)[0]
    tiled = f0.tile(3, 3).scale_nearest(8)          # 768x768
    canvas = pl.Image.new(tiled.width, tiled.height + 12, pl.hex("#2B2B2B"))
    pv.draw_checkerboard(canvas, 0, 0, tiled.width, tiled.height, cell=16)
    canvas.blit(tiled, 0, 0, alpha_aware=True)
    pv.draw_text(canvas, 4, tiled.height + 2, "XP_FLUID FRAME 1 3X3 TILED 8X",
                 pl.hex("#FFFFFF"), scale=1)
    canvas.save(PREVIEW / "r3_fluid_tiled.png")
    print(f"wrote {PREVIEW / 'r3_fluid_tiled.png'}")

    # ---- r3_fluid_frames.png : all 16 frames ---------------------------
    ff = [(_checkerboarded(f, 5), f"F{i}") for i, f in enumerate(pl.split_frames(fluid, 32))]
    pv.build_grid_sheet(ff, PREVIEW / "r3_fluid_frames.png", columns=8)

    # ---- r3_particle_frames.png ----------------------------------------
    pf = [(_checkerboarded(p, 12), f"P{i}") for i, p in enumerate(particles)]
    pf += [(_checkerboarded(p, 3), f"P{i}_3X") for i, p in enumerate(particles)]
    pv.build_grid_sheet(pf, PREVIEW / "r3_particle_frames.png", columns=9)

    # ---- r3_compare.png : git HEAD vs new ------------------------------
    import subprocess
    old_dir = PREVIEW / "old_r3"
    new_dir = PREVIEW / "new_r3"
    rels = ([f"item/{n}.png" for n in OUT_ITEM_NAMES]
            + ["block/xp_fluid.png"]
            + [f"particle/xp_fluid_{i}.png" for i in range(9)])
    ok = True
    for rel in rels:
        dst = old_dir / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        if dst.exists():
            continue
        try:
            data = subprocess.run(
                ["git", "show",
                 f"HEAD:src/main/resources/assets/obscuras_mob_grinder/textures/{rel}"],
                cwd=ROOT, capture_output=True, check=True).stdout
            dst.write_bytes(data)
        except Exception as exc:                       # pragma: no cover
            print(f"  (skipping old {rel}: {exc})")
            ok = False
    for rel in rels:
        dst = new_dir / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        src = TEX / rel
        if src.exists():
            dst.write_bytes(src.read_bytes())
    if ok:
        pv.main(["compare", str(PREVIEW / "r3_compare.png"), str(old_dir), str(new_dir)])


# ==========================================================================
# main
# ==========================================================================

def main() -> None:
    items = {name: build_upgrade(name) for name in UPGRADE_ITEMS}
    blade = build_blade()
    bucket = build_bucket()
    fluid = build_fluid()
    particles = [build_particle(i) for i in range(9)]

    run_checks(items, bucket, blade, fluid, particles)

    (TEX / "item").mkdir(parents=True, exist_ok=True)
    (TEX / "block").mkdir(parents=True, exist_ok=True)
    (TEX / "particle").mkdir(parents=True, exist_ok=True)

    for name, img in items.items():
        img.save(TEX / "item" / f"{name}.png")
    blade.save(TEX / "item" / "grindwheel_blade.png")
    bucket.save(TEX / "item" / "xp_fluid_bucket.png")
    (TEX / "item" / "xp_fluid_bucket.png.mcmeta").write_text(
        '{ "animation": { "frametime": 4, "interpolate": true } }\n', encoding="utf-8", newline="\n")
    fluid.save(TEX / "block" / "xp_fluid.png")
    for i, p in enumerate(particles):
        p.save(TEX / "particle" / f"xp_fluid_{i}.png")

    n = len(items) + 2 + 1 + len(particles)
    print(f"wrote {n} textures under {TEX}")

    build_previews(items, bucket, blade, fluid, particles)


if __name__ == "__main__":
    main()
