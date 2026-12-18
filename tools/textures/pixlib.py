"""
pixlib.py - stdlib-only PNG + pixel-art authoring toolkit.

Part of the Mob Grindworks texture toolchain (tools/textures/).
Not shipped in the mod jar. Python 3.14, standard library only
(zlib, struct, pathlib - no Pillow, no third-party deps, no network).

Provides:
  - A PNG reader that decodes 8-bit greyscale, greyscale+alpha, RGB,
    RGBA and palette/indexed PNGs (incl. tRNS transparency), all five
    PNG filter types, non-interlaced only.
  - A PNG writer that always emits deterministic 8-bit RGBA truecolour
    PNGs (filter type "None" on every scanline, zlib level 9) so that
    re-running a generator script twice yields byte-identical files.
  - An `Image` class with small drawing/editing primitives aimed at
    hand-authoring pixel art from ASCII maps.
  - Colour helpers (`hex`, `shade`, `hue_shift`) for building small,
    hand-picked palettes (no procedural gradients/ramps by design).
  - Animation helpers (`stack_frames` / `split_frames`) for building
    and splitting vertical animation strips.

See STYLE.md for the art style this toolkit is meant to support, and
example_gen.py for a complete, runnable example of authoring a texture.
"""

from __future__ import annotations

import colorsys
import struct
import zlib
from pathlib import Path
from typing import Iterable, Sequence

Color = tuple[int, int, int, int]

PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


# --------------------------------------------------------------------------
# Errors
# --------------------------------------------------------------------------

class PngError(ValueError):
    """Raised for anything wrong with a PNG file we tried to read."""


class PixMapError(ValueError):
    """Raised for malformed ASCII pixel maps passed to from_map/paste_map."""


# --------------------------------------------------------------------------
# PNG reading
# --------------------------------------------------------------------------

def _read_chunks(data: bytes):
    """Yield (chunk_type: str, chunk_data: bytes) for every chunk in a PNG."""
    if data[:8] != PNG_SIGNATURE:
        raise PngError("not a PNG file (bad signature)")
    pos = 8
    n = len(data)
    while pos < n:
        if pos + 8 > n:
            raise PngError(f"truncated PNG at offset {pos} (chunk header)")
        length = struct.unpack(">I", data[pos:pos + 4])[0]
        ctype = data[pos + 4:pos + 8].decode("ascii", errors="replace")
        start = pos + 8
        end = start + length
        if end + 4 > n:
            raise PngError(f"truncated PNG chunk {ctype!r} at offset {pos}")
        cdata = data[start:end]
        crc_stored = struct.unpack(">I", data[end:end + 4])[0]
        crc_calc = zlib.crc32(data[pos + 4:end]) & 0xFFFFFFFF
        if crc_stored != crc_calc:
            raise PngError(f"CRC mismatch in chunk {ctype!r} at offset {pos}")
        yield ctype, cdata
        pos = end + 4
        if ctype == "IEND":
            break


def _paeth(a: int, b: int, c: int) -> int:
    p = a + b - c
    pa = abs(p - a)
    pb = abs(p - b)
    pc = abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    if pb <= pc:
        return b
    return c


def _unfilter(raw: bytes, width: int, height: int, bpp: int, stride: int) -> bytearray:
    """Reverse the per-scanline PNG filters. `stride` = bytes per unfiltered row."""
    out = bytearray(height * stride)
    row_bytes = stride  # bytes of pixel data per row (post bit-unpacking is separate)
    expected_len = height * (1 + row_bytes)
    if len(raw) < expected_len:
        raise PngError(
            f"decompressed IDAT too short: got {len(raw)} bytes, "
            f"expected {expected_len} (w={width} h={height} bpp={bpp} stride={stride})"
        )
    prev = bytearray(row_bytes)
    pos = 0
    for y in range(height):
        ftype = raw[pos]
        pos += 1
        cur = bytearray(raw[pos:pos + row_bytes])
        pos += row_bytes
        if ftype == 0:  # None
            pass
        elif ftype == 1:  # Sub
            for i in range(row_bytes):
                a = cur[i - bpp] if i >= bpp else 0
                cur[i] = (cur[i] + a) & 0xFF
        elif ftype == 2:  # Up
            for i in range(row_bytes):
                cur[i] = (cur[i] + prev[i]) & 0xFF
        elif ftype == 3:  # Average
            for i in range(row_bytes):
                a = cur[i - bpp] if i >= bpp else 0
                b = prev[i]
                cur[i] = (cur[i] + ((a + b) >> 1)) & 0xFF
        elif ftype == 4:  # Paeth
            for i in range(row_bytes):
                a = cur[i - bpp] if i >= bpp else 0
                b = prev[i]
                c = prev[i - bpp] if i >= bpp else 0
                cur[i] = (cur[i] + _paeth(a, b, c)) & 0xFF
        else:
            raise PngError(f"unknown PNG filter type {ftype} on row {y}")
        out[y * row_bytes:(y + 1) * row_bytes] = cur
        prev = cur
    return out


