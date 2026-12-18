"""
preview.py - build human-viewable contact sheets from small PNG textures.

The Windows shell does not expand globs, so this script does its own glob
expansion (stdlib `glob` module) and also accepts plain file/directory
paths. Everything is written under tools/textures/_preview/ by default
(never shipped in the mod jar, never committed).

Commands:
    py tools/textures/preview.py sheet <out.png> <file-or-glob-or-dir>...
    py tools/textures/preview.py compare <out.png> <old-dir> <new-dir>
    py tools/textures/preview.py tiled <out.png> <file>
"""

from __future__ import annotations

import glob as globmod
import json
import math
import sys
from pathlib import Path

import pixlib as pl

TOOLS_DIR = Path(__file__).resolve().parent
DEFAULT_OUT_DIR = TOOLS_DIR / "_preview"

TARGET_LONG_SIDE = 256
LABEL_SCALE = 2
CELL_PAD = 10
FRAME_GAP = 4  # gap between animation frames, in upscaled pixels
GRID_GAP = 14  # gap between grid cells

BG_DARK = pl.hex("#2B2B2B")
CHECK_LIGHT = pl.hex("#C8C8C8")
CHECK_DARK = pl.hex("#8C8C8C")
LABEL_COLOR = pl.hex("#FFFFFF")
LABEL_BAD_COLOR = pl.hex("#FF5555")
MISSING_BG = pl.hex("#552222")


# --------------------------------------------------------------------------
# Tiny built-in 5x7 bitmap font (uppercase letters, digits, '_', '.', space)
# --------------------------------------------------------------------------

