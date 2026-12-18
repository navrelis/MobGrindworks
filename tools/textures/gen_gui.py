"""Draws the machine screens (textures/gui).

Slot coordinates are those of the menu classes (the 16x16 item area).
"""

from __future__ import annotations

from pathlib import Path

import palette as p
import pixlib as pl

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/obscuras_mob_grinder/textures/gui"
WIDTH = 176

FIELD = pl.hex("#202020")

# Panel corners: B outline, W light, G shade, C face.
CORNER_PALETTE = {".": p.TRANSPARENT, "B": p.GUI_BLACK, "W": p.GUI_SLOT_LIGHT,
                  "G": p.GUI_BORDER_DARK, "C": p.GUI_PANEL}
TOP_LEFT = ["..BB", ".BWW", "BWWW", "BWWW"]
TOP_RIGHT = ["B...", "WB..", "CGB.", "CGGB"]
BOTTOM_LEFT = ["BWWC", ".BWC", "..BG", "...B"]
BOTTOM_RIGHT = ["GGGB", "GGGB", "GGB.", "BB.."]


def panel(img: pl.Image, height: int, left: int = 0, width: int = WIDTH) -> None:
    right = left + width
    img.fill_rect(left, 0, width, height, p.GUI_PANEL)
    img.fill_rect(left, 1, width, 2, p.GUI_SLOT_LIGHT)
    img.fill_rect(left + 1, 0, 2, height, p.GUI_SLOT_LIGHT)
    img.fill_rect(left, height - 3, width, 2, p.GUI_BORDER_DARK)
    img.fill_rect(right - 3, 0, 2, height, p.GUI_BORDER_DARK)
    img.hline(left, 0, width, p.GUI_BLACK)
    img.hline(left, height - 1, width, p.GUI_BLACK)
    img.vline(left, 0, height, p.GUI_BLACK)
    img.vline(right - 1, 0, height, p.GUI_BLACK)
    pl.paste_map(img, left, 0, TOP_LEFT, CORNER_PALETTE)
    pl.paste_map(img, right - 4, 0, TOP_RIGHT, CORNER_PALETTE)
    pl.paste_map(img, left, height - 4, BOTTOM_LEFT, CORNER_PALETTE)
    pl.paste_map(img, right - 4, height - 4, BOTTOM_RIGHT, CORNER_PALETTE)


def sunken(img: pl.Image, x: int, y: int, w: int, h: int, face=p.GUI_SLOT, dark=p.GUI_SLOT_DARK) -> None:
    img.fill_rect(x, y, w, h, face)
    img.hline(x, y, w - 1, dark)
    img.vline(x, y, h - 1, dark)
    img.hline(x + 1, y + h - 1, w - 1, p.GUI_SLOT_LIGHT)
    img.vline(x + w - 1, y + 1, h - 1, p.GUI_SLOT_LIGHT)


def slot(img: pl.Image, x: int, y: int) -> None:
    sunken(img, x - 1, y - 1, 18, 18)


def player_slots(img: pl.Image, main_y: int, hotbar_y: int) -> None:
    for column in range(9):
        for row in range(3):
            slot(img, 8 + column * 18, main_y + row * 18)
        slot(img, 8 + column * 18, hotbar_y)


def disc(img: pl.Image, cx: float, cy: float, radius: float, color) -> None:
    for y in range(int(cy - radius), int(cy + radius) + 1):
        for x in range(int(cx - radius), int(cx + radius) + 1):
            if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= radius ** 2:
                img.set(x, y, color)


def wheel(img: pl.Image, x: int, y: int) -> None:
    """A grinding wheel on its bracket, 32x36."""
    stone, metal = p.STONE, p.DARK_METAL
    cx, cy = x + 16, y + 15
    # bracket behind the wheel
    img.fill_rect(x + 13, y + 26, 6, 8, metal[1])
    img.vline(x + 13, y + 26, 8, metal[2])
    img.fill_rect(x + 6, y + 32, 20, 4, metal[1])
    img.hline(x + 6, y + 32, 20, metal[3])
    img.hline(x + 6, y + 35, 20, metal[0])
    # stone: outline, shaded rim, lit top left
    disc(img, cx, cy, 15, stone[0])
    disc(img, cx, cy, 14, stone[1])
    disc(img, cx - 1, cy - 1, 13, stone[3])
    disc(img, cx, cy, 12, stone[2])
    disc(img, cx, cy, 9, stone[1])
    disc(img, cx, cy, 8, stone[2])
    for fx, fy in ((-6, -4), (3, -7), (6, 2), (-3, 6), (-7, 2), (4, 6)):
        img.hline(cx + fx, cy + fy, 2, stone[1])
    # hub and bolt
    disc(img, cx, cy, 5, metal[0])
    disc(img, cx, cy, 4, metal[2])
    disc(img, cx - 1, cy - 1, 2, metal[3])
    img.fill_rect(cx - 1, cy - 1, 2, 2, metal[1])


def gauge(img: pl.Image) -> None:
    """XP gauge: frame around the 12x52 fill area, quarter ticks to its right."""
    sunken(img, 9, 18, 14, 54)
    for quarter in range(1, 5):
        img.hline(23, 71 - 13 * quarter, 4 if quarter % 2 == 0 else 2, p.GUI_SLOT_DARK)


def grindwheel() -> pl.Image:
    img = pl.Image.new(256, 256)
    panel(img, 166)
    for y in (26, 44):
        for x in (62, 80, 98):
            slot(img, x, y)
    wheel(img, 18, 24)
    wheel(img, 126, 24)
    player_slots(img, 84, 142)
    return img


def fan() -> pl.Image:
    img = pl.Image.new(256, 256)
    panel(img, 166)
    for y in (18, 36, 54):
        slot(img, 44, y)
    player_slots(img, 84, 142)
    return img


def collector() -> pl.Image:
    img = pl.Image.new(256, 256)
    panel(img, 222)
    # filter panel beside it, with its 3x3 ghost slots
    panel(img, 98, 178, 64)
    for row in range(3):
        for column in range(3):
            slot(img, 183 + column * 18, 18 + row * 18)
    gauge(img)
    slot(img, 8, 74)
    for row in range(4):
        for column in range(4):
            slot(img, 30 + column * 18, 18 + row * 18)
    for y in (19, 37, 55):
        sunken(img, 136, y, 20, 14, FIELD, p.GUI_BLACK)
    player_slots(img, 140, 198)
    return img


def bottler() -> pl.Image:
    img = pl.Image.new(256, 256)
    panel(img, 166)
    gauge(img)
    slot(img, 62, 35)
    slot(img, 116, 35)
    # arrow from the empty bottle to the full one
    img.fill_rect(86, 41, 14, 4, p.GUI_SLOT)
    for i in range(8):
        img.vline(100 + i, 36 + i, 14 - 2 * i, p.GUI_SLOT)
    player_slots(img, 84, 142)
    return img


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, draw in (("mob_grindwheel", grindwheel), ("mob_fan", fan), ("vacuum_collector", collector),
                       ("xp_bottler", bottler)):
        pl.save_png(draw(), OUT / f"{name}.png")


if __name__ == "__main__":
    main()