def _unpack_samples(row: bytes, width: int, channels: int, bitdepth: int) -> list[int]:
    """Unpack one unfiltered row into `width * channels` integer samples."""
    if bitdepth == 8:
        return list(row[:width * channels])
    if bitdepth == 16:
        # Reduce to 8-bit by taking the high byte of each 16-bit sample.
        vals = []
        for i in range(width * channels):
            vals.append(row[i * 2])
        return vals
    if bitdepth in (1, 2, 4):
        max_val = (1 << bitdepth) - 1
        scale = 255 // max_val if max_val else 0
        vals = []
        n_samples = width * channels
        bits_per_byte = 8 // bitdepth
        for i in range(n_samples):
            byte_index = i // bits_per_byte
            shift = 8 - bitdepth - (i % bits_per_byte) * bitdepth
            v = (row[byte_index] >> shift) & max_val
            vals.append(v)
        return vals, scale  # type: ignore[return-value]
    raise PngError(f"unsupported bit depth {bitdepth}")


def load_png_bytes(data: bytes) -> "Image":
    """Decode raw PNG file bytes into an Image (always stored as RGBA)."""
    ihdr = None
    palette: list[tuple[int, int, int]] = []
    trns: bytes | None = None
    idat = bytearray()

    for ctype, cdata in _read_chunks(data):
        if ctype == "IHDR":
            (width, height, bitdepth, colortype, comp, filt, interlace) = struct.unpack(
                ">IIBBBBB", cdata
            )
            ihdr = (width, height, bitdepth, colortype, comp, filt, interlace)
        elif ctype == "PLTE":
            if len(cdata) % 3 != 0:
                raise PngError("PLTE chunk length not a multiple of 3")
            palette = [tuple(cdata[i:i + 3]) for i in range(0, len(cdata), 3)]  # type: ignore
        elif ctype == "tRNS":
            trns = cdata
        elif ctype == "IDAT":
            idat += cdata
        # ancillary chunks (gAMA, pHYs, tEXt, ...) are ignored

    if ihdr is None:
        raise PngError("missing IHDR chunk")
    width, height, bitdepth, colortype, comp, filt, interlace = ihdr
    if comp != 0:
        raise PngError(f"unsupported PNG compression method {comp}")
    if filt != 0:
        raise PngError(f"unsupported PNG filter method {filt}")
    if interlace != 0:
        raise PngError("interlaced PNGs are not supported (Adam7)")

    channels_by_type = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}
    if colortype not in channels_by_type:
        raise PngError(f"unsupported PNG color type {colortype}")
    channels = channels_by_type[colortype]

    if bitdepth not in (1, 2, 4, 8, 16):
        raise PngError(f"unsupported PNG bit depth {bitdepth}")
    if colortype in (2, 4, 6) and bitdepth not in (8, 16):
        raise PngError(f"color type {colortype} requires bit depth 8 or 16, got {bitdepth}")

    try:
        raw = zlib.decompress(bytes(idat))
    except zlib.error as e:
        raise PngError(f"failed to zlib-decompress IDAT: {e}") from e

    bits_per_pixel = channels * bitdepth
    stride = (width * bits_per_pixel + 7) // 8
    bpp_bytes = max(1, bits_per_pixel // 8)

    unfiltered = _unfilter(raw, width, height, bpp_bytes, stride)

    pixels = bytearray(width * height * 4)

    def alpha_for_palette_index(idx: int) -> int:
        if trns is not None and idx < len(trns):
            return trns[idx]
        return 255

    for y in range(height):
        row = unfiltered[y * stride:(y + 1) * stride]
        if bitdepth in (1, 2, 4):
            unpacked = _unpack_samples(bytes(row), width, channels, bitdepth)
            samples, scale = unpacked  # type: ignore[misc]
        else:
            samples = _unpack_samples(bytes(row), width, channels, bitdepth)
            scale = None

        base = y * width * 4
        if colortype == 0:  # greyscale
            key = None
            if trns is not None and len(trns) >= 2:
                key = struct.unpack(">H", trns[0:2])[0] if bitdepth == 16 else trns[1]
            for x in range(width):
                g = samples[x]
                g8 = g * scale if scale else g
                is_key = key is not None and g == key
                off = base + x * 4
                pixels[off:off + 4] = bytes((g8, g8, g8, 0 if is_key else 255))
        elif colortype == 2:  # RGB
            key = None
            if trns is not None and len(trns) >= 6:
                if bitdepth == 16:
                    key = struct.unpack(">HHH", trns[0:6])
                else:
                    key = (trns[1], trns[3], trns[5])
            for x in range(width):
                r, g, b = samples[x * 3], samples[x * 3 + 1], samples[x * 3 + 2]
                is_key = key is not None and (r, g, b) == tuple(key)
                off = base + x * 4
                pixels[off:off + 4] = bytes((r, g, b, 0 if is_key else 255))
        elif colortype == 3:  # palette
            for x in range(width):
                idx = samples[x]
                if idx >= len(palette):
                    raise PngError(f"palette index {idx} out of range (palette size {len(palette)})")
                r, g, b = palette[idx]
                off = base + x * 4
                pixels[off:off + 4] = bytes((r, g, b, alpha_for_palette_index(idx)))
        elif colortype == 4:  # grey+alpha
            for x in range(width):
                g, a = samples[x * 2], samples[x * 2 + 1]
                g8 = g * scale if scale else g
                a8 = a * scale if scale else a
                off = base + x * 4
                pixels[off:off + 4] = bytes((g8, g8, g8, a8))
        elif colortype == 6:  # RGBA
            for x in range(width):
                off = base + x * 4
                s = x * 4
                pixels[off:off + 4] = bytes(samples[s:s + 4])

    return Image(width, height, pixels)


def load_png(path: str | Path) -> "Image":
    data = Path(path).read_bytes()
    try:
        return load_png_bytes(data)
    except PngError as e:
        raise PngError(f"{path}: {e}") from e


# --------------------------------------------------------------------------
# PNG writing (always 8-bit RGBA, deterministic)
# --------------------------------------------------------------------------

def _chunk(ctype: bytes, data: bytes) -> bytes:
    return (
        struct.pack(">I", len(data))
        + ctype
        + data
        + struct.pack(">I", zlib.crc32(ctype + data) & 0xFFFFFFFF)
    )


def save_png_bytes(img: "Image") -> bytes:
    """Encode an Image as a deterministic 8-bit RGBA PNG (filter type None)."""
    w, h = img.width, img.height
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)

    stride = w * 4
    raw = bytearray(h * (1 + stride))
    for y in range(h):
        row_start = y * (1 + stride)
        raw[row_start] = 0  # filter type None
        raw[row_start + 1:row_start + 1 + stride] = img.pixels[y * stride:(y + 1) * stride]

    compressed = zlib.compress(bytes(raw), 9)

    out = bytearray()
    out += PNG_SIGNATURE
    out += _chunk(b"IHDR", ihdr)
    out += _chunk(b"IDAT", compressed)
    out += _chunk(b"IEND", b"")
    return bytes(out)


