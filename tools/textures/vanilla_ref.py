"""
vanilla_ref.py - extract vanilla Minecraft 1.21.1 reference textures.

Finds the vanilla client jar in the local Gradle/Loom caches, extracts a
useful subset of vanilla textures into tools/textures/_vanilla_ref/ (an
ignored, never-committed folder - Mojang assets must not be redistributed
in this repo), and writes a palettes.txt summarising the dominant opaque
colours of a curated list of reference textures, for art agents to match
against.

Usage:
    py tools/textures/vanilla_ref.py
    py tools/textures/vanilla_ref.py --jar <path-to-client.jar>   # override search
"""

from __future__ import annotations

import sys
import zipfile
from pathlib import Path

import pixlib as pl

TOOLS_DIR = Path(__file__).resolve().parent
OUT_DIR = TOOLS_DIR / "_vanilla_ref"

# Roots (as they appear inside the jar, under assets/minecraft/) to extract
# wholesale.
EXTRACT_PREFIXES = [
    "assets/minecraft/textures/block/",
    "assets/minecraft/textures/item/",
    "assets/minecraft/textures/gui/container/",
    "assets/minecraft/textures/gui/sprites/container/",
    "assets/minecraft/textures/particle/",
]
EXTRACT_SINGLE_FILES = [
    "assets/minecraft/textures/entity/experience_orb.png",
]

# The "known good" sub-path used to identify a real Minecraft client jar
# among Loom's various intermediary/mapped jars.
PROBE_PATH = "assets/minecraft/textures/block/iron_block.png"

SEARCH_ROOTS = [
    Path.home() / ".gradle" / "caches" / "fabric-loom" / "1.21.1",
    Path(__file__).resolve().parents[2] / ".gradle" / "loom-cache",
]

# Curated list of vanilla textures to summarise into palettes.txt.
# Paths are relative to assets/minecraft/textures/ and without extension
# implies ".png"; entries that don't exist in this MC version are skipped
# with a note (e.g. item/skeleton_skull.png does not exist - the skull is
# a modeled entity, not an item texture).
PALETTE_TEXTURES = [
    "block/iron_block",
    "block/hopper_outside",
    "block/hopper_inside",
    "block/hopper_top",
    "block/cauldron_side",
    "block/cauldron_top",
    "block/anvil",
    "block/smooth_stone",
    "block/stone",
    "block/glass",
    "block/tinted_glass",
    "block/iron_bars",
    "block/piston_side",
    "block/piston_top",
    "block/observer_front",
    "block/dispenser_front",
    "block/blast_furnace_front",
    "block/redstone_block",
    "block/emerald_block",
    "block/slime_block",
    "block/lime_stained_glass",
    "block/water_still",
    "item/experience_bottle",
    "item/bucket",
    "item/water_bucket",
    "item/iron_sword",
    "item/golden_sword",
    "item/iron_ingot",
    "item/paper",
    "item/enchanted_book",
    "item/blaze_powder",
    "item/spider_eye",
    "item/skeleton_skull",
    "entity/experience_orb",
    "gui/container/generic_54",
    "gui/container/hopper",
]

# A ~20-item sample used for the visual contact sheet (subset of the above,
# picked to cover metals / stone / glass / redstone-family / GUI / entity).
SAMPLE_FOR_SHEET = [
    "block/iron_block",
    "block/hopper_outside",
    "block/hopper_inside",
    "block/hopper_top",
    "block/cauldron_side",
    "block/anvil",
    "block/smooth_stone",
    "block/glass",
    "block/tinted_glass",
    "block/iron_bars",
    "block/observer_front",
    "block/blast_furnace_front",
    "block/redstone_block",
    "block/emerald_block",
    "block/slime_block",
    "block/lime_stained_glass",
    "item/experience_bottle",
    "item/iron_sword",
    "item/enchanted_book",
    "entity/experience_orb",
]


