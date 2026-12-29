from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "packaging" / "icons" / "AppIcon.png"
TARGET = ROOT / "packaging" / "icons" / "AppIcon.ico"
SIZES = [(16, 16), (20, 20), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]

with Image.open(SOURCE) as image:
    image = image.convert("RGBA")
    if image.width != image.height:
        raise SystemExit(f"Expected a square icon, got {image.size}")
    image = image.resize((256, 256), Image.Resampling.LANCZOS)
    image.save(TARGET, format="ICO", sizes=SIZES)

with Image.open(TARGET) as icon:
    available = icon.ico.sizes()
missing = {(w, h) for w, h in SIZES} - available
if missing:
    raise SystemExit(f"Generated ICO is missing sizes: {sorted(missing)}")
print(f"Generated {TARGET} with {len(available)} sizes")
