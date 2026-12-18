"""
validate.py - check the mod's art: texture sizes against the file table below,
plus blockstates and block/item models (references,
one variant per state, no overlapping faces on one plane, UVs inside 0..16).
Model bounds that differ from the Java getShape are listed, not failed.

Usage:
    py tools/textures/validate.py [--blocks] [--dir <textures-dir>]

--blocks limits the texture table to textures/block.
Exit code: 1 on a missing or wrong-size texture or a model error, else 0.
Colour count, alpha and "gradient smell" are warnings only.
"""

from __future__ import annotations

import itertools
import json
import sys
from pathlib import Path

import pixlib as pl

TOOLS_DIR = Path(__file__).resolve().parent
DEFAULT_TEX_DIR = (
    TOOLS_DIR.parents[1]
    / "src" / "main" / "resources" / "assets" / "obscuras_mob_grinder" / "textures"
)

# --------------------------------------------------------------------------
# Expectation table: relative path (posix, forward slashes) -> (width, height),
# the mod's texture file table.
# --------------------------------------------------------------------------

def build_expectations() -> dict[str, tuple[int, int]]:
    exp: dict[str, tuple[int, int]] = {}
    for n in ("mob_grindwheel_base", "small_tank_frame", "tank_glass", "xp_drain_tank_top",
              "large_tank_frame", "large_tank_glass", "vacuum_collector", "xp_tap", "xp_bottler", "xp_bottler_top", "xp_bottler_window", "iron_spikes",
              "mob_fan_casing", "mob_fan_back", "mob_fan_rotor", "entity_conveyor_belt_frame"):
        exp[f"block/{n}.png"] = (32, 32)
    exp["block/xp_fluid.png"] = (32, 512)
    exp["block/mob_fan_rotor_on.png"] = (32, 192)
    exp["block/entity_conveyor_belt_top.png"] = (32, 512)
    for n in ("grindwheel_sharpness_upgrade", "grindwheel_looting_upgrade",
              "grindwheel_fire_aspect_upgrade", "grindwheel_smite_upgrade",
              "grindwheel_arthropods_upgrade", "grindwheel_beheading_upgrade", "fan_range_upgrade",
              "fan_width_upgrade", "fan_height_upgrade", "collector_range_upgrade", "grindwheel_blade"):
        exp[f"item/{n}.png"] = (32, 32)
    exp["item/xp_fluid_bucket.png"] = (32, 256)
    for i in range(9):
        exp[f"particle/xp_fluid_{i}.png"] = (16, 16)
    for n in ("mob_grindwheel", "mob_fan", "vacuum_collector", "xp_bottler"):
        exp[f"gui/{n}.png"] = (256, 256)
    exp["tiles/mob_grindwheel_wheels.png"] = (128, 64)
    exp["tiles/vacuum_collector_item_connector.png"] = (64, 32)
    exp["tiles/vacuum_collector_fluid_connector.png"] = (64, 32)
    return exp


# Files allowed to have non-binary (not 0/255) alpha without a warning.
def alpha_allowed(rel: str) -> bool:
    return rel.startswith(("particle/", "gui/")) or rel in (
        "block/xp_fluid.png", "block/tank_glass.png", "block/large_tank_glass.png")


# --------------------------------------------------------------------------
# Blockstates and block/item models
# --------------------------------------------------------------------------

ASSETS = DEFAULT_TEX_DIR.parent
NS = "obscuras_mob_grinder:"
ALL = ("down", "up", "north", "south", "west", "east")
HORIZONTAL = ("north", "south", "west", "east")
BOOL = ("false", "true")

# block -> state properties, as in the block classes
STATES = {
    "mob_grindwheel": {"facing": ALL, "powered": BOOL},
    "mob_fan": {"facing": ALL, "powered": BOOL},
    "xp_tap": {"facing": ALL, "powered": BOOL},
    "xp_bottler": {"facing": HORIZONTAL},
    "iron_spikes": {"facing": ALL},
    "entity_conveyor_belt": {"facing": HORIZONTAL},
    "elevator_belt": {"facing": HORIZONTAL},
    "small_tank": {}, "large_tank": {}, "xp_drain_tank": {}, "vacuum_collector": {}, "xp_fluid": {},
}


def box(*v):
    return v


