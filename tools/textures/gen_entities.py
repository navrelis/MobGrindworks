"""Draws the entity texture sheets of the renderer-only parts (grindwheel wheels and collector connectors).

The model layers in the Java renderers declare half the image size, so one model unit (1 px)
is 2 texels. Every region below is the box unfold of one cuboid at its texOffs (u, v):

        v          [down dx*dz][up dx*dz]
        v+dz  [west dz*dy][north dx*dy][east dz*dy][south dx*dy]
              u
"""

from __future__ import annotations

from pathlib import Path

import palette as pal
import pixlib as pl

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/obscuras_mob_grinder/textures/tiles"


def faces(u, v, dx, dy, dz):
    """Texel rectangles (x, y, w, h) of a cuboid's six faces; sizes and texOffs in px."""
    u, v, dx, dy, dz = (int(n * 2) for n in (u, v, dx, dy, dz))
    return {
        "down": (u + dz, v, dx, dz),
        "up": (u + dz + dx, v, dx, dz),
        "west": (u, v + dz, dz, dy),
        "north": (u + dz, v + dz, dx, dy),
        "east": (u + dz + dx, v + dz, dz, dy),
        "south": (u + 2 * dz + dx, v + dz, dx, dy),
    }


def bevel(img, rect, light, body, dark):
    """A flat face: light from the top left."""
    x, y, w, h = rect
    img.fill_rect(x, y, w, h, body)
    img.hline(x, y, w, light)
    img.vline(x, y, h, light)
    img.hline(x, y + h - 1, w, dark)
    img.vline(x + w - 1, y, h, dark)


def cuboid(img, box, light, body, dark):
    rects = faces(*box)
    for rect in rects.values():
        bevel(img, rect, light, body, dark)
    return rects


def flecks(img, rect, spots, color):
    x, y, w, h = rect
    for dx, dy in spots:
        if dx + 2 <= w - 1 and dy + 1 <= h - 1:
            img.hline(x + dx, y + dy, 2, color)


def wheels():
    img = pl.Image.new(128, 64)
    stone, iron, dark = pal.STONE, pal.IRON, pal.ANVIL
    chip = iron[6]

    # The two wheel boxes; both wheels share them. West and east are the round faces.
    for box in ((0, 0, 3.5, 7, 7), (22, 0, 3, 7, 7)):
        rects = cuboid(img, box, stone[5], stone[3], stone[1])
        for name, rect in rects.items():
            x, y, w, h = rect
            if name in ("west", "east"):
                img.rect_outline(x + 2, y + 2, w - 4, h - 4, stone[2])
                flecks(img, rect, ((3, 4), (9, 10), (4, 10)), stone[1])
                flecks(img, rect, ((8, 3), (3, 8)), stone[6])
                # One spoke from the hub to the rim: without it the turning is invisible.
                img.fill_rect(x + 6, y + 1, 2, 5, dark[0])
                img.fill_rect(x + 6, y + 1, 2, 2, chip)
            else:
                flecks(img, rect, ((2, 2), (3, 7), (1, 11), (4, 4)), stone[1])
                flecks(img, rect, ((1, 5), (4, 9)), stone[6])
        x, y, w, h = rects["up"]
        img.fill_rect(x + 2, y + 2, 3, 2, chip)

    cuboid(img, (44, 0, 2, 4, 4), dark[5], dark[3], dark[0])  # grit collar
    for x, y, w, h in faces(44, 0, 2, 4, 4).values():
        flecks(img, (x, y, w, h), ((1, 2), (1, 5)), stone[4])

    for name, rect in cuboid(img, (44, 10, 1, 3, 3), iron[6], iron[3], iron[1]).items():  # hub caps
        if name in ("west", "east"):
            x, y, w, h = rect
            img.fill_rect(x + 2, y + 2, 2, 2, iron[1])
            img.set(x + 2, y + 2, iron[6])

    cuboid(img, (0, 16, 12, 2, 2), iron[4], iron[2], iron[1])  # shaft
    return img


def connector(flanges, ramp):
    """Duct plus flange boxes; the band colour tells the two connectors apart."""
    img = pl.Image.new(64, 32)
    metal = pal.DARK_METAL

    duct = cuboid(img, (0, 0, 3, 5, 3), metal[6], metal[4], metal[1])
    for name in ("west", "north", "east", "south"):
        x, y, w, h = duct[name]
        bevel(img, (x, y + 3, w, 4), ramp[2], ramp[1], ramp[0])

    for box in flanges:
        for name, rect in cuboid(img, box, pal.IRON[4], pal.IRON[2], pal.IRON[1]).items():
            x, y, w, h = rect
            if name in ("west", "north", "east", "south"):
                img.fill_rect(x, y, w, h, ramp[1])
                img.hline(x, y, w, ramp[2])
            elif w > 4 and h > 4:
                img.rect_outline(x + 2, y + 2, w - 4, h - 4, ramp[1])
    return img


def sheets():
    blue = (pal.LAPIS_BLUE[1], pal.LAPIS_BLUE[5], pal.LAPIS_BLUE[6])
    green = (pal.EMERALD[0], pal.EMERALD[2], pal.EMERALD[4])
    return {
        "mob_grindwheel_wheels.png": wheels(),
        "vacuum_collector_item_connector.png": connector(((0, 8, 6, 1, 6),), blue),
        "vacuum_collector_fluid_connector.png": connector(((0, 8, 6, 1, 4), (12, 0, 4, 1, 1)), green),
    }


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, img in sheets().items():
        img.save(OUT / name)
        print(f"wrote {OUT / name}")


if __name__ == "__main__":
    main()