def save_png(img: "Image", path: str | Path) -> None:
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(save_png_bytes(img))


# --------------------------------------------------------------------------
# Colour helpers
# --------------------------------------------------------------------------

def hex(code: str) -> Color:  # noqa: A001 - intentionally shadows builtin, like PIL's ImageColor
    """Parse '#RRGGBB' or '#RRGGBBAA' (leading '#' optional) into an RGBA tuple."""
    s = code.lstrip("#")
    if len(s) == 6:
        r, g, b = (int(s[i:i + 2], 16) for i in (0, 2, 4))
        return (r, g, b, 255)
    if len(s) == 8:
        r, g, b, a = (int(s[i:i + 2], 16) for i in (0, 2, 4, 6))
        return (r, g, b, a)
    raise ValueError(f"bad hex color: {code!r} (expected #RRGGBB or #RRGGBBAA)")


def _clamp8(v: float) -> int:
    return 0 if v < 0 else 255 if v > 255 else int(round(v))


def shade(color: Color, factor: float) -> Color:
    """Scale RGB brightness by `factor` (e.g. 0.7 = darker, 1.3 = lighter). Alpha kept."""
    r, g, b, a = color
    return (_clamp8(r * factor), _clamp8(g * factor), _clamp8(b * factor), a)


def hue_shift(color: Color, deg: float = 0.0, sat_mul: float = 1.0, val_mul: float = 1.0) -> Color:
    """Shift hue by `deg` degrees and scale saturation/value. Aid for hand-picking
    ramps (e.g. cooler+more-saturated shadows, warmer+less-saturated highlights)."""
    r, g, b, a = color
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    h = (h + deg / 360.0) % 1.0
    s = min(1.0, max(0.0, s * sat_mul))
    v = min(1.0, max(0.0, v * val_mul))
    r2, g2, b2 = colorsys.hsv_to_rgb(h, s, v)
    return (_clamp8(r2 * 255), _clamp8(g2 * 255), _clamp8(b2 * 255), a)


