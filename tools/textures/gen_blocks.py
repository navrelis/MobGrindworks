"""Draws the block textures into textures/block/. Run: py tools/textures/gen_blocks.py

32 texels = 16 model px. Each texture is a small atlas; the region comments give
(x, y, w, h) in texels, which the hand-written models use as UVs (texel / 2).
"""
import math
from pathlib import Path

import pixlib as pl
from palette import (ANVIL, BELT, COPPER_PIPE, DARK_METAL, EMERALD, GLASS, GOLD, IRON,
                     REDSTONE, TRANSPARENT, XP_GREEN)

OUT = (Path(__file__).resolve().parents[2]
       / "src/main/resources/assets/obscuras_mob_grinder/textures/block")

# Not in palette.py: the green-tinted iron that marks the XP Drain Tank's intake.
LOCAL_ACCENTS = {"rim": [pl.hex(c) for c in ("#2F4A38", "#4E7A55", "#6FA06E", "#A5CF92")]}


def new(fill=TRANSPARENT):
    return pl.Image.new(32, 32, fill)


def panel(img, x, y, w, h, base, hi, sh):
    """A flat plate lit from the top left."""
    img.fill_rect(x, y, w, h, base)
    img.hline(x, y + h - 1, w, sh)
    img.vline(x + w - 1, y, h, sh)
    img.hline(x, y, w - 1, hi)
    img.vline(x, y, h - 1, hi)


def rivet(img, x, y, hi, mid, sh):
    img.fill_rect(x, y, 2, 2, mid)
    img.set(x, y, hi)
    img.set(x + 1, y + 1, sh)


def columns(img, x, y, h, colors):
    for i, c in enumerate(colors):
        img.vline(x + i, y, h, c)


def rows(img, x, y, w, colors):
    for i, c in enumerate(colors):
        img.hline(x, y + i, w, c)


def iron_spikes():
    img = new()
    panel(img, 0, 0, 32, 32, DARK_METAL[4], DARK_METAL[6], DARK_METAL[1])
    rows(img, 0, 28, 32, [DARK_METAL[6], DARK_METAL[5], DARK_METAL[4], DARK_METAL[1]])  # plate side
    panel(img, 2, 2, 8, 8, IRON[2], IRON[3], IRON[1])              # collar top
    panel(img, 4, 4, 4, 4, IRON[1], IRON[0], IRON[2])
    rows(img, 2, 12, 8, [IRON[3], IRON[1]])                        # collar side
    for x in (12, 16):                                             # shaft, lower and upper part
        columns(img, x, 2, 8, [IRON[5], IRON[4], IRON[3], IRON[1]])
    columns(img, 22, 2, 8, [IRON[5], IRON[2]])                     # tip
    img.fill_rect(22, 2, 2, 2, IRON[6])
    img.fill_rect(24, 2, 2, 2, IRON[6])                            # tip top
    panel(img, 26, 2, 4, 4, IRON[4], IRON[5], IRON[2])             # shaft top
    return img


def xp_tap():
    c = COPPER_PIPE
    img = new(c[3])
    panel(img, 0, 0, 8, 18, IRON[3], IRON[5], IRON[1])             # wall plate
    for x, y in ((1, 1), (5, 1), (1, 15), (5, 15)):
        rivet(img, x, y, IRON[6], IRON[2], IRON[0])
    columns(img, 8, 0, 18, [IRON[4], IRON[1]])                     # wall plate side
    rows(img, 10, 0, 8, [IRON[5], IRON[4]])                        # wall plate top
    rows(img, 10, 2, 16, [c[6], c[7], c[5], c[3], c[2], c[0]])     # pipe, lengthwise
    for x in (10, 24):
        columns(img, x, 2, 6, [c[2], c[0]])
    panel(img, 10, 8, 6, 6, c[4], c[7], c[0])                      # pipe end
    panel(img, 16, 8, 6, 6, c[4], c[6], c[0])                      # spout mouth
    panel(img, 17, 9, 4, 4, DARK_METAL[0], c[1], c[2])
    columns(img, 26, 0, 11, [c[6], c[7], c[5], c[3], c[2], c[0]])  # spout, upright
    img.hline(26, 8, 6, c[0])
    img.hline(26, 9, 6, c[7])
    panel(img, 22, 8, 4, 4, IRON[3], IRON[5], IRON[1])             # lever metal
    panel(img, 0, 20, 4, 4, REDSTONE[3], REDSTONE[4], REDSTONE[0])  # knob
    return img