# getShape of the block classes per facing (None: no facing / same for all)
SHAPES = {
    "mob_grindwheel": {"up": box(0, 0, 2, 16, 13, 14), "down": box(0, 3, 2, 16, 16, 14),
                       "north": box(0, 2, 3, 16, 14, 16), "south": box(0, 2, 0, 16, 14, 13),
                       "west": box(3, 2, 0, 16, 14, 16), "east": box(0, 2, 0, 13, 14, 16)},
    "xp_tap": {"south": box(4, 6, 0, 12, 16, 9), "west": box(7, 6, 4, 16, 16, 12),
               "east": box(0, 6, 4, 9, 16, 12), "north": box(4, 6, 7, 12, 16, 16)},
    "xp_bottler": {None: box(0, 0, 0, 16, 16, 16)},
    "iron_spikes": {f: box(1, 1, 1, 15, 15, 15) for f in ALL},
    "entity_conveyor_belt": {f: box(0, 0, 0, 16, 14, 16) for f in HORIZONTAL},
    "elevator_belt": {"north": box(0, 0, 13, 16, 16, 16), "south": box(0, 0, 0, 16, 16, 3),
                      "west": box(13, 0, 0, 16, 16, 16), "east": box(0, 0, 0, 3, 16, 16)},
    "vacuum_collector": {None: box(3, 3, 3, 13, 13, 13)},
    "mob_fan": {f: box(0, 0, 0, 16, 16, 16) for f in ALL},
    "small_tank": {None: box(0, 0, 0, 16, 16, 16)},
    "large_tank": {None: box(0, 0, 0, 16, 16, 16)},
    "xp_drain_tank": {None: box(0, 0, 0, 16, 16, 16)},
}


def read_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def resolve(ref: str, kind: str, suffix: str) -> bool:
    """True if the reference is vanilla's or points to a file of this mod."""
    return not ref.startswith(NS) or (ASSETS / kind / (ref[len(NS):] + suffix)).is_file()


