from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "src" / "main" / "composeResources" / "drawable" / "app_icon.png"
TARGET = Path(__file__).resolve().parents[1] / "icons" / "AppIcon.ico"
SIZES = [(16, 16), (20, 20), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]

image = Image.open(SOURCE).convert("RGBA")
if image.width != image.height:
    raise SystemExit(f"Expected a square NexaMusic icon, got {image.size}")
TARGET.parent.mkdir(parents=True, exist_ok=True)
image.save(TARGET, format="ICO", sizes=SIZES)
with Image.open(TARGET) as icon:
    available = icon.ico.sizes()
if not {(size, size) for size, _ in SIZES}.issubset(available):
    raise SystemExit(f"Generated ICO is missing required sizes: {available}")
print(f"Prepared NexaMusic Windows icon: {TARGET} ({sorted(available)})")