def find_client_jar(override: str | None = None) -> Path:
    if override:
        p = Path(override)
        if not p.is_file():
            raise SystemExit(f"--jar path does not exist: {p}")
        return p

    candidates: list[Path] = []
    for root in SEARCH_ROOTS:
        if not root.exists():
            continue
        candidates.extend(root.rglob("*.jar"))

    if not candidates:
        raise SystemExit(
            "vanilla_ref: no .jar files found under any of:\n"
            + "\n".join(f"  {r}" for r in SEARCH_ROOTS)
            + "\nRun a Gradle build/sync at least once so Loom downloads the "
            "client jar, or pass --jar <path> explicitly."
        )

    # Prefer jars whose name suggests the plain client jar (smaller and
    # faster to probe first), but ultimately just pick whichever contains
    # the probe texture.
    def sort_key(p: Path):
        name = p.name.lower()
        preferred = 0 if ("client" in name and "sources" not in name) else 1
        return (preferred, len(name), name)

    for p in sorted(candidates, key=sort_key):
        try:
            with zipfile.ZipFile(p) as z:
                if PROBE_PATH in z.namelist():
                    return p
        except zipfile.BadZipFile:
            continue

    raise SystemExit(
        f"vanilla_ref: found {len(candidates)} jar(s) but none contain "
        f"{PROBE_PATH!r}. Searched:\n" + "\n".join(f"  {r}" for r in SEARCH_ROOTS)
    )


def extract_textures(jar_path: Path, out_dir: Path) -> int:
    out_dir.mkdir(parents=True, exist_ok=True)
    count = 0
    with zipfile.ZipFile(jar_path) as z:
        names = z.namelist()
        wanted = set(EXTRACT_SINGLE_FILES)
        for n in names:
            if not n.startswith("assets/minecraft/textures/"):
                continue
            if any(n.startswith(prefix) for prefix in EXTRACT_PREFIXES):
                wanted.add(n)
        for n in sorted(wanted):
            if n not in names:
                continue
            rel = Path(n).relative_to("assets/minecraft/textures")
            dest = out_dir / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(z.read(n))
            count += 1
    return count


def luminance(c) -> float:
    r, g, b, _a = c
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def summarise_texture(path: Path) -> list[tuple[tuple[int, int, int, int], int]] | None:
    if not path.is_file():
        return None
    img = pl.load_png(path)
    opaque_counts: dict[tuple[int, int, int, int], int] = {}
    for color, count in img.unique_colors():
        if color[3] == 255:
            opaque_counts[color] = opaque_counts.get(color, 0) + count
    if not opaque_counts:
        return None
    top = sorted(opaque_counts.items(), key=lambda kv: -kv[1])[:12]
    top.sort(key=lambda kv: luminance(kv[0]))
    return top


def write_palettes_txt(out_dir: Path) -> Path:
    lines = [
        "# Vanilla reference palettes (Minecraft 1.21.1)",
        "# Generated by tools/textures/vanilla_ref.py - do not hand-edit.",
        "# For each texture: distinct OPAQUE colours, dark -> light, top 12 by pixel count.",
        "",
    ]
    for rel in PALETTE_TEXTURES:
        png_path = out_dir / (rel + ".png")
        top = summarise_texture(png_path)
        lines.append(f"## {rel}")
        if top is None:
            lines.append("  (not found in this Minecraft version - skipped)")
            lines.append("")
            continue
        for (r, g, b, _a), count in top:
            lines.append(f"  #{r:02X}{g:02X}{b:02X}  n={count}")
        lines.append("")
    dest = out_dir / "palettes.txt"
    dest.write_text("\n".join(lines), encoding="utf-8")
    return dest


def main(argv: list[str]) -> int:
    jar_override = None
    if "--jar" in argv:
        i = argv.index("--jar")
        jar_override = argv[i + 1]

    jar_path = find_client_jar(jar_override)
    print(f"Using client jar: {jar_path}")

    n = extract_textures(jar_path, OUT_DIR)
    print(f"Extracted {n} vanilla texture files to {OUT_DIR}")

    palettes_path = write_palettes_txt(OUT_DIR)
    print(f"Wrote {palettes_path}")

    missing = [
        rel for rel in PALETTE_TEXTURES
        if not (OUT_DIR / (rel + ".png")).is_file()
    ]
    if missing:
        print("Note: the following curated textures were not found in this MC version:")
        for m in missing:
            print(f"  - {m}")

    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
