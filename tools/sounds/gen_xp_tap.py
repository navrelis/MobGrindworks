"""Synthesises xp_tap.ogg: a small brass valve being turned (rising squeak, then a soft stop click).

Run from anywhere: py tools/sounds/gen_xp_tap.py  (needs ffmpeg). Standard library only.
"""
import math
import pathlib
import random
import struct
import subprocess

RATE = 44100
LENGTH = 0.40
SQUEAK = 0.30
CLICK = 0.32

OUT = pathlib.Path(__file__).resolve().parents[2] / "src/main/resources/assets/obscuras_mob_grinder/sounds/xp_tap.ogg"


def samples():
    noise = random.Random(7)
    phase = 0.0

    for i in range(int(RATE * LENGTH)):
        t = i / RATE
        value = 0.0

        if t < SQUEAK:
            # Rising pitch with a fast wobble; high partials, since the game plays it an octave down.
            pitch = 1700 + 1500 * (t / SQUEAK) ** 1.5 + 60 * math.sin(2 * math.pi * 31 * t)
            phase += 2 * math.pi * pitch / RATE
            envelope = min(1.0, t / 0.02) * min(1.0, (SQUEAK - t) / 0.04)
            stick = 0.75 + 0.25 * math.sin(2 * math.pi * 47 * t)
            tone = math.sin(phase) + 0.5 * math.sin(2.76 * phase) + 0.25 * math.sin(5.4 * phase)
            value += envelope * stick * (0.28 * tone + 0.03 * noise.uniform(-1, 1))

        if t >= CLICK:
            since = t - CLICK
            body = math.sin(2 * math.pi * 1150 * since) + 0.6 * math.sin(2 * math.pi * 2900 * since)
            value += math.exp(-since / 0.008) * (0.35 * body + 0.2 * noise.uniform(-1, 1))

        yield max(-1.0, min(1.0, value))


def main():
    pcm = b"".join(struct.pack("<h", int(s * 32767)) for s in samples())
    OUT.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1", str(OUT)], input=pcm, check=True)


if __name__ == "__main__":
    main()