_FONT_ROWS = {
    "A": [".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "B": ["####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."],
    "C": [".####", "#....", "#....", "#....", "#....", "#....", ".####"],
    "D": ["####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."],
    "E": ["#####", "#....", "#....", "####.", "#....", "#....", "#####"],
    "F": ["#####", "#....", "#....", "####.", "#....", "#....", "#...."],
    "G": [".####", "#....", "#....", "#.###", "#...#", "#...#", ".####"],
    "H": ["#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "I": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"],
    "J": ["..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."],
    "K": ["#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"],
    "L": ["#....", "#....", "#....", "#....", "#....", "#....", "#####"],
    "M": ["#...#", "##.##", "#.#.#", "#...#", "#...#", "#...#", "#...#"],
    "N": ["#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"],
    "O": [".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "P": ["####.", "#...#", "#...#", "####.", "#....", "#....", "#...."],
    "Q": [".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"],
    "R": ["####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"],
    "S": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "T": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."],
    "U": ["#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "V": ["#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."],
    "W": ["#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"],
    "X": ["#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"],
    "Y": ["#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."],
    "Z": ["#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"],
    "0": [".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."],
    "1": ["..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."],
    "2": [".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"],
    "3": [".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."],
    "4": ["...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."],
    "5": ["#####", "#....", "####.", "....#", "....#", "#...#", ".###."],
    "6": ["..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."],
    "7": ["#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."],
    "8": [".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."],
    "9": [".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."],
    "_": [".....", ".....", ".....", ".....", ".....", ".....", "#####"],
    ".": [".....", ".....", ".....", ".....", ".....", ".##..", ".##.."],
    "-": [".....", ".....", ".....", "#####", ".....", ".....", "....."],
    "(": ["..#..", ".#...", "#....", "#....", "#....", ".#...", "..#.."],
    ")": ["..#..", "...#.", "....#", "....#", "....#", "...#.", "..#.."],
    " ": [".....", ".....", ".....", ".....", ".....", ".....", "....."],
}
FONT_W, FONT_H = 5, 7


def draw_text(img: pl.Image, x: int, y: int, text: str, color, scale: int = 1) -> int:
    """Draw text with the built-in bitmap font. Returns the pixel width used."""
    cx = x
    for ch in text.upper():
        rows = _FONT_ROWS.get(ch, _FONT_ROWS[" "])
        for ry, row in enumerate(rows):
            for rx, bit in enumerate(row):
                if bit == "#":
                    img.fill_rect(cx + rx * scale, y + ry * scale, scale, scale, color)
        cx += (FONT_W + 1) * scale
    return cx - x


def text_width(text: str, scale: int = 1) -> int:
    return len(text) * (FONT_W + 1) * scale


# --------------------------------------------------------------------------
# Helpers
# --------------------------------------------------------------------------

def draw_checkerboard(img: pl.Image, x: int, y: int, w: int, h: int, cell: int = 8) -> None:
    for yy in range(0, h, cell):
        for xx in range(0, w, cell):
            parity = ((xx // cell) + (yy // cell)) % 2
            color = CHECK_LIGHT if parity == 0 else CHECK_DARK
            cw = min(cell, w - xx)
            ch = min(cell, h - yy)
            img.fill_rect(x + xx, y + yy, cw, ch, color)


def is_animated(path: Path, img: pl.Image) -> bool:
    if Path(str(path) + ".mcmeta").exists():
        return True
    return img.height % img.width == 0 and img.height > img.width


def scale_factor_for(w: int, h: int, target: int = TARGET_LONG_SIDE) -> int:
    longer = max(w, h)
    factor = max(1, round(target / longer))
    return factor


def build_thumb(path: Path) -> pl.Image:
    """Load a texture and return an upscaled, checkerboard-backed thumbnail
    (first 4 frames side by side if animated)."""
    img = pl.load_png(path)
    if is_animated(path, img):
        frame_h = img.width
        n_frames = img.height // frame_h
        frames = pl.split_frames(img, frame_h)[:min(4, n_frames)]
        factor = scale_factor_for(img.width, frame_h)
        scaled_frames = [f.scale_nearest(factor) for f in frames]
        gap = FRAME_GAP
        total_w = sum(f.width for f in scaled_frames) + gap * (len(scaled_frames) - 1)
        total_h = max(f.height for f in scaled_frames)
        canvas = pl.Image.new(total_w, total_h, (0, 0, 0, 0))
        draw_checkerboard(canvas, 0, 0, total_w, total_h)
        cx = 0
        for f in scaled_frames:
            canvas.blit(f, cx, 0, alpha_aware=True)
            cx += f.width + gap
        return canvas
    else:
        factor = scale_factor_for(img.width, img.height)
        scaled = img.scale_nearest(factor)
        canvas = pl.Image.new(scaled.width, scaled.height, (0, 0, 0, 0))
        draw_checkerboard(canvas, 0, 0, scaled.width, scaled.height)
        canvas.blit(scaled, 0, 0, alpha_aware=True)
        return canvas


def build_grid_sheet(items: list[tuple[pl.Image, str]], out_path: Path, columns: int | None = None) -> None:
    """Lay out (thumb_image, label) items into a grid contact sheet and save it."""
    if not items:
        raise SystemExit("preview: no items to lay out (empty file list)")

    n = len(items)
    if columns is None:
        columns = max(1, min(6, n))
    rows = (n + columns - 1) // columns

    # column widths / row heights based on actual cell content
    col_widths = [0] * columns
    row_heights = [0] * rows
    label_h = FONT_H * LABEL_SCALE + 4
    for i, (thumb, label) in enumerate(items):
        r, c = divmod(i, columns)
        cell_w = max(thumb.width, text_width(label, 1))
        cell_h = thumb.height + label_h
        col_widths[c] = max(col_widths[c], cell_w)
        row_heights[r] = max(row_heights[r], cell_h)

    total_w = sum(col_widths) + GRID_GAP * (columns + 1)
    total_h = sum(row_heights) + GRID_GAP * (rows + 1)

    sheet = pl.Image.new(total_w, total_h, BG_DARK)

    y = GRID_GAP
    for r in range(rows):
        x = GRID_GAP
        for c in range(columns):
            i = r * columns + c
            if i >= n:
                break
            thumb, label = items[i]
            cell_w = col_widths[c]
            cell_h = row_heights[r]
            # center thumbnail horizontally within its column
            tx = x + (cell_w - thumb.width) // 2
            sheet.blit(thumb, tx, y, alpha_aware=True)
            label_y = y + thumb.height + 3
            lx = x + max(0, (cell_w - text_width(label, 1)) // 2)
            draw_text(sheet, lx, label_y, label, LABEL_COLOR, scale=1)
            x += cell_w + GRID_GAP
        y += row_heights[r] + GRID_GAP

    sheet.save(out_path)
    print(f"wrote {out_path}  ({sheet.width}x{sheet.height}, {n} items)")


# --------------------------------------------------------------------------
# Path expansion (manual glob since Windows shells don't do it for us)
# --------------------------------------------------------------------------

def expand_paths(args: list[str]) -> list[Path]:
    out: list[Path] = []
    seen = set()
    for a in args:
        matches: list[Path]
        p = Path(a)
        if any(ch in a for ch in "*?[]"):
            matches = [Path(m) for m in globmod.glob(a, recursive=True)]
        elif p.is_dir():
            matches = sorted(p.rglob("*.png"))
        elif p.is_file():
            matches = [p]
        else:
            matches = [Path(m) for m in globmod.glob(a, recursive=True)]
        for m in sorted(matches):
            if m.suffix.lower() != ".png":
                continue
            key = str(m.resolve())
            if key not in seen:
                seen.add(key)
                out.append(m)
    return out


# --------------------------------------------------------------------------
# Commands
# --------------------------------------------------------------------------

def cmd_sheet(argv: list[str]) -> int:
    if len(argv) < 2:
        raise SystemExit("usage: preview.py sheet <out.png> <file-or-glob-or-dir>...")
    out_path = resolve_out(argv[0])
    files = expand_paths(argv[1:])
    if not files:
        raise SystemExit(f"preview.py sheet: no PNG files matched: {argv[1:]}")
    items = []
    for f in files:
        try:
            thumb = build_thumb(f)
            items.append((thumb, f.name))
        except Exception as e:
            print(f"WARNING: failed to process {f}: {e}", file=sys.stderr)
    build_grid_sheet(items, out_path)
    return 0


def cmd_compare(argv: list[str]) -> int:
    if len(argv) != 3:
        raise SystemExit("usage: preview.py compare <out.png> <old-dir> <new-dir>")
    out_path = resolve_out(argv[0])
    old_dir, new_dir = Path(argv[1]), Path(argv[2])
    old_files = {p.relative_to(old_dir): p for p in old_dir.rglob("*.png")} if old_dir.is_dir() else {}
    new_files = {p.relative_to(new_dir): p for p in new_dir.rglob("*.png")} if new_dir.is_dir() else {}
    rel_paths = sorted(set(old_files) | set(new_files))
    if not rel_paths:
        raise SystemExit(f"preview.py compare: no PNGs found under {old_dir} or {new_dir}")

    items = []
    for rel in rel_paths:
        old_p = old_files.get(rel)
        new_p = new_files.get(rel)
        old_thumb = build_thumb(old_p) if old_p else placeholder_missing()
        new_thumb = build_thumb(new_p) if new_p else placeholder_missing()
        h = max(old_thumb.height, new_thumb.height)
        w = old_thumb.width + FRAME_GAP * 2 + new_thumb.width
        combo = pl.Image.new(w, h, (0, 0, 0, 0))
        combo.blit(old_thumb, 0, 0, alpha_aware=True)
        combo.blit(new_thumb, old_thumb.width + FRAME_GAP * 2, 0, alpha_aware=True)
        label = f"{rel.as_posix()}  (old|new)"
        items.append((combo, label))
    build_grid_sheet(items, out_path, columns=3)
    return 0


def placeholder_missing() -> pl.Image:
    w = h = 64
    img = pl.Image.new(w, h, MISSING_BG)
    draw_text(img, 6, h // 2 - FONT_H // 2, "NONE", LABEL_BAD_COLOR, scale=1)
    return img


def cmd_tiled(argv: list[str]) -> int:
    if len(argv) != 2:
        raise SystemExit("usage: preview.py tiled <out.png> <file>")
    out_path = resolve_out(argv[0])
    file = Path(argv[1])
    if not file.is_file():
        raise SystemExit(f"preview.py tiled: no such file: {file}")
    img = pl.load_png(file)
    if is_animated(file, img):
        frame_h = img.width
        img = pl.split_frames(img, frame_h)[0]
    tiled = img.tile(3, 3)
    factor = scale_factor_for(tiled.width, tiled.height, target=768)
    scaled = tiled.scale_nearest(factor)
    canvas = pl.Image.new(scaled.width, scaled.height + FONT_H + 6, BG_DARK)
    canvas.blit(scaled, 0, 0, alpha_aware=True)
    draw_text(canvas, 4, scaled.height + 3, f"{file.name} (3x3 tiled)", LABEL_COLOR, scale=1)
    canvas.save(out_path)
    print(f"wrote {out_path}  ({canvas.width}x{canvas.height})")
    return 0


# ---------------------------------------------------------------- block preview

ASSETS = TOOLS_DIR.parents[1] / "src/main/resources/assets/obscuras_mob_grinder"
# Face corners as (texture top-left, top-right, bottom-right, bottom-left); 0 = from, 1 = to.
FACE_CORNERS = {
    "north": ("110", "010", "000", "100"), "south": ("011", "111", "101", "001"),
    "west": ("010", "011", "001", "000"), "east": ("111", "110", "100", "101"),
    "up": ("010", "110", "111", "011"), "down": ("001", "101", "100", "000"),
}
FACE_SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "west": 0.62, "east": 0.62}


def load_model(name: str) -> dict:
    return json.loads((ASSETS / "models" / f"{name}.json").read_text(encoding="utf-8"))


def render_model(name: str, yaw: float, size: int = 256, pitch: float = 30) -> pl.Image:
    """Orthographic view like the inventory's: all faces textured from the model JSON."""
    model = load_model("block/" + name)
    textures = {}
    for key, ref in model["textures"].items():
        img = pl.load_png(ASSETS / "textures" / (ref.split(":")[1] + ".png"))
        textures[key] = img.crop(0, 0, img.width, img.width)  # first animation frame
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    scale = size / 27

    def view(p):
        x, y, z = (v - 8 for v in p)
        x, z = x * cy + z * sy, -x * sy + z * cy
        y, z = y * cp - z * sp, y * sp + z * cp
        return size / 2 + x * scale, size / 2 - y * scale, z

    out = pl.Image.new(size, size)
    depth = [-1e9] * (size * size)
    for element in model["elements"]:
        ends = element["from"], element["to"]
        for side, face in element["faces"].items():
            corners = [view([ends[int(b)][i] for i, b in enumerate(c)]) for c in FACE_CORNERS[side]]
            turn = face.get("rotation", 0) // 90
            tl, tr, _, bl = (corners[(i + turn) % 4] for i in range(4))
            ax, ay, bx, by = tr[0] - tl[0], tr[1] - tl[1], bl[0] - tl[0], bl[1] - tl[1]
            det = ax * by - ay * bx
            # front faces run clockwise on screen (y down)
            if (corners[1][0] - corners[0][0]) * (corners[3][1] - corners[0][1]) \
                    - (corners[1][1] - corners[0][1]) * (corners[3][0] - corners[0][0]) <= 1e-6:
                continue
            tex = textures[face["texture"][1:]]
            u0, v0, u1, v1 = (v * tex.width / 16 for v in face["uv"])
            xs, ys = [c[0] for c in corners], [c[1] for c in corners]
            for py in range(max(int(min(ys)), 0), min(int(max(ys)) + 1, size)):
                for px in range(max(int(min(xs)), 0), min(int(max(xs)) + 1, size)):
                    dx, dy = px + 0.5 - tl[0], py + 0.5 - tl[1]
                    s, t = (dx * by - dy * bx) / det, (dy * ax - dx * ay) / det
                    if not (0 <= s < 1 and 0 <= t < 1):
                        continue
                    z = tl[2] + s * (tr[2] - tl[2]) + t * (bl[2] - tl[2])
                    if z <= depth[py * size + px]:
                        continue
                    colour = tex.get(int(u0 + s * (u1 - u0)), int(v0 + t * (v1 - v0)))
                    if colour[3] == 0:
                        continue
                    depth[py * size + px] = z
                    out.set(px, py, pl.shade(colour, FACE_SHADE[side]))
    return out


BLOCK_VIEWS = [
    ("iron_spikes", 225), ("xp_tap", 315), ("xp_tap_open", 315), ("xp_bottler", 225), ("entity_conveyor_belt", 225),
    ("elevator_belt", 225),
    ("small_tank", 225), ("xp_drain_tank", 225), ("large_tank", 225), ("vacuum_collector", 225),
    ("mob_fan", 225), ("mob_fan_on", 225), ("mob_grindwheel", 225),
]


def cmd_blocks(argv: list[str]) -> int:
    if not argv:
        print("usage: preview.py blocks <out.png>")
        return 1
    items = [(render_model(name, yaw), name) for name, yaw in BLOCK_VIEWS]
    out_path = resolve_out(argv[0])
    build_grid_sheet(items, out_path, columns=4)
    print(f"wrote {out_path}")
    return 0


def resolve_out(arg: str) -> Path:
    p = Path(arg)
    if not p.is_absolute() and p.parent == Path("."):
        p = DEFAULT_OUT_DIR / p
    p.parent.mkdir(parents=True, exist_ok=True)
    return p


def main(argv: list[str]) -> int:
    if not argv:
        raise SystemExit(__doc__)
    cmd, rest = argv[0], argv[1:]
    if cmd == "sheet":
        return cmd_sheet(rest)
    if cmd == "compare":
        return cmd_compare(rest)
    if cmd == "tiled":
        return cmd_tiled(rest)
    if cmd == "blocks":
        return cmd_blocks(rest)
    raise SystemExit(f"unknown command {cmd!r}; expected sheet|compare|tiled|blocks")


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
