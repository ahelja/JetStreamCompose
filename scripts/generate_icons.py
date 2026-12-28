#!/usr/bin/env python3
"""Genera le risorse icona/banner Android a partire da design/icon-candidates/space-age-v1.png.

Uso:  uv run --python 3.12 --with pillow --with numpy python scripts/generate_icons.py
"""
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "design/icon-candidates/space-age-v1.png"
RES = ROOT / "jetstream/src/main/res"
PREVIEW = ROOT / "design/icon-candidates"
FONT_BLACK = RES / "font/inter_black.ttf"
FONT_BOLD = RES / "font/inter_bold.ttf"

DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}

BG = (0x0A, 0x2A, 0x3F)
CREAM = (0xF8, 0xE8, 0xB8)
ORANGE = (0xE8, 0x68, 0x28)
TEAL = (0x48, 0xB8, 0xA8)

ADAPTIVE_DP = 108
LEGACY_DP = 48
BANNER_DP = (320, 180)

FG_SCALE = 0.78  # mantiene l'illustrazione nella safe zone circolare (66/108 dp)
ROUND_SCALE = 0.95


def artwork_alpha(src: Image.Image) -> Image.Image:
    """Maschera morbida dell'illustrazione (tutto cio' che non e' il colore di sfondo)."""
    a = np.asarray(src.convert("RGB")).astype(int)
    dist = np.abs(a - np.array(BG)).sum(axis=2)
    alpha = np.clip((dist - 24) / 48.0, 0, 1) * 255
    return Image.fromarray(alpha.astype(np.uint8), "L")


def scaled_on_canvas(src: Image.Image, canvas: int, scale: float, fill=BG, mode="RGB") -> Image.Image:
    out = Image.new(mode, (canvas, canvas), fill)
    size = round(canvas * scale)
    art = src.resize((size, size), Image.LANCZOS)
    off = (canvas - size) // 2
    if mode == "RGBA" and art.mode == "RGBA":
        out.alpha_composite(art, (off, off))
    else:
        out.paste(art, (off, off))
    return out


def save_density(img: Image.Image, name: str, dp, resample=Image.LANCZOS):
    for density, factor in DENSITIES.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(exist_ok=True)
        if isinstance(dp, tuple):
            size = (round(dp[0] * factor), round(dp[1] * factor))
        else:
            size = (round(dp * factor), round(dp * factor))
        img.resize(size, resample).save(folder / f"{name}.png", optimize=True)


def rounded_mask(size: int, radius: int) -> Image.Image:
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size * 4 - 1, size * 4 - 1), radius * 4, fill=255)
    return m.resize((size, size), Image.LANCZOS)


def circle_mask(size: int) -> Image.Image:
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    return m.resize((size, size), Image.LANCZOS)


def draw_tracked(draw, xy, text, font, fill, tracking):
    x, y = xy
    for ch in text:
        draw.text((x, y), ch, font=font, fill=fill)
        x += draw.textlength(ch, font=font) + tracking


def tracked_width(draw, text, font, tracking):
    return sum(draw.textlength(ch, font=font) for ch in text) + tracking * (len(text) - 1)


def fit_font(draw, path, text, target_w, tracking_ratio=0.0):
    size = 10
    while True:
        f = ImageFont.truetype(str(path), size + 2)
        if tracked_width(draw, text, f, (size + 2) * tracking_ratio) > target_w:
            return ImageFont.truetype(str(path), size), size * tracking_ratio
        size += 2


