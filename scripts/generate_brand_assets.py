import math
import os
from PIL import Image, ImageDraw, ImageFont

RES = "/workspace/gigpay/app/src/main/res"
STORE = "/workspace/gigpay/docs/store"
os.makedirs(STORE, exist_ok=True)

def make_icon(size=1024, foreground_only=False):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0) if foreground_only else (8, 12, 18, 255))
    d = ImageDraw.Draw(img)
    cx, cy = size // 2, size // 2

    if not foreground_only:
        # Subtle dark radial glow
        for r in range(size // 2, 0, -4):
            t = 1.0 - (r / (size / 2))
            col = (int(8 + 10 * t), int(12 + 24 * t), int(18 + 38 * t), 255)
            d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=col)

    # Outer cyan speedometer arc (270 deg)
    ring_r = int(size * (0.31 if foreground_only else 0.38))
    stroke = max(6, int(size * 0.055))
    bbox = (cx - ring_r, cy - ring_r, cx + ring_r, cy + ring_r)
    d.arc(bbox, start=135, end=405, fill=(35, 50, 72, 255), width=stroke)
    d.arc(bbox, start=135, end=355, fill=(0, 229, 255, 255), width=stroke)
    d.arc(bbox, start=310, end=395, fill=(0, 230, 118, 255), width=stroke)

    # Center glowing lightning/profit bolt
    s = ring_r * 0.62
    bolt = [
        (cx + s * 0.12, cy - s * 0.92),
        (cx - s * 0.52, cy + s * 0.08),
        (cx + s * 0.02, cy + s * 0.08),
        (cx - s * 0.18, cy + s * 0.92),
        (cx + s * 0.55, cy - s * 0.14),
        (cx + s * 0.02, cy - s * 0.14),
    ]
    d.polygon(bolt, fill=(0, 230, 118, 255))
    # Subtle highlight accent dot at top-right of arc
    ang = math.radians(395)
    dx = cx + int(math.cos(ang) * ring_r)
    dy = cy + int(math.sin(ang) * ring_r)
    dot_r = stroke // 2
    d.ellipse((dx - dot_r, dy - dot_r, dx + dot_r, dy + dot_r), fill=(255, 179, 0, 255))
    return img

def make_bg(size=1024):
    return Image.new("RGBA", (size, size), (8, 12, 18, 255))

icon_1024 = make_icon(1024, foreground_only=False)
fg_1024 = make_icon(1024, foreground_only=True)
bg_1024 = make_bg(1024)

icon_1024.resize((512, 512), Image.LANCZOS).save(os.path.join(STORE, "icon-512.png"))

densities = {
    "mdpi": (48, 108),
    "hdpi": (72, 162),
    "xhdpi": (96, 216),
    "xxhdpi": (144, 324),
    "xxxhdpi": (192, 432),
}
for name, (legacy_px, adaptive_px) in densities.items():
    folder = os.path.join(RES, f"mipmap-{name}")
    os.makedirs(folder, exist_ok=True)
    icon_1024.resize((legacy_px, legacy_px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher.png"))
    icon_1024.resize((legacy_px, legacy_px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher_round.png"))
    fg_1024.resize((adaptive_px, adaptive_px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher_foreground.png"))
    bg_1024.resize((adaptive_px, adaptive_px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher_background.png"))

# Feature graphic 1024x500
fg_img = Image.new("RGBA", (1024, 500), (8, 12, 18, 255))
fd = ImageDraw.Draw(fg_img)
for x in range(0, 1024, 4):
    t = x / 1024.0
    fd.line([(x, 0), (x, 500)], fill=(int(8 + 8 * t), int(12 + 16 * t), int(18 + 26 * t), 255), width=4)

# Border glow
fd.rounded_rectangle((18, 18, 1006, 482), radius=28, outline=(0, 229, 255, 180), width=3)

# Paste emblem on left
emblem = icon_1024.resize((300, 300), Image.LANCZOS)
fg_img.paste(emblem, (64, 100), emblem)

try:
    font_big = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 66)
    font_sub = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 28)
    font_pill = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 22)
except Exception:
    font_big = font_sub = font_pill = ImageFont.load_default()

fd.text((400, 115), "GIGPAY PRO", fill=(0, 229, 255, 255), font=font_big)
fd.text((400, 200), "True Net Profit, Worth-It? Offer Judge", fill=(241, 245, 249, 255), font=font_sub)
fd.text((400, 240), "& Zero-GPS Odometer Mileage", fill=(0, 230, 118, 255), font=font_sub)

pills = ["100% Free", "Multi-App €/hr", "Best Hours Heatmap", "Global Tax Reserve"]
px = 400
py = 315
for idx, p in enumerate(pills):
    if idx == 2:
        px = 400
        py = 370
    w = len(p) * 13 + 32
    fd.rounded_rectangle((px, py, px + w, py + 40), radius=18, fill=(23, 33, 49, 255), outline=(0, 229, 255, 160), width=2)
    fd.text((px + 16, py + 8), p, fill=(241, 245, 249, 255), font=font_pill)
    px += w + 14

fg_img.convert("RGB").save(os.path.join(STORE, "feature-graphic-1024x500.png"))
print("Generated app icons + feature graphic cleanly.")
