#!/usr/bin/env python3
"""يولّد أيقونة التطبيق (mipmap) بالحجم المطلوب — يحتاج Pillow."""
from PIL import Image, ImageDraw
import os

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def make(size):
    S = size * 4
    grad = Image.new("RGB", (S, S))
    gd = ImageDraw.Draw(grad)
    c1, c2 = (91, 141, 239), (24, 64, 140)
    for y in range(S):
        gd.line([(0, y), (S, y)], fill=lerp(c1, c2, y / S))
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, S - 1, S - 1], radius=int(S * 0.235), fill=255)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    img.paste(grad, (0, 0), mask)
    hi = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(hi).ellipse([-S * 0.15, -S * 0.35, S * 0.75, S * 0.55], fill=(255, 255, 255, 26))
    img = Image.alpha_composite(img, hi)
    d = ImageDraw.Draw(img)
    w, h = S * 0.175, S * 0.30
    cx, cy = S * 0.5, S * 0.42
    d.rounded_rectangle([cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2], radius=w / 2, fill=(255, 255, 255, 255))
    aw = S * 0.30
    d.arc([cx - aw / 2, cy - h * 0.05, cx + aw / 2, cy + h * 0.62], start=0, end=180,
          fill=(255, 255, 255, 255), width=int(S * 0.052))
    d.rounded_rectangle([cx - S * 0.026, cy + h * 0.52, cx + S * 0.026, cy + h * 0.80], radius=S * 0.02, fill=(255, 255, 255, 255))
    d.rounded_rectangle([cx - S * 0.11, cy + h * 0.78, cx + S * 0.11, cy + h * 0.86], radius=S * 0.02, fill=(255, 255, 255, 255))
    return img.resize((size, size), Image.LANCZOS)

for name, size in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    out = os.path.join(os.path.dirname(__file__), "..", "res", "mipmap-" + name)
    os.makedirs(out, exist_ok=True)
    make(size).save(os.path.join(out, "ic_launcher.png"), "PNG", optimize=True)
    print("ok", out)
