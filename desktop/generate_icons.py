from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent
ASSETS = ROOT / "assets"
ASSETS.mkdir(parents=True, exist_ok=True)

SIZE = 1024
ORANGE = "#F97316"
SHADOW = (124, 45, 18, 128)
WHITE = (255, 255, 255, 255)

image = Image.new("RGBA", (SIZE, SIZE), ORANGE)
draw = ImageDraw.Draw(image)

# Match the Android launcher mark: a clean white X with a subtle warm shadow.
lines = [
    ((346, 332), (678, 694)),
    ((678, 332), (346, 694)),
]

for (x1, y1), (x2, y2) in lines:
    draw.line((x1, y1 + 12, x2, y2 + 12), fill=SHADOW, width=104)
    radius = 52
    for x, y in ((x1, y1 + 12), (x2, y2 + 12)):
        draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=SHADOW)

for (x1, y1), (x2, y2) in lines:
    draw.line((x1, y1, x2, y2), fill=WHITE, width=94)
    radius = 47
    for x, y in ((x1, y1), (x2, y2)):
        draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=WHITE)

png_path = ASSETS / "icon.png"
image.save(png_path, format="PNG", optimize=True)

ico_sizes = [(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
image.save(ASSETS / "icon.ico", format="ICO", sizes=ico_sizes)

iconset = ASSETS / "icon.iconset"
iconset.mkdir(exist_ok=True)
for filename, dimension in [
    ("icon_16x16.png", 16),
    ("icon_16x16@2x.png", 32),
    ("icon_32x32.png", 32),
    ("icon_32x32@2x.png", 64),
    ("icon_128x128.png", 128),
    ("icon_128x128@2x.png", 256),
    ("icon_256x256.png", 256),
    ("icon_256x256@2x.png", 512),
    ("icon_512x512.png", 512),
    ("icon_512x512@2x.png", 1024),
]:
    image.resize((dimension, dimension), Image.Resampling.LANCZOS).save(
        iconset / filename, format="PNG", optimize=True
    )

print("Generated XEventHub PNG, ICO, and macOS iconset.")
