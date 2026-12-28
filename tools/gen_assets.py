#!/usr/bin/env python3
"""테스타 투자노트 런처 아이콘·스토어 에셋 생성 (PIL).

확정 아이콘: downloads/testa-note-icons-v2/01-master-glasses-white-3lines.png (1024x1024)
"""
import os
import numpy as np
from PIL import Image, ImageDraw

ROOT = "/workspace/tmp/testa-note"
RES = os.path.join(ROOT, "app/src/main/res")
OUT_STORE = "/workspace/downloads/testa-note-store-v1.0.0"
SRC = "/workspace/downloads/testa-note-icons-v2/01-master-glasses-white-3lines.png"
PREVIEW_DIR = "/workspace/work/testa-note-icon-preview"

ADAPTIVE_ART_DP = 80.0
ADAPTIVE_CANVAS_DP = 108.0

# 원본 아이콘 모서리 색 (왼쪽 위 → 오른쪽 아래 그라디언트)
BG_START_RGB = (237, 247, 249)
BG_END_RGB = (206, 224, 238)


def load_src():
    return Image.open(SRC).convert("RGB")


def make_full_icon(src, size, rounded=None):
    img = src.resize((size, size), Image.LANCZOS).convert("RGBA")
    mask = Image.new("L", (size * 4, size * 4), 0)
    md = ImageDraw.Draw(mask)
    s4 = size * 4
    if rounded == "circle":
        md.ellipse([0, 0, s4 - 1, s4 - 1], fill=255)
    elif rounded == "rounded":
        md.rounded_rectangle([0, 0, s4 - 1, s4 - 1], radius=int(s4 * 0.22), fill=255)
    else:
        md.rectangle([0, 0, s4, s4], fill=255)
    mask = mask.resize((size, size), Image.LANCZOS)
    img.putalpha(mask)
    return img


def make_foreground(src, canvas_px):
    art_px = int(round(canvas_px * ADAPTIVE_ART_DP / ADAPTIVE_CANVAS_DP))
    art = src.resize((art_px, art_px), Image.LANCZOS).convert("RGBA")
    out = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
    off = (canvas_px - art_px) // 2
    out.alpha_composite(art, (off, off))
    return out


def make_monochrome(src, canvas_px):
    """밝은 하늘색 배경과 다른 부분(고수 캐릭터·3선 노트)을 흰 글리프로 추출."""
    a = np.asarray(src).astype(np.float32)
    h, w, _ = a.shape
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    t = (xx + yy) / (2.0 * (w - 1))
    c0 = np.array(BG_START_RGB, dtype=np.float32)
    c1 = np.array(BG_END_RGB, dtype=np.float32)
    bg = c0 + (c1 - c0) * t[..., None]
    diff = np.max(np.abs(a - bg), axis=2)
    alpha = np.clip((diff - 12.0) / 22.0, 0.0, 1.0)
    glyph = np.zeros((h, w, 4), dtype=np.uint8)
    glyph[..., 0:3] = 255
    glyph[..., 3] = (alpha * 255.0 + 0.5).astype(np.uint8)
    gimg = Image.fromarray(glyph, "RGBA")
    art_px = int(round(canvas_px * ADAPTIVE_ART_DP / ADAPTIVE_CANVAS_DP))
    gimg = gimg.resize((art_px, art_px), Image.LANCZOS)
    out = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
    off = (canvas_px - art_px) // 2
    out.alpha_composite(gimg, (off, off))
    return out


def mask_shape(size, kind):
    m = Image.new("L", (size * 4, size * 4), 0)
    d = ImageDraw.Draw(m)
    s = size * 4
    if kind == "circle":
        d.ellipse([0, 0, s - 1, s - 1], fill=255)
    elif kind == "rounded":
        d.rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * 0.24), fill=255)
    return m.resize((size, size), Image.LANCZOS)


def bg_gradient(size):
    c0 = np.array(BG_START_RGB, dtype=np.float32)
    c1 = np.array(BG_END_RGB, dtype=np.float32)
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    t = (xx + yy) / (2.0 * (size - 1))
    arr = c0 + (c1 - c0) * t[..., None]
    return Image.fromarray(arr.clip(0, 255).astype(np.uint8), "RGB").convert("RGBA")


def make_preview(fg, mono, name, mask_kind, mono_mode=False):
    canvas = fg.size[0] * 4
    fg_big = fg.resize((canvas, canvas), Image.LANCZOS)
    bg_big = bg_gradient(canvas)
    comp = Image.alpha_composite(bg_big, fg_big)
    if mono_mode:
        m = mono.resize((canvas, canvas), Image.LANCZOS).split()[3]
        comp = Image.new("RGBA", (canvas, canvas), (24, 24, 28, 255))
        tint = Image.new("RGBA", (canvas, canvas), (214, 232, 255, 255))
        tint.putalpha(m)
        comp = Image.alpha_composite(comp, tint)
    margin = canvas // 6
    comp = comp.crop((margin, margin, canvas - margin, canvas - margin))
    mask = mask_shape(comp.size[0], mask_kind)
    out = Image.new("RGBA", comp.size, (242, 244, 246, 255))
    out.paste(comp, (0, 0), mask)
    out.save(os.path.join(PREVIEW_DIR, name))


def hex_color(rgb):
    return "#%02X%02X%02X" % rgb


def main():
    src = load_src()
    densities = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    for name, scale in densities.items():
        folder = os.path.join(RES, f"mipmap-{name}")
        os.makedirs(folder, exist_ok=True)
        legacy_size = int(round(48 * scale))
        fg_size = int(round(ADAPTIVE_CANVAS_DP * scale))
        make_full_icon(src, legacy_size, rounded="rounded").save(os.path.join(folder, "ic_launcher.png"))
        make_full_icon(src, legacy_size, rounded="circle").save(os.path.join(folder, "ic_launcher_round.png"))
        make_foreground(src, fg_size).save(os.path.join(folder, "ic_launcher_foreground.png"))
        make_monochrome(src, fg_size).save(os.path.join(folder, "ic_launcher_monochrome.png"))

    os.makedirs(OUT_STORE, exist_ok=True)
    icon512 = make_full_icon(src, 512, rounded=None).convert("RGB")
    icon512.save(os.path.join(OUT_STORE, "icon-512.png"), optimize=True)
    docs_icon = os.path.join(ROOT, "docs/icon-512.png")
    if os.path.isdir(os.path.dirname(docs_icon)):
        icon512.save(docs_icon, optimize=True)

    os.makedirs(PREVIEW_DIR, exist_ok=True)
    fg432 = make_foreground(src, 432)
    mono432 = make_monochrome(src, 432)
    fg432.save(os.path.join(PREVIEW_DIR, "adaptive_foreground_432.png"))
    mono432.save(os.path.join(PREVIEW_DIR, "adaptive_monochrome_432.png"))
    for kind in ("circle", "rounded"):
        make_preview(fg432, mono432, f"preview_{kind}.png", kind)
    make_preview(fg432, mono432, "preview_monochrome.png", "circle", mono_mode=True)
    print("icons done: adaptive art dp =", ADAPTIVE_ART_DP,
          "bg =", hex_color(BG_START_RGB), "->", hex_color(BG_END_RGB))


if __name__ == "__main__":
    main()
