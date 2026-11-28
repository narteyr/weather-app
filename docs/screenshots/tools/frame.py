"""Puts raw emulator screenshots (1280x2856) inside a phone frame, like the Tote README.

Usage: python3 docs/screenshots/tools/frame.py
Reads docs/screenshots/raw/*.png, writes docs/screenshots/<name>.png
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
RAW, OUT = ROOT / "raw", ROOT
SS = 2  # supersample for smooth edges

# Final geometry (px), same as the Tote screenshots
W, H = 660, 1383
SCREEN = (30, 22, 630, 1361)       # where the screenshot goes
BODY = (8, 0, 652, 1383)
BODY_R, SCREEN_R = 72, 52
BUTTONS = [(0, 248, 10, 345), (0, 372, 10, 470), (650, 304, 660, 414)]
CAMERA = (330, 42, 11)

# The emulator's floating keyboard handle, painted over with the background (raw px)
PATCHES = {
    "search_light.png": [(900, 2200, 1280, 2618)],
    "search_popular_light.png": [(900, 2200, 1280, 2618)],
}


def s(box):
    return tuple(v * SS for v in box)


def frame(shot: Image.Image) -> Image.Image:
    img = Image.new("RGBA", (W * SS, H * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for b in BUTTONS:
        d.rounded_rectangle(s(b), radius=4 * SS, fill=(28, 28, 30, 255))
    d.rounded_rectangle(s(BODY), radius=BODY_R * SS, fill=(22, 22, 24, 255))
    # thin lighter rim so the frame reads on dark backgrounds
    d.rounded_rectangle(s(BODY), radius=BODY_R * SS, outline=(70, 70, 74, 255), width=3 * SS)

    sx0, sy0, sx1, sy1 = s(SCREEN)
    screen = shot.convert("RGBA").resize((sx1 - sx0, sy1 - sy0), Image.LANCZOS)
    mask = Image.new("L", screen.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, *screen.size), radius=SCREEN_R * SS, fill=255)
    img.paste(screen, (sx0, sy0), mask)

    cx, cy, r = (v * SS for v in CAMERA)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(8, 8, 10, 255))
    return img.resize((W, H), Image.LANCZOS)


def patch(shot: Image.Image, boxes):
    # The screen is symmetric there (empty background + search bar), so mirror the clean left side over it
    w = shot.width
    for x0, y0, x1, y1 in boxes:
        clean = shot.crop((w - x1, y0, w - x0, y1)).transpose(Image.FLIP_LEFT_RIGHT)
        shot.paste(clean, (x0, y0))
    # Inside the search bar: snap the handle's leftover shadow to the bar's fill color
    fill = shot.getpixel((700, 2665))
    px = shot.load()
    for x in range(900, 1232):
        for y in range(2585, 2750):
            if sum(abs(a - b) for a, b in zip(px[x, y], fill)) < 45:
                px[x, y] = fill
    return shot


for path in sorted(RAW.glob("*.png")):
    shot = Image.open(path).convert("RGB")
    shot = patch(shot, PATCHES.get(path.name, []))
    frame(shot).save(OUT / path.name, optimize=True)
    print("framed", path.name)