def rotate(point, x: int, y: int):
    """Blockstate rotation: x first (up -> north), then y (north -> east)."""
    px, py, pz = (v - 8 for v in point)
    for _ in range(x // 90 % 4):
        py, pz = pz, -py
    for _ in range(y // 90 % 4):
        px, pz = -pz, px
    return px + 8, py + 8, pz + 8


def check_model(path: Path, errors: list[str]) -> None:
    name = path.relative_to(ASSETS / "models").as_posix()
    model = read_json(path)
    textures = model.get("textures", {})
    if not resolve(model.get("parent", ""), "models", ".json"):
        errors.append(f"{name}: parent {model['parent']} missing")
    for ref in textures.values():
        if not ref.startswith("#") and not resolve(ref, "textures", ".png"):
            errors.append(f"{name}: texture {ref} missing")
    faces = []  # (direction, plane, rectangle, element index)
    for index, element in enumerate(model.get("elements", [])):
        lo, hi = element["from"], element["to"]
        for side, face in element["faces"].items():
            if face["texture"][1:] not in textures:
                errors.append(f"{name}: element {index} {side} uses unknown {face['texture']}")
            if not all(0 <= v <= 16 for v in face.get("uv", [])):
                errors.append(f"{name}: element {index} {side} uv {face['uv']} outside 0..16")
            axis = {"west": 0, "east": 0, "down": 1, "up": 1, "north": 2, "south": 2}[side]
            plane = lo[axis] if side in ("west", "down", "north") else hi[axis]
            rect = [(lo[i], hi[i]) for i in range(3) if i != axis]
            for other_side, other_plane, other, other_index in faces:
                if other_side == side and other_plane == plane and all(
                        min(a[1], b[1]) > max(a[0], b[0]) for a, b in zip(rect, other)):
                    errors.append(f"{name}: elements {other_index} and {index} overlap on {side} = {plane}")
            faces.append((side, plane, rect, index))


def check_assets() -> tuple[list[str], list[str]]:
    errors: list[str] = []
    notes: list[str] = []
    for path in sorted((ASSETS / "models").rglob("*.json")):
        check_model(path, errors)
    for block, properties in STATES.items():
        path = ASSETS / "blockstates" / f"{block}.json"
        if not path.is_file():
            errors.append(f"blockstates/{block}.json missing")
            continue
        variants = read_json(path)["variants"]
        for values in itertools.product(*properties.values()):
            state = dict(zip(properties, values))
            matches = [v for key, v in variants.items() if all(
                state.get(k) == val for k, val in (p.split("=") for p in key.split(",") if p))]
            if len(matches) != 1:
                errors.append(f"{block} {state}: {len(matches)} variants")
                continue
            variant = matches[0]
            if not resolve(variant["model"], "models", ".json"):
                errors.append(f"{block}: model {variant['model']} missing")
                continue
            shapes = SHAPES.get(block)
            shape = shapes and (shapes.get(state.get("facing")) or shapes.get(None))
            if not shape:
                continue
            model = read_json(ASSETS / "models" / (variant["model"][len(NS):] + ".json"))
            points = [rotate(e[end], variant.get("x", 0), variant.get("y", 0))
                      for e in model["elements"] for end in ("from", "to")]
            bounds = tuple(min(p[i] for p in points) for i in range(3)) \
                + tuple(max(p[i] for p in points) for i in range(3))
            if bounds != shape:
                fmt = lambda b: ",".join(f"{v:g}" for v in b)
                if state.get("powered") == "true":
                    continue
                note = f"{block} facing={state.get('facing', '-')}: model {fmt(bounds)}, getShape {fmt(shape)}"
                notes.append(note)
    for block in STATES:
        if block != "xp_fluid" and not (ASSETS / "models" / "item" / f"{block}.json").is_file():
            errors.append(f"models/item/{block}.json missing")
    return errors, notes


GRADIENT_SMELL_THRESHOLD = 48


def analyze(path: Path) -> dict:
    img = pl.load_png(path)
    colors = img.unique_colors()
    opaque_colors = [c for c, _n in colors if c[3] == 255]
    non_binary_alpha = any(c[3] not in (0, 255) for c, _n in colors)
    gradient_smell = (
        img.width == 32 and img.height == 32 and len(opaque_colors) > GRADIENT_SMELL_THRESHOLD
    )
    return {
        "width": img.width,
        "height": img.height,
        "num_colors": len(colors),
        "num_opaque_colors": len(opaque_colors),
        "non_binary_alpha": non_binary_alpha,
        "gradient_smell": gradient_smell,
    }


def main(argv: list[str]) -> int:
    tex_dir = DEFAULT_TEX_DIR
    if "--dir" in argv:
        i = argv.index("--dir")
        tex_dir = Path(argv[i + 1])

    expectations = build_expectations()
    blocks_only = "--blocks" in argv
    if blocks_only:
        expectations = {k: v for k, v in expectations.items() if k.startswith("block/")}

    rows = []
    had_size_error = False

    for rel, (exp_w, exp_h) in expectations.items():
        path = tex_dir / rel
        if not path.is_file():
            rows.append((rel, f"{exp_w}x{exp_h}", "MISSING", "MISSING", "-", "-", "-"))
            had_size_error = True
            continue
        try:
            info = analyze(path)
        except Exception as e:
            rows.append((rel, f"{exp_w}x{exp_h}", "?", f"ERROR: {e}", "-", "-", "-"))
            had_size_error = True
            continue

        actual = f"{info['width']}x{info['height']}"
        expected = f"{exp_w}x{exp_h}"
        size_ok = info["width"] == exp_w and info["height"] == exp_h
        status = "OK" if size_ok else "SIZE MISMATCH"
        if not size_ok:
            had_size_error = True

        alpha_flag = "-"
        if info["non_binary_alpha"] and not alpha_allowed(rel):
            alpha_flag = "WARN non-binary alpha"
        elif info["non_binary_alpha"]:
            alpha_flag = "ok (allow-listed)"

        smell_flag = "GRADIENT SMELL" if info["gradient_smell"] else "-"

        rows.append((rel, expected, actual, status, str(info["num_colors"]), alpha_flag, smell_flag))

    # extra files present on disk but not in the expectation table
    extra = []
    if tex_dir.is_dir():
        known = set(expectations.keys())
        for p in sorted((tex_dir / "block" if blocks_only else tex_dir).rglob("*.png")):
            rel = p.relative_to(tex_dir).as_posix()
            if rel not in known:
                extra.append(rel)

    headers = ["file", "expected", "actual", "status", "#colors", "alpha", "gradient"]
    col_widths = [len(h) for h in headers]
    for row in rows:
        for i, cell in enumerate(row):
            col_widths[i] = max(col_widths[i], len(cell))

    def fmt_row(cells):
        return "  ".join(c.ljust(col_widths[i]) for i, c in enumerate(cells))

    print(f"Texture validation against REMASTER targets  (dir: {tex_dir})")
    print()
    print(fmt_row(headers))
    print(fmt_row(["-" * w for w in col_widths]))
    for row in rows:
        print(fmt_row(row))

    n_ok = sum(1 for r in rows if r[3] == "OK")
    n_mismatch = sum(1 for r in rows if r[3] == "SIZE MISMATCH")
    n_missing = sum(1 for r in rows if r[3] == "MISSING")
    n_warn_alpha = sum(1 for r in rows if r[5].startswith("WARN"))
    n_smell = sum(1 for r in rows if r[6] == "GRADIENT SMELL")

    print()
    print(
        f"Summary: {len(rows)} expected files - {n_ok} OK, {n_mismatch} size mismatch, "
        f"{n_missing} missing, {n_warn_alpha} alpha warnings, {n_smell} gradient-smell warnings"
    )
    if extra:
        print(f"\nNote: {len(extra)} file(s) on disk are not in the expectation table:")
        for e in extra:
            print(f"  - {e}")

    errors, notes = check_assets()
    print(f"\nBlockstates and models: {len(errors)} errors")
    for line in errors:
        print(f"  - {line}")
    if notes:
        print(f"\nModel bounds that differ from getShape ({len(notes)}, informational):")
        for line in notes:
            print(f"  - {line}")

    return 1 if had_size_error or errors else 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
