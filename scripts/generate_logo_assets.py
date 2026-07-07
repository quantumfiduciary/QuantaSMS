from PIL import Image
import os

src = r"D:\APPS\smsapp\Messages-main\Messages-main\graphics\QuantaSMS - Logo.png"
res = r"D:\APPS\smsapp\Messages-main\Messages-main\app\src\main\res"
os.makedirs(os.path.join(res, "drawable-nodpi"), exist_ok=True)

img = Image.open(src).convert("RGBA")
w, h = img.size

full_path = os.path.join(res, "drawable-nodpi", "ic_quantasms_logo.png")
img.save(full_path, optimize=True)

left, top, right, bottom = int(w * 0.05), int(h * 0.02), int(w * 0.95), int(h * 0.56)
icon = img.crop((left, top, right, bottom))

side = max(icon.width, icon.height)
square = Image.new("RGBA", (side, side), (0, 0, 0, 0))
ox = (side - icon.width) // 2
oy = (side - icon.height) // 2
square.paste(icon, (ox, oy))

pixels = square.load()
for y in range(square.height):
    for x in range(square.width):
        r, g, b, a = pixels[x, y]
        if r < 35 and g < 35 and b < 35:
            pixels[x, y] = (0, 0, 0, 0)

fg = square.resize((432, 432), Image.Resampling.LANCZOS)
fg_path = os.path.join(res, "drawable-nodpi", "ic_quantasms_launcher_fg.png")
fg.save(fg_path, optimize=True)

mono = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
mono_px = mono.load()
fg_px = fg.load()
for y in range(432):
    for x in range(432):
        r, g, b, a = fg_px[x, y]
        if a > 40:
            mono_px[x, y] = (255, 255, 255, a)
mono_path = os.path.join(res, "drawable-nodpi", "ic_quantasms_launcher_mono.png")
mono.save(mono_path, optimize=True)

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
    fg_small = square.resize((int(size * 0.82), int(size * 0.82)), Image.Resampling.LANCZOS)
    legacy.paste(fg_small, ((size - fg_small.width) // 2, (size - fg_small.height) // 2), fg_small)
    legacy.save(os.path.join(out_dir, "ic_launcher.png"))
    legacy.save(os.path.join(out_dir, "ic_launcher_round.png"))

fl_dir = r"D:\APPS\smsapp\Messages-main\Messages-main\fastlane\metadata\android\en-US\images"
os.makedirs(fl_dir, exist_ok=True)
store = img.resize((512, 512), Image.Resampling.LANCZOS)
store.save(os.path.join(fl_dir, "icon.png"), optimize=True)
feature_bg = Image.new("RGB", (1024, 500), (0, 0, 0))
logo_wide = img.resize((500, 500), Image.Resampling.LANCZOS)
feature_bg.paste(logo_wide, (262, 0))
feature_bg.save(os.path.join(fl_dir, "featureGraphic.png"), optimize=True)

print("Generated logo assets OK")
