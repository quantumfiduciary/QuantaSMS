from PIL import Image
import os

src = r"D:\APPS\smsapp\Messages-main\Messages-main\graphics\QuantaSMS - Logo.png"
res = r"D:\APPS\smsapp\Messages-main\Messages-main\app\src\main\res"
os.makedirs(os.path.join(res, "drawable-nodpi"), exist_ok=True)

img = Image.open(src).convert("RGBA")
w, h = img.size

# Keep the full logo (mark + wordmark) for the About screen / store listing.
img.save(os.path.join(res, "drawable-nodpi", "ic_quantasms_logo.png"), optimize=True)

# The launcher mark is the quantum "Q" + particle swirl in the top ~66% of the artwork,
# above the "QUANTASMS" wordmark. Crop that band first.
mark = img.crop((0, 0, w, int(h * 0.66)))

# Knock out the near-black background to transparency so the glow floats on the icon background.
THRESH = 22
px = mark.load()
for y in range(mark.height):
    for x in range(mark.width):
        r, g, b, a = px[x, y]
        if r < THRESH and g < THRESH and b < THRESH:
            px[x, y] = (0, 0, 0, 0)

# Tighten to the actual glowing content so the mark isn't off-center or tiny.
bbox = mark.getbbox()
content = mark.crop(bbox) if bbox else mark

# Center the content on a transparent square.
side = max(content.width, content.height)
square = Image.new("RGBA", (side, side), (0, 0, 0, 0))
square.paste(content, ((side - content.width) // 2, (side - content.height) // 2), content)


def compose_foreground(canvas_size, content_fraction):
    canvas = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    target = int(canvas_size * content_fraction)
    scaled = square.resize((target, target), Image.Resampling.LANCZOS)
    offset = (canvas_size - target) // 2
    canvas.paste(scaled, (offset, offset), scaled)
    return canvas


# Adaptive foreground: 432px canvas, content kept within the ~72% safe zone so the mask never clips it.
fg = compose_foreground(432, 0.72)
fg.save(os.path.join(res, "drawable-nodpi", "ic_quantasms_launcher_fg.png"), optimize=True)

# Monochrome (themed icons): white silhouette from the foreground alpha.
mono = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
mono_px = mono.load()
fg_px = fg.load()
for y in range(432):
    for x in range(432):
        a = fg_px[x, y][3]
        if a > 40:
            mono_px[x, y] = (255, 255, 255, a)
mono.save(os.path.join(res, "drawable-nodpi", "ic_quantasms_launcher_mono.png"), optimize=True)

# Legacy square/round mipmaps for pre-API 26 launchers: mark on a solid black tile.
sizes = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}
for folder, size in sizes.items():
    out_dir = os.path.join(res, folder)
    os.makedirs(out_dir, exist_ok=True)
    legacy = Image.new("RGBA", (size, size), (0, 0, 0, 255))
    content_side = int(size * 0.80)
    scaled = square.resize((content_side, content_side), Image.Resampling.LANCZOS)
    legacy.paste(scaled, ((size - content_side) // 2, (size - content_side) // 2), scaled)
    legacy.save(os.path.join(out_dir, "ic_launcher.png"))
    legacy.save(os.path.join(out_dir, "ic_launcher_round.png"))

# Store assets.
fl_dir = r"D:\APPS\smsapp\Messages-main\Messages-main\fastlane\metadata\android\en-US\images"
os.makedirs(fl_dir, exist_ok=True)
Image.new("RGBA", (512, 512), (0, 0, 0, 255)).alpha_composite(
    compose_foreground(512, 0.80)
) or None
store = Image.new("RGBA", (512, 512), (0, 0, 0, 255))
store.alpha_composite(compose_foreground(512, 0.80))
store.convert("RGB").save(os.path.join(fl_dir, "icon.png"), optimize=True)

feature_bg = Image.new("RGB", (1024, 500), (0, 0, 0))
logo_wide = img.resize((500, 500), Image.Resampling.LANCZOS)
feature_bg.paste(logo_wide, (262, 0), logo_wide)
feature_bg.save(os.path.join(fl_dir, "featureGraphic.png"), optimize=True)

print("Generated logo assets OK")