def xp_bottler():
    img = new()
    rows(img, 0, 0, 32, [IRON[5], IRON[4], IRON[3], IRON[3], IRON[2], IRON[1]])   # plate side
    for x in (1, 29):
        rivet(img, x, 2, IRON[6], IRON[2], IRON[0])
    img.blit(img.crop(0, 0, 32, 6), 0, 6)                          # front plate, with the XP strip
    img.fill_rect(9, 7, 14, 4, DARK_METAL[1])
    rows(img, 10, 8, 12, [XP_GREEN[3], XP_GREEN[1]])
    panel(img, 0, 12, 24, 20, IRON[3], IRON[5], IRON[1])           # back wall
    img.rect_outline(2, 14, 20, 16, IRON[2])
    for y in (19, 22, 25):
        img.hline(6, y, 12, IRON[1])
        img.hline(6, y + 1, 12, IRON[4])
    columns(img, 24, 12, 20, [IRON[5], IRON[3], IRON[3], IRON[1]])  # post
    return img


def xp_bottler_top():
    img = new()
    panel(img, 0, 0, 32, 32, IRON[3], IRON[5], IRON[1])
    img.rect_outline(3, 3, 26, 26, IRON[2])
    panel(img, 9, 9, 14, 14, IRON[4], IRON[5], IRON[2])            # intake
    panel(img, 11, 11, 10, 10, XP_GREEN[2], XP_GREEN[4], XP_GREEN[0])
    panel(img, 13, 13, 6, 6, DARK_METAL[2], DARK_METAL[0], DARK_METAL[4])
    for x in (1, 29):
        for y in (1, 29):
            rivet(img, x, y, IRON[6], IRON[2], IRON[0])
    return img


def xp_bottler_window():
    """The window pane, and the bottle and nozzle behind it."""
    img = new()
    for x, y, n in ((2, 3, 5), (2, 7, 2), (19, 13, 4)):            # glass streaks
        for i in range(n):
            img.set(x + n - 1 - i, y + i, GLASS[4])
    panel(img, 0, 20, 12, 8, GLASS[2], GLASS[4], GLASS[1])         # bottle side
    panel(img, 1, 22, 10, 5, XP_GREEN[4], XP_GREEN[5], XP_GREEN[2])
    img.vline(2, 21, 5, GLASS[4])
    panel(img, 12, 20, 12, 12, GLASS[3], GLASS[4], GLASS[1])       # bottle shoulder
    panel(img, 15, 23, 6, 6, XP_GREEN[3], XP_GREEN[5], XP_GREEN[1])
    panel(img, 24, 0, 4, 4, GLASS[2], GLASS[4], GLASS[1])          # neck
    panel(img, 28, 0, 4, 4, DARK_METAL[2], DARK_METAL[4], DARK_METAL[0])  # nozzle
    panel(img, 24, 4, 4, 4, XP_GREEN[4], XP_GREEN[5], XP_GREEN[2])  # drop
    panel(img, 24, 8, 8, 8, DARK_METAL[4], DARK_METAL[6], DARK_METAL[1])  # feed pipe
    return img


def belt_top():
    """16 frames; the arrows move towards v = 0 (north on the up face), 1 texel a tick."""
    frames = []
    for i in range(16):
        img = new(BELT[2])
        for y in range(32):
            p = (y + i) % 16
            if p % 8 == 0:
                img.hline(0, y, 32, BELT[1])                       # slat seam
            for x in range(4, 28):
                d = 15 - x if x < 16 else x - 16
                q = (p - 2) % 16 - d
                if d < 8 and 0 <= q < 4:
                    img.set(x, y, (GOLD[5], GOLD[4], GOLD[3], GOLD[1])[q])
        columns(img, 4, 0, 32, [BELT[3], BELT[0]])
        columns(img, 26, 0, 32, [BELT[0], BELT[3]])
        frames.append(img)
    return pl.stack_frames(frames)