# --------------------------------------------------------------------------
# Image class
# --------------------------------------------------------------------------

class Image:
    __slots__ = ("width", "height", "pixels")

    def __init__(self, width: int, height: int, pixels: bytearray | bytes | None = None):
        if width <= 0 or height <= 0:
            raise ValueError(f"bad image size {width}x{height}")
        self.width = width
        self.height = height
        if pixels is None:
            self.pixels = bytearray(width * height * 4)
        else:
            pixels = bytearray(pixels)
            if len(pixels) != width * height * 4:
                raise ValueError(
                    f"pixel buffer length {len(pixels)} does not match {width}x{height}x4"
                )
            self.pixels = pixels

    # -- construction -----------------------------------------------------

    @staticmethod
    def new(w: int, h: int, fill: Color = (0, 0, 0, 0)) -> "Image":
        img = Image(w, h)
        img.fill_rect(0, 0, w, h, fill)
        return img

    def copy(self) -> "Image":
        return Image(self.width, self.height, bytearray(self.pixels))

    # -- pixel access -------------------------------------------------------

    def _check_xy(self, x: int, y: int) -> None:
        if not (0 <= x < self.width and 0 <= y < self.height):
            raise IndexError(f"pixel ({x},{y}) out of bounds for {self.width}x{self.height} image")

    def get(self, x: int, y: int) -> Color:
        self._check_xy(x, y)
        i = (y * self.width + x) * 4
        p = self.pixels
        return (p[i], p[i + 1], p[i + 2], p[i + 3])

    def set(self, x: int, y: int, color: Color) -> None:
        if not (0 <= x < self.width and 0 <= y < self.height):
            return  # silently clip, like most pixel-art primitives do
        i = (y * self.width + x) * 4
        r, g, b, a = color
        self.pixels[i:i + 4] = bytes((r, g, b, a))

    # -- primitives ---------------------------------------------------------

    def fill_rect(self, x: int, y: int, w: int, h: int, color: Color) -> None:
        r, g, b, a = color
        px = bytes((r, g, b, a))
        x0, y0 = max(0, x), max(0, y)
        x1, y1 = min(self.width, x + w), min(self.height, y + h)
        for yy in range(y0, y1):
            row = (yy * self.width + x0) * 4
            n = x1 - x0
            self.pixels[row:row + n * 4] = px * n

    def rect_outline(self, x: int, y: int, w: int, h: int, color: Color, thickness: int = 1) -> None:
        for t in range(thickness):
            self.hline(x + t, y + t, w - 2 * t, color)
            self.hline(x + t, y + h - 1 - t, w - 2 * t, color)
            self.vline(x + t, y + t, h - 2 * t, color)
            self.vline(x + w - 1 - t, y + t, h - 2 * t, color)

    def hline(self, x: int, y: int, length: int, color: Color) -> None:
        if length <= 0:
            return
        self.fill_rect(x, y, length, 1, color)

    def vline(self, x: int, y: int, length: int, color: Color) -> None:
        if length <= 0:
            return
        self.fill_rect(x, y, 1, length, color)

    def blit(self, src: "Image", x: int, y: int, alpha_aware: bool = True) -> None:
        """Paste `src` onto self at (x, y). If alpha_aware, alpha=0 src pixels are
        skipped and partial alpha is composited (source-over); otherwise pixels are
        copied verbatim (including transparency)."""
        for sy in range(src.height):
            dy = y + sy
            if not (0 <= dy < self.height):
                continue
            for sx in range(src.width):
                dx = x + sx
                if not (0 <= dx < self.width):
                    continue
                sr, sg, sb, sa = src.get(sx, sy)
                if not alpha_aware:
                    self.set(dx, dy, (sr, sg, sb, sa))
                    continue
                if sa == 0:
                    continue
                if sa == 255:
                    self.set(dx, dy, (sr, sg, sb, sa))
                    continue
                dr, dg, db, da = self.get(dx, dy)
                a = sa / 255.0
                nr = _clamp8(sr * a + dr * (1 - a))
                ng = _clamp8(sg * a + dg * (1 - a))
                nb = _clamp8(sb * a + db * (1 - a))
                na = _clamp8(sa + da * (1 - a))
                self.set(dx, dy, (nr, ng, nb, na))

    def crop(self, x: int, y: int, w: int, h: int) -> "Image":
        out = Image.new(w, h, (0, 0, 0, 0))
        for yy in range(h):
            sy = y + yy
            if not (0 <= sy < self.height):
                continue
            sx0 = max(0, x)
            sx1 = min(self.width, x + w)
            if sx1 <= sx0:
                continue
            dx0 = sx0 - x
            n = sx1 - sx0
            src_off = (sy * self.width + sx0) * 4
            dst_off = (yy * w + dx0) * 4
            out.pixels[dst_off:dst_off + n * 4] = self.pixels[src_off:src_off + n * 4]
        return out

    def flip_h(self) -> "Image":
        out = Image.new(self.width, self.height, (0, 0, 0, 0))
        for y in range(self.height):
            for x in range(self.width):
                out.set(self.width - 1 - x, y, self.get(x, y))
        return out

    def flip_v(self) -> "Image":
        out = Image.new(self.width, self.height, (0, 0, 0, 0))
        for y in range(self.height):
            row = self.pixels[y * self.width * 4:(y + 1) * self.width * 4]
            out.pixels[(self.height - 1 - y) * self.width * 4:(self.height - y) * self.width * 4] = row
        return out

    def rot90(self, k: int = 1) -> "Image":
        """Rotate 90 degrees counter-clockwise, k times (k may be negative)."""
        k %= 4
        img = self
        for _ in range(k):
            out = Image.new(img.height, img.width, (0, 0, 0, 0))
            for y in range(img.height):
                for x in range(img.width):
                    # ccw: (x, y) -> (y, width-1-x)
                    out.set(y, img.width - 1 - x, img.get(x, y))
            img = out
        return img.copy() if k == 0 else img

    def tile(self, nx: int, ny: int) -> "Image":
        out = Image.new(self.width * nx, self.height * ny, (0, 0, 0, 0))
        for ty in range(ny):
            for tx in range(nx):
                out.blit(self, tx * self.width, ty * self.height, alpha_aware=False)
        return out

    def scale_nearest(self, factor: int) -> "Image":
        if factor <= 0:
            raise ValueError("scale factor must be positive")
        w, h = self.width * factor, self.height * factor
        out = Image(w, h)
        src = self.pixels
        sw = self.width
        for y in range(h):
            sy = y // factor
            src_row = sy * sw * 4
            dst_row = y * w * 4
            for x in range(w):
                sx = x // factor
                out.pixels[dst_row + x * 4:dst_row + x * 4 + 4] = src[src_row + sx * 4:src_row + sx * 4 + 4]
        return out

    def replace_color(self, old: Color, new: Color, tolerance: int = 0) -> None:
        """Replace all pixels equal to (or, with tolerance>0, close to) `old` with `new`."""
        if tolerance == 0:
            old_b = bytes(old)
            new_b = bytes(new)
            p = self.pixels
            for i in range(0, len(p), 4):
                if p[i:i + 4] == old_b:
                    p[i:i + 4] = new_b
        else:
            for y in range(self.height):
                for x in range(self.width):
                    c = self.get(x, y)
                    if all(abs(c[i] - old[i]) <= tolerance for i in range(4)):
                        self.set(x, y, new)

    def unique_colors(self) -> list[tuple[Color, int]]:
        """Return [(color, count), ...] sorted by descending count."""
        counts: dict[Color, int] = {}
        p = self.pixels
        for i in range(0, len(p), 4):
            c = (p[i], p[i + 1], p[i + 2], p[i + 3])
            counts[c] = counts.get(c, 0) + 1
        return sorted(counts.items(), key=lambda kv: (-kv[1], kv[0]))

    # -- I/O ------------------------------------------------------------

    @staticmethod
    def load(path: str | Path) -> "Image":
        return load_png(path)

    def save(self, path: str | Path) -> None:
        save_png(self, path)


