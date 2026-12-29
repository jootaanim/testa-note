#!/usr/bin/env python3
"""테스타 투자노트 Play Store 기능 그래픽 (1024x500) 생성 — PIL. (브랜드명 0건)"""
import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

OUT = "/workspace/downloads/testa-note-store-v1.0.2/feature-graphic-1024x500.png"
ICON = "/workspace/downloads/testa-note-store-v1.0.2/icon-512.png"
SHOT = "/workspace/downloads/testa-note-store-v1.0.2/screenshots/01_stocks.png"
FONT = "/workspace/tools/fonts/NotoSansCJKkr-Regular.ttf"
W, H = 1024, 500
BLUE = (49, 130, 246)
BLUE_DEEP = (27, 100, 218)
BLUE_SOFT = (232, 243, 255)
TEXT = (25, 31, 40)
SUB = (78, 89, 104)
LINE = (229, 232, 235)
GROUND = (242, 244, 246)
AMBER_BG = (255, 244, 229)
AMBER_BORDER = (245, 158, 11)
AMBER_TEXT = (180, 83, 9)


def font(sz):
    return ImageFont.truetype(FONT, sz)


def text(draw, xy, s, size, fill, bold=0, anchor="la", spacing=8):
    f = font(size)
    if "\n" in s:
        y = xy[1]
        for line in s.split("\n"):
            draw.text((xy[0], y), line, font=f, fill=fill, anchor=anchor, stroke_width=bold, stroke_fill=fill)
            y += size + spacing
    else:
        draw.text(xy, s, font=f, fill=fill, anchor=anchor, stroke_width=bold, stroke_fill=fill)


def rounded(draw, box, r, fill, outline=None, width=1):
    draw.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=width)


img = Image.new("RGB", (W, H), (237, 247, 249))
px = img.load()
for y in range(H):
    for x in range(W):
        t = min(1.0, max(0.0, (x / W) * 0.65 + (y / H) * 0.35))
        r = int(237 + (200 - 237) * t)
        g = int(247 + (222 - 247) * t)
        b = int(249 + (238 - 249) * t)
        px[x, y] = (r, g, b)

overlay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
od = ImageDraw.Draw(overlay)
od.ellipse([640, -170, 1140, 330], fill=(49, 130, 246, 26))
od.ellipse([-150, 350, 250, 750], fill=(49, 130, 246, 16))
img = Image.alpha_composite(img.convert("RGBA"), overlay).convert("RGB")
d = ImageDraw.Draw(img)

# 앱 아이콘
icon = Image.open(ICON).resize((112, 112), Image.LANCZOS)
mask = Image.new("L", (112, 112), 0)
ImageDraw.Draw(mask).rounded_rectangle([0, 0, 111, 111], radius=27, fill=255)
img.paste(icon, (56, 42), mask)
d = ImageDraw.Draw(img)

# 상단 배지
badge = "일본 슈퍼개미 테스타의 매매법"
bw = font(17).getlength(badge) + 30
rounded(d, [184, 54, 184 + bw, 90], 18, BLUE_SOFT, outline=(191, 219, 254), width=2)
text(d, (184 + bw / 2, 72), badge, 17, BLUE_DEEP, bold=1, anchor="mm")

text(d, (56, 158), "테스타 투자노트", 62, TEXT, bold=2)
text(d, (60, 240), "5·25·75일 이평선 · 3:1 손익비 계산기 · 추천 이후 백테스트\n10개 나라 시장별 종목과 그 나라 증권 사이트 바로가기", 21, SUB, spacing=10)

# 기능 칩
def chip(x, label, bg, fg, outline=None):
    w = font(16).getlength(label) + 32
    rounded(d, [x, 342, x + w, 382], 20, bg, outline=outline, width=2)
    text(d, (x + w / 2, 362), label, 16, fg, bold=1, anchor="mm")
    return x + w + 8


cx = 58
cx = chip(cx, "10개 시장", BLUE_DEEP, (255, 255, 255))
cx = chip(cx, "증권 사이트", (255, 255, 255), SUB, outline=LINE)
cx = chip(cx, "3:1 계산기", (255, 255, 255), SUB, outline=LINE)
cx = chip(cx, "갱신 버튼", (255, 255, 255), SUB, outline=LINE)
cx = chip(cx, "광고 제거 ₩2,900", BLUE_SOFT, BLUE_DEEP, outline=(191, 219, 254))

# 투자 주의 스트립
rounded(d, [58, 408, 58 + 600, 462], 16, AMBER_BG, outline=AMBER_BORDER, width=2)
d.ellipse([58 + 16, 421, 58 + 44, 449], fill=AMBER_BORDER)
text(d, (58 + 30, 434), "!", 20, (255, 255, 255), bold=2, anchor="mm")
text(d, (58 + 54, 435), "참고용으로만 활용해 주세요. 투자 판단과 책임은 본인에게 있습니다.", 17, AMBER_TEXT, bold=1, anchor="lm")

# ───────── 오른쪽 폰 목업 (실제 앱 스크린샷) ─────────
px0, py0, px1, py1 = 712, 34, 980, 500
shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
sd = ImageDraw.Draw(shadow)
sd.rounded_rectangle([px0 - 4, py0 + 10, px1 + 4, py1 + 10], radius=42, fill=(25, 31, 40, 46))
shadow = shadow.filter(ImageFilter.GaussianBlur(18))
img = Image.alpha_composite(img.convert("RGBA"), shadow).convert("RGB")
d = ImageDraw.Draw(img)
rounded(d, [px0, py0, px1, py1], 40, (255, 255, 255), outline=LINE, width=2)

inner_w = (px1 - 8) - (px0 + 8)
shot = Image.open(SHOT).convert("RGB")
scale = inner_w / shot.width
shot_h = int(shot.height * scale)
shot = shot.resize((inner_w, shot_h), Image.LANCZOS)
# 아래가 잘리는 목업이므로 상단을 맞춰 붙인다.
mask2 = Image.new("L", (inner_w, py1 - (py0 + 8)), 0)
ImageDraw.Draw(mask2).rounded_rectangle([0, 0, inner_w - 1, mask2.height + 60], radius=32, fill=255)
img.paste(shot.crop((0, 0, inner_w, mask2.height)), (px0 + 8, py0 + 8), mask2)
d = ImageDraw.Draw(img)

os.makedirs(os.path.dirname(OUT), exist_ok=True)
img.save(OUT, optimize=True)
print("saved", OUT, img.size)