def make_banner(src: Image.Image) -> Image.Image:
    W, H = BANNER_DP[0] * 4, BANNER_DP[1] * 4  # 1280x720
    banner = Image.new("RGB", (W, H), BG)

    art_scale = 0.78
    art_px = round(1024 * art_scale)
    art = src.resize((art_px, art_px), Image.LANCZOS)
    # centro dell'illustrazione a ~23.5% della larghezza
    paste_x = round(W * 0.235 - 516 * art_scale)
    paste_y = round(H / 2 - 511 * art_scale)
    banner.paste(art, (paste_x, paste_y))

    draw = ImageDraw.Draw(banner)
    text_left = round(W * 0.485)
    text_right = W - round(W * 0.05)
    text_w = text_right - text_left

    title_font, title_track = fit_font(draw, FONT_BLACK, "JETSTREAM", text_w, 0.02)
    sub_font, sub_track = fit_font(draw, FONT_BOLD, "RADIO", text_w * 0.72, 0.28)

    t_bbox = draw.textbbox((0, 0), "JETSTREAM", font=title_font)
    s_bbox = draw.textbbox((0, 0), "RADIO", font=sub_font)
    t_h = t_bbox[3] - t_bbox[1]
    s_h = s_bbox[3] - s_bbox[1]
    gap = round(H * 0.045)
    rule_h = max(4, round(H * 0.012))
    total = t_h + gap + rule_h + gap + s_h
    y = (H - total) // 2

    draw_tracked(draw, (text_left, y - t_bbox[1]), "JETSTREAM", title_font, CREAM, title_track)
    y += t_h + gap
    rule_w = round(text_w * 0.72)
    draw.rounded_rectangle((text_left, y, text_left + rule_w, y + rule_h), rule_h // 2, fill=TEAL)
    y += rule_h + gap
    draw_tracked(draw, (text_left, y - s_bbox[1]), "RADIO", sub_font, ORANGE, sub_track)
    return banner


def main():
    src = Image.open(SRC).convert("RGB")
    assert src.size == (1024, 1024), src.size

    # Icona adattiva: primo piano (opaco, stesso blu dello sfondo) e monocromatica
    fg = scaled_on_canvas(src, 1024, FG_SCALE)
    save_density(fg, "ic_launcher_foreground", ADAPTIVE_DP)

    mono_src = Image.merge("RGBA", (*[Image.new("L", src.size, 255)] * 3, artwork_alpha(src)))
    mono = scaled_on_canvas(mono_src, 1024, FG_SCALE, fill=(0, 0, 0, 0), mode="RGBA")
    save_density(mono, "ic_launcher_monochrome", ADAPTIVE_DP)

    # Icone legacy 48dp: quadrata con angoli arrotondati e rotonda
    square = src.convert("RGBA")
    square.putalpha(rounded_mask(1024, round(1024 * 0.12)))
    save_density(square, "ic_launcher", LEGACY_DP)

    round_rgb = scaled_on_canvas(src, 1024, ROUND_SCALE).convert("RGBA")
    round_rgb.putalpha(circle_mask(1024))
    save_density(round_rgb, "ic_launcher_round", LEGACY_DP)

    # Banner Android TV 320x180dp
    banner = make_banner(src)
    save_density(banner, "app_banner", BANNER_DP)

    # Anteprime: come appare l'icona adattiva con maschera circolare e squircle
    visible = round(1024 * 72 / 108)
    off = (1024 - visible) // 2
    crop = fg.crop((off, off, off + visible, off + visible)).resize((512, 512), Image.LANCZOS).convert("RGBA")
    circ = crop.copy(); circ.putalpha(circle_mask(512))
    sq = crop.copy(); sq.putalpha(rounded_mask(512, 120))
    sheet = Image.new("RGBA", (512 * 3 + 160, 512 + 80), (0x1A, 0x1C, 0x1E, 255))
    sheet.alpha_composite(circ, (40, 40))
    sheet.alpha_composite(sq, (512 + 80, 40))
    sheet.alpha_composite(round_rgb.resize((512, 512), Image.LANCZOS), (1024 + 120, 40))
    sheet.save(PREVIEW / "preview-launcher.png")
    banner.save(PREVIEW / "preview-banner.png")
    print("ok")


if __name__ == "__main__":
    main()