# --------------------------------------------------------------------------
# ASCII pixel-map authoring
# --------------------------------------------------------------------------

def from_map(rows: Sequence[str], palette: dict) -> Image:
    """Build an Image from a list of equal-length strings, one char per pixel.

    `palette` maps a character to an RGBA tuple (or a hex string, which is
    converted automatically). '.' and ' ' both mean "transparent" by
    convention and do not need to be present in `palette` (if present,
    their mapping is used instead).
    """
    if not rows:
        raise PixMapError("from_map: rows is empty")
    width = len(rows[0])
    for r, row in enumerate(rows):
        if len(row) != width:
            raise PixMapError(
                f"from_map: row {r} has length {len(row)}, expected {width} "
                f"(row 0 sets the width). Row content: {row!r}"
            )
    img = Image.new(width, len(rows), (0, 0, 0, 0))
    _paint_rows(img, 0, 0, rows, palette)
    return img


def paste_map(img: Image, x: int, y: int, rows: Sequence[str], palette: dict) -> None:
    """Paint an ASCII pixel map onto an existing Image at (x, y)."""
    if not rows:
        raise PixMapError("paste_map: rows is empty")
    width = len(rows[0])
    for r, row in enumerate(rows):
        if len(row) != width:
            raise PixMapError(
                f"paste_map: row {r} has length {len(row)}, expected {width} "
                f"(row 0 sets the width). Row content: {row!r}"
            )
    _paint_rows(img, x, y, rows, palette)


