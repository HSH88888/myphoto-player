#!/usr/bin/env python3
"""MyPhoto 앱 아이콘 — 검정 바탕 + 시안 테두리 + 앰버 사진 액자(해·산) + 아래 두 줄 바.

MDIR 도스 감성(모노·각진 상자)을 그대로 이어받되, 색만 사진 앱(검정 + 시안/앰버)으로 바꿨다.
"""
import os
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), "..", "app", "res")
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

BG = (10, 12, 16)
CYAN = (0, 229, 255)
AMBER = (255, 213, 79)
TEAL = (0, 122, 138)


def draw(size):
    s = 8  # 슈퍼샘플링
    n = size * s
    im = Image.new("RGB", (n, n), BG)
    d = ImageDraw.Draw(im)

    # 바깥 테두리 — 도스 창
    d.rectangle([0, 0, n - 1, n - 1], outline=CYAN, width=max(2, n // 40))

    # 사진 액자 (앰버) — 가운데보다 살짝 위
    x0, y0 = n * 0.20, n * 0.16
    x1, y1 = n * 0.80, n * 0.60
    d.rectangle([x0, y0, x1, y1], outline=AMBER, width=max(2, n // 45))

    # 해 (앰버 원) — 액자 오른쪽 위
    cx, cy, r = n * 0.34, n * 0.28, n * 0.055
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=AMBER)

    # 산 — 액자 아래쪽의 두 봉우리 (앰버)
    d.polygon([(x0 + n * 0.03, y1 - n * 0.03),
               (x0 + n * 0.22, y1 - n * 0.22),
               (x0 + n * 0.40, y1 - n * 0.03)], fill=AMBER)
    d.polygon([(x0 + n * 0.28, y1 - n * 0.03),
               (x0 + n * 0.42, y1 - n * 0.16),
               (x0 + n * 0.57, y1 - n * 0.03)], fill=AMBER)

    # 아래 두 줄 제어 바 (시안) — 1줄은 길게, 2줄은 여덟 칸
    y1b = n * 0.72
    d.rectangle([n * 0.10, y1b, n * 0.90, y1b + n * 0.06], outline=CYAN, width=max(2, n // 90))
    y2 = n * 0.82
    x = n * 0.10
    cells = 8
    gap = n * 0.010
    each = (n * 0.80 - (cells - 1) * gap) / cells
    for i in range(cells):
        col = TEAL if i in (2, 3) else BG
        d.rectangle([x, y2, x + each, y2 + n * 0.06], fill=col, outline=CYAN, width=max(1, n // 150))
        x += each + gap

    return im.resize((size, size), Image.LANCZOS)


def main():
    for dens, px in SIZES.items():
        folder = os.path.join(OUT, "mipmap-" + dens)
        os.makedirs(folder, exist_ok=True)
        draw(px).save(os.path.join(folder, "ic_launcher.png"))
        print("wrote", folder)


if __name__ == "__main__":
    main()