def belt_frame():
    img = new(IRON[2])
    rows(img, 0, 0, 32, [IRON[5], IRON[4], IRON[3], IRON[3], IRON[3], IRON[3], IRON[2], IRON[1]])  # rail side
    for x in (3, 11, 19, 27):
        rivet(img, x, 3, IRON[6], IRON[2], IRON[0])
    rows(img, 0, 8, 32, [IRON[5], IRON[4], IRON[4], IRON[2]])      # rail top
    columns(img, 0, 12, 16, [IRON[4], IRON[3], IRON[3], IRON[1]])  # leg
    img.fill_rect(0, 26, 4, 2, IRON[1])                            # foot
    panel(img, 0, 28, 4, 4, IRON[2], IRON[3], IRON[1])             # leg end
    d = DARK_METAL
    rows(img, 4, 12, 24, [d[4], d[6], d[6], d[5], d[4], d[3], d[2], d[0]])  # roller, lengthwise
    panel(img, 4, 20, 6, 8, d[4], d[6], d[1])                      # roller end
    rivet(img, 6, 23, IRON[5], IRON[3], IRON[1])
    img.fill_rect(10, 20, 22, 12, BELT[2])                         # rubber
    for y in (23, 27, 31):
        img.hline(10, y, 22, BELT[1])
    return img


def cap(ring, fill, hi, sh, rivets):
    """A tank cap seen from above; its top `ring` texels double as the cap's side band."""
    img = new(fill)
    panel(img, 0, 0, 32, 32, fill, hi, sh)
    img.rect_outline(ring - 1, ring - 1, 34 - 2 * ring, 34 - 2 * ring, sh)
    img.hline(ring - 1, 32 - ring, 34 - 2 * ring, hi)
    img.vline(32 - ring, ring - 1, 34 - 2 * ring, hi)
    for x, y in rivets:
        rivet(img, x, y, IRON[5] if ring > 4 else IRON[6], sh if ring > 4 else IRON[2], IRON[0])
    return img


def small_tank_frame():
    img = cap(4, IRON[4], IRON[6], IRON[2], [])
    img.fill_rect(4, 4, 24, 24, IRON[3])
    panel(img, 9, 9, 14, 14, IRON[4], IRON[5], IRON[2])            # filler lid
    for x, y in ((11, 11), (19, 11), (11, 19), (19, 19)):
        rivet(img, x, y, IRON[6], IRON[2], IRON[1])
    return img


def large_tank_frame():
    spots = (2, 15, 28)
    img = cap(6, ANVIL[3], pl.hex("#747474"), ANVIL[0],
              [(x, y) for x in spots for y in spots if x in (2, 28) or y in (2, 28)])
    panel(img, 10, 10, 12, 12, ANVIL[4], ANVIL[5], ANVIL[0])       # hatch
    for x, y in ((11, 11), (19, 11), (11, 19), (19, 19)):
        rivet(img, x, y, IRON[3], ANVIL[1], IRON[0])
    return img


def glass(x, y, w, h):
    img = new()
    img.rect_outline(x, y, w, h, GLASS[2])
    img.hline(x, y, w, GLASS[4])
    img.vline(x, y, h, GLASS[4])
    for start, length, color in ((8, 6, GLASS[4]), (12, 4, GLASS[3])):
        for i in range(length):
            img.set(x + start - 5 - i + 2, y + 3 + i, color)
    for i in range(4):
        img.set(x + w - 4 - i, y + h - 7 + i, GLASS[3])
    return img


def drain_top():
    """Seen from above: rim 6 texels wide around a slotted grate."""
    r = LOCAL_ACCENTS["rim"]
    img = new()
    panel(img, 0, 0, 32, 32, r[2], r[3], r[0])
    rows(img, 1, 3, 30, [r[1]])
    img.rect_outline(5, 5, 22, 22, r[0])
    img.fill_rect(6, 6, 20, 20, DARK_METAL[5])
    img.rect_outline(6, 6, 20, 20, DARK_METAL[6])
    for x in (8, 13, 18, 22):
        img.vline(x - 1, 9, 14, DARK_METAL[2])
        img.fill_rect(x, 9, 2, 14, TRANSPARENT)
    return img


def vacuum_collector():
    img = new(IRON[3])
    d = DARK_METAL
    panel(img, 0, 0, 8, 8, d[4], d[6], d[1])                       # core face
    panel(img, 1, 1, 6, 6, d[1], d[0], d[5])
    panel(img, 2, 2, 4, 4, EMERALD[2], EMERALD[4], EMERALD[0])
    img.set(3, 3, EMERALD[5])
    columns(img, 10, 0, 20, [IRON[5], IRON[2]])                    # upright
    rows(img, 14, 0, 16, [IRON[5], IRON[2]])                       # rail
    panel(img, 10, 22, 2, 2, IRON[4], IRON[6], IRON[1])            # post and rail ends
    return img


