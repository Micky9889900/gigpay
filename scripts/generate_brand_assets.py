import math
import os
from PIL import Image, ImageDraw, ImageFont

RES = "/workspace/gigpay/app/src/main/res"
STORE = "/workspace/gigpay/docs/store"
os.makedirs(STORE, exist_ok=True)

import runpy
runpy.run_path(os.path.join(os.path.dirname(os.path.abspath(__file__)), "generate_launcher_icons.py"), run_name="__main__")
icon_1024 = Image.open(os.path.join(STORE, "icon-source-user-1024.png")).convert("RGBA").resize((1024, 1024), Image.Resampling.LANCZOS)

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

runpy.run_path(os.path.join(os.path.dirname(os.path.abspath(__file__)), "generate_premium_store.py"), run_name="__main__")
print("Generated app icons + feature graphic cleanly.")
