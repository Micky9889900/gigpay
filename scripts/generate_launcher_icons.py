"""Generate GigPay launcher icons from the owner's artwork."""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from scipy import ndimage

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app/src/main/res")
STORE = os.path.join(ROOT, "docs/store")
src = Image.open(os.path.join(STORE, "icon-source-user-1024.png")).convert("RGB")
a = np.array(src).astype(np.int16)
h, w, _ = a.shape

# Flood-fill the near-black corners from the outside, stopping at the green border.
dark = a.max(axis=2) < 45
labels, _ = ndimage.label(dark)
corner_ids = {labels[0, 0], labels[0, -1], labels[-1, 0], labels[-1, -1]} - {0}
outside = np.isin(labels, list(corner_ids))
outside = ndimage.binary_dilation(outside, iterations=3)
inside = ~outside

# Replace excluded corners with the nearest interior pixels.
_, (iy, ix) = ndimage.distance_transform_edt(outside, return_indices=True)
filled = a.copy()
filled[outside] = a[iy[outside], ix[outside]]
full = Image.fromarray(filled.astype(np.uint8)).convert("RGBA")

mask = Image.fromarray((inside * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.2))
cut = full.copy()
cut.putalpha(mask)

N = 1728  # 4x xxxhdpi adaptive size, downsampled for clean edges
# Adaptive layer = 108dp; visible = central 72dp; safe circle = 66dp.
# Fit the entire rounded artwork inside the 66dp safe circle.
ys, xs = np.where(inside)
radius = np.sqrt(((xs + .5) / w - .5) ** 2 + ((ys + .5) / h - .5) ** 2).max()
scale = min(66 / 108, (65.5 / 108) / (2 * radius))
art_px = int(N * scale)
print("corner extent", outside.sum(), "max radius", round(float(radius), 4), "scale", round(scale, 4), "dp", round(scale * 108, 2))

bg_color = (3, 24, 20, 255)
# Blurred artwork, darkened, gives a matching background without black corners.
bg = full.convert("RGB").resize((N // 4, N // 4), Image.Resampling.LANCZOS).filter(ImageFilter.GaussianBlur(28))
bg = Image.blend(bg, Image.new("RGB", bg.size, bg_color[:3]), .72).resize((N, N), Image.Resampling.BICUBIC).convert("RGBA")

fg = Image.new("RGBA", (N, N), (0, 0, 0, 0))
off = (N - art_px) // 2
fg.alpha_composite(cut.resize((art_px, art_px), Image.Resampling.LANCZOS), (off, off))

def circle(size):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).ellipse((0, 0, size - 1, size - 1), fill=255)
    return m

def squircle(size, power=5):
    y, x = np.mgrid[0:size, 0:size]
    x = np.abs((x + .5) / size * 2 - 1)
    y = np.abs((y + .5) / size * 2 - 1)
    d = (x ** power + y ** power) ** (1 / power)
    alpha = np.clip((1 - d) * size / 2 + .5, 0, 1)
    return Image.fromarray((alpha * 255).astype(np.uint8))

def masked(img, m):
    out = img.convert("RGBA").copy()
    out.putalpha(m)
    return out

legacy = masked(full, mask)
# Legacy round icon: use the same composition so the wide wordmark is not cut off.
composite = Image.alpha_composite(bg, fg)
v0 = round(N * 18 / 108)
visible = composite.crop((v0, v0, N - v0, N - v0))
round_icon = masked(visible, circle(visible.width))

densities = {
    "mdpi": (48, 108),
    "hdpi": (72, 162),
    "xhdpi": (96, 216),
    "xxhdpi": (144, 324),
    "xxxhdpi": (192, 432),
}
for name, (lp, ap) in densities.items():
    folder = os.path.join(RES, f"mipmap-{name}")
    for fn, img, size in [
        ("ic_launcher.png", legacy, lp),
        ("ic_launcher_round.png", round_icon, lp),
        ("ic_launcher_foreground.png", fg, ap),
        ("ic_launcher_background.png", bg, ap),
    ]:
        img.resize((size, size), Image.Resampling.LANCZOS).save(os.path.join(folder, fn))

# Preview from the actual xxxhdpi resources.
f = Image.open(os.path.join(RES, "mipmap-xxxhdpi/ic_launcher_foreground.png")).convert("RGBA")
b = Image.open(os.path.join(RES, "mipmap-xxxhdpi/ic_launcher_background.png")).convert("RGBA")
c = Image.alpha_composite(b, f).crop((72, 72, 360, 360)).resize((576, 576), Image.Resampling.LANCZOS)
panels = [
    ("Adaptive: circle", masked(c, circle(576))),
    ("Adaptive: squircle", masked(c, squircle(576))),
    ("Legacy", Image.open(os.path.join(RES, "mipmap-xxxhdpi/ic_launcher.png")).convert("RGBA").resize((576, 576), Image.Resampling.LANCZOS)),
    ("Legacy: round", Image.open(os.path.join(RES, "mipmap-xxxhdpi/ic_launcher_round.png")).convert("RGBA").resize((576, 576), Image.Resampling.LANCZOS)),
]
sheet = Image.new("RGB", (4 * 336 + 24, 400), (225, 228, 232))
d = ImageDraw.Draw(sheet)
try:
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 20)
except OSError:
    font = ImageFont.load_default()
for i, (label, p) in enumerate(panels):
    x = 24 + i * 336
    sheet.paste(p.resize((312, 312), Image.Resampling.LANCZOS), (x, 20), p.resize((312, 312), Image.Resampling.LANCZOS))
    d.text((x + 156, 360), label, fill=(20, 24, 30), font=font, anchor="mm")
sheet.save(os.path.join(STORE, "launcher-icon-preview.png"))
