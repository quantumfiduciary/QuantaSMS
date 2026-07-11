"""Generate QuantaSMS launcher / store assets from graphics sources."""
from __future__ import annotations

import os
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
GRAPHICS = ROOT / "graphics"
RES = ROOT / "app" / "src" / "main" / "res"
NODPI = RES / "drawable-nodpi"
NODPI.mkdir(parents=True, exist_ok=True)

# Centered Q mark — fits One UI / adaptive-icon masks better than the full wordmark logo.
MARK_SRC = GRAPHICS / "QuantaSMS-transparent-small-Logo.png"
# Full brand lockup for About screen and marketing.
LOGO_SRC = GRAPHICS / "QuantaSMS - Logo.png"
# New messaging mark (glass bubbles) for Play-style listing / graphics/icon.webp.
MESSAGES_ICON_SRC = GRAPHICS / "new-Messages-Icon-02.png"


def knock_out_near_black(image: Image.Image, threshold: int = 24) -> Image.Image:
    px = image.load()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = px[x, y]
            if r < threshold and g < threshold and b < threshold:
                px[x, y] = (0, 0, 0, 0)
    return image


def normalize_square(image: Image.Image) -> Image.Image:
    bbox = image.getbbox()
    content = image.crop(bbox) if bbox else image
    side = max(content.width, content.height)
    square = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    square.paste(content, ((side - content.width) // 2, (side - content.height) // 2), content)
    return square


def compose_foreground(square: Image.Image, canvas_size: int, content_fraction: float) -> Image.Image:
    canvas = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    target = int(canvas_size * content_fraction)
    scaled = square.resize((target, target), Image.Resampling.LANCZOS)
    offset = (canvas_size - target) // 2
    canvas.paste(scaled, (offset, offset), scaled)
    return canvas


def build_mark() -> Image.Image:
    img = Image.open(MARK_SRC).convert("RGBA")
    return normalize_square(knock_out_near_black(img))


def build_messages_mark() -> Image.Image:
    img = Image.open(MESSAGES_ICON_SRC).convert("RGBA")
    return normalize_square(knock_out_near_black(img, threshold=32))


def main() -> None:
    if LOGO_SRC.exists():
        Image.open(LOGO_SRC).convert("RGBA").save(NODPI / "ic_quantasms_logo.png", optimize=True)

    mark = build_mark()
    # 54% keeps the Q fully inside Samsung squircle / circle masks (was 62% with the old crop).
    fg = compose_foreground(mark, 432, 0.54)
    fg.save(NODPI / "ic_quantasms_launcher_fg.png", optimize=True)

    mono = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
    mono_px = mono.load()
    fg_px = fg.load()
    for y in range(432):
        for x in range(432):
            alpha = fg_px[x, y][3]
            if alpha > 40:
                mono_px[x, y] = (255, 255, 255, alpha)
    mono.save(NODPI / "ic_quantasms_launcher_mono.png", optimize=True)

    sizes = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, size in sizes.items():
        out_dir = RES / folder
        out_dir.mkdir(parents=True, exist_ok=True)
        legacy = Image.new("RGBA", (size, size), (0, 0, 0, 255))
        content_side = int(size * 0.68)
        scaled = mark.resize((content_side, content_side), Image.Resampling.LANCZOS)
        legacy.paste(scaled, ((size - content_side) // 2, (size - content_side) // 2), scaled)
        legacy.save(out_dir / "ic_launcher.png")
        legacy.save(out_dir / "ic_launcher_round.png")

    fl_dir = ROOT / "fastlane" / "metadata" / "android" / "en-US" / "images"
    fl_dir.mkdir(parents=True, exist_ok=True)
    if MESSAGES_ICON_SRC.exists():
        messages = build_messages_mark()
        store = Image.new("RGBA", (512, 512), (0, 0, 0, 255))
        store.alpha_composite(compose_foreground(messages, 512, 0.72))
        store.convert("RGB").save(fl_dir / "icon.png", optimize=True)
    else:
        store = Image.new("RGBA", (512, 512), (0, 0, 0, 255))
        store.alpha_composite(compose_foreground(mark, 512, 0.68))
        store.convert("RGB").save(fl_dir / "icon.png", optimize=True)

    feature_src = GRAPHICS / "featureGraphic.png"
    if feature_src.exists():
        Image.open(feature_src).convert("RGB").save(fl_dir / "featureGraphic.png", optimize=True)
    elif LOGO_SRC.exists():
        feature_bg = Image.new("RGB", (1024, 500), (0, 0, 0))
        logo_wide = Image.open(LOGO_SRC).convert("RGBA").resize((500, 500), Image.Resampling.LANCZOS)
        feature_bg.paste(logo_wide, (262, 0), logo_wide)
        feature_bg.save(fl_dir / "featureGraphic.png", optimize=True)

    # Keep graphics/icon.webp in sync with the new messages icon for designers / tooling.
    if MESSAGES_ICON_SRC.exists():
        messages = build_messages_mark()
        webp_canvas = compose_foreground(messages, 256, 0.82)
        webp_canvas.save(GRAPHICS / "icon.webp", format="WEBP", quality=92)

    print("Generated logo assets OK")


if __name__ == "__main__":
    main()