def _resolve_palette_entry(ch: str, palette: dict) -> Color:
    val = palette[ch]
    if isinstance(val, str):
        return hex(val)
    return val


def _paint_rows(img: Image, x0: int, y0: int, rows: Sequence[str], palette: dict) -> None:
    for ry, row in enumerate(rows):
        for rx, ch in enumerate(row):
            if ch in (".", " ") and ch not in palette:
                continue  # transparent by convention, leave as-is
            if ch not in palette:
                raise PixMapError(
                    f"unknown pixel map character {ch!r} at row {ry}, col {rx} "
                    f"(row: {row!r}); add it to the palette dict"
                )
            img.set(x0 + rx, y0 + ry, _resolve_palette_entry(ch, palette))


# --------------------------------------------------------------------------
# Animation helpers
# --------------------------------------------------------------------------

def stack_frames(frames: Iterable[Image]) -> Image:
    """Stack same-width frames into a single vertical animation strip."""
    frames = list(frames)
    if not frames:
        raise ValueError("stack_frames: no frames given")
    w = frames[0].width
    for i, f in enumerate(frames):
        if f.width != w:
            raise ValueError(f"stack_frames: frame {i} has width {f.width}, expected {w}")
    total_h = sum(f.height for f in frames)
    out = Image.new(w, total_h, (0, 0, 0, 0))
    y = 0
    for f in frames:
        out.blit(f, 0, y, alpha_aware=False)
        y += f.height
    return out


def split_frames(img: Image, frame_h: int) -> list[Image]:
    """Split a vertical animation strip into a list of frames of height `frame_h`."""
    if frame_h <= 0 or img.height % frame_h != 0:
        raise ValueError(
            f"split_frames: image height {img.height} is not a multiple of frame_h={frame_h}"
        )
    n = img.height // frame_h
    return [img.crop(0, i * frame_h, img.width, frame_h) for i in range(n)]