def fan_casing():
    img = new(IRON[3])
    panel(img, 0, 0, 32, 32, IRON[3], IRON[5], IRON[1])
    img.rect_outline(1, 1, 30, 30, IRON[4])
    img.rect_outline(3, 3, 26, 26, IRON[2])
    for x in (1, 29):
        for y in (1, 29):
            rivet(img, x, y, IRON[6], IRON[2], IRON[0])
    for y in (13, 19):                                             # cooling slits
        img.hline(9, y, 14, IRON[1])
        img.hline(9, y + 1, 14, IRON[4])
    return img


def fan_back():
    img = new(DARK_METAL[1])
    for y in range(6, 27, 5):
        rows(img, 4, y, 24, [IRON[3], IRON[1]])
    img.vline(15, 4, 24, IRON[2])
    img.vline(16, 4, 24, IRON[1])
    img.rect_outline(0, 0, 32, 32, IRON[1])
    img.rect_outline(1, 1, 30, 30, IRON[3])
    img.rect_outline(2, 2, 28, 28, IRON[3])
    img.rect_outline(3, 3, 26, 26, IRON[1])
    img.hline(0, 0, 31, IRON[5])
    img.vline(0, 0, 31, IRON[5])
    for x in (1, 29):
        for y in (1, 29):
            rivet(img, x, y, IRON[6], IRON[2], IRON[0])
    return img


def fan_rotor(phase):
    """Three swept blades; `phase` in degrees (the pattern repeats every 120)."""
    img = new()
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            r = math.hypot(dx, dy)
            if not 2 < r <= 12:
                continue
            a = (math.degrees(math.atan2(dy, dx)) - phase - r * 2) % 120
            if a < 60:
                img.set(x, y, IRON[4] if a < 14 else (IRON[1] if a >= 48 or r > 11 else IRON[2]))
    return img


def grindwheel_base():
    img = new(ANVIL[3])
    d = DARK_METAL
    panel(img, 0, 0, 32, 12, ANVIL[4], pl.hex("#747474"), ANVIL[0])  # bed top, half (mirrored)
    img.fill_rect(4, 4, 24, 6, d[2])                               # grit tray
    img.hline(4, 4, 24, d[0])
    img.vline(4, 4, 6, d[0])
    rows(img, 0, 10, 32, [pl.hex("#747474"), ANVIL[4], ANVIL[3], ANVIL[3], ANVIL[2], ANVIL[0]])  # bed side
    for x in (3, 15, 27):
        rivet(img, x, 12, IRON[3], ANVIL[1], IRON[0])
    panel(img, 0, 16, 8, 16, IRON[2], IRON[4], IRON[0])            # post, broad side
    panel(img, 1, 19, 6, 6, IRON[3], IRON[5], IRON[1])             # bearing
    panel(img, 3, 21, 2, 2, d[0], d[1], d[3])
    rivet(img, 3, 28, IRON[5], IRON[1], IRON[0])
    panel(img, 8, 16, 4, 16, IRON[2], IRON[3], IRON[0])            # post, narrow side
    panel(img, 12, 16, 4, 8, IRON[3], IRON[5], IRON[1])            # post top
    return img


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    textures = {
        "iron_spikes": iron_spikes(),
        "xp_tap": xp_tap(),
        "xp_bottler": xp_bottler(),
        "xp_bottler_top": xp_bottler_top(),
        "xp_bottler_window": xp_bottler_window(),
        "entity_conveyor_belt_top": belt_top(),
        "entity_conveyor_belt_frame": belt_frame(),
        "small_tank_frame": small_tank_frame(),
        "large_tank_frame": large_tank_frame(),
        "tank_glass": glass(4, 4, 24, 24),
        "large_tank_glass": glass(3, 6, 26, 20),
        "xp_drain_tank_top": drain_top(),
        "vacuum_collector": vacuum_collector(),
        "mob_fan_casing": fan_casing(),
        "mob_fan_back": fan_back(),
        "mob_fan_rotor": fan_rotor(0),
        "mob_fan_rotor_on": pl.stack_frames([fan_rotor(i * 20) for i in range(6)]),
        "mob_grindwheel_base": grindwheel_base(),
    }
    for name, img in textures.items():
        img.save(OUT / f"{name}.png")
    animation = {
        "entity_conveyor_belt_top": '{ "animation": { "frametime": 1 } }',
        "mob_fan_rotor_on": '{ "animation": { "frametime": 1 } }',
        "xp_fluid": '{ "animation": { "frametime": 2, "interpolate": true } }',
    }
    for name, meta in animation.items():
        (OUT / f"{name}.png.mcmeta").write_text(meta + "\n", encoding="utf-8", newline="\n")
    print(f"wrote {len(textures)} block textures")


if __name__ == "__main__":
    main()
