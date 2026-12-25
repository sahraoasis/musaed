#!/usr/bin/env python3
"""يولّد أيقونة «مساعدي» (أعمدة صوت) لكل الكثافات + طبقة foreground للأيقونة التكيفية."""
from PIL import Image, ImageDraw, ImageFilter
import os

BLUE = (79, 125, 243)
PURPLE = (139, 92, 246)
HEIGHTS = [0.20, 0.38, 0.52, 0.34, 0.22]
ALPHAS = [150, 205, 255, 205, 150]
BW, GAP = 0.085, 0.045
SPAN = 5 * BW + 4 * GAP
ROOT = os.path.join(os.path.dirname(__file__), "..", "res")


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def bg(S):
    grad = Image.new("RGB", (S, S))
    gd = ImageDraw.Draw(grad)
    for i in range(S * 2):
        gd.line([(i, 0), (0, i)], fill=lerp(BLUE, PURPLE, i / (S * 2 - 1)), width=3)
    img = grad.convert("RGBA")
    hl = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(hl).ellipse([-S * 0.35, -S * 0.45, S * 0.75, S * 0.55], fill=(255, 255, 255, 34))
    img = Image.alpha_composite(img, hl.filter(ImageFilter.GaussianBlur(S * 0.08)))
    vg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(vg).ellipse([S * 0.45, S * 0.45, S * 1.5, S * 1.5], fill=(0, 0, 0, 40))
    return Image.alpha_composite(img, vg.filter(ImageFilter.GaussianBlur(S * 0.1)))


def bars(img, S, scale):
    d = ImageDraw.Draw(img)
    total = S * scale
    bw, gap = total * (BW / SPAN), total * (GAP / SPAN)
    x0, cy = (S - total) / 2, S / 2
    for i, (h, a) in enumerate(zip(HEIGHTS, ALPHAS)):
        x = x0 + i * (bw + gap)
        hh = S * h * scale
        d.rounded_rectangle([x, cy - hh / 2, x + bw, cy + hh / 2], radius=bw / 2,
                            fill=(255, 255, 255, a))


def full_icon(size):
    S = size * 4
    img = bg(S)
    bars(img, S, 0.62)
    m = Image.new("L", (S, S), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, S - 1, S - 1], radius=int(S * 0.235), fill=255)
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    out.paste(img, (0, 0), m)
    return out.resize((size, size), Image.LANCZOS)


def foreground(size):
    S = size * 4
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    bars(img, S, 0.60)
    return img.resize((size, size), Image.LANCZOS)


for name, size in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    full_icon(size).save(os.path.join(ROOT, "mipmap-" + name, "ic_launcher.png"), "PNG", optimize=True)
for name, size in [("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)]:
    foreground(size).save(os.path.join(ROOT, "mipmap-" + name, "ic_launcher_foreground.png"), "PNG", optimize=True)
print("icons regenerated")
