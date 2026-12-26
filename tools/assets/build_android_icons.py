#!/usr/bin/env python3
"""Build crisp, truly round & adaptive Android launcher icons from Lorenzo's real artwork.

Outputs:
  - android/res/drawable-nodpi/ic_launcher_foreground.png (432x432 RGBA, pig inside 66% safe zone)
  - android/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png (rounded-rect #8EAAB5 sky)
  - android/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_round.png (true anti-aliased circle)
  - android/res/drawable-{mdpi,hdpi,xhdpi,xxhdpi}/ic_launcher.png (transparent pig fallback)
"""
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

REPO_ROOT = Path(__file__).resolve().parents[2]
SRC_LOGO = REPO_ROOT / "android/assets/data/gameLogo.png"
RES_DIR = REPO_ROOT / "android/res"
BG_RGB = (0x8E, 0xAA, 0xB5)

DENSITIES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}


def extract_transparent_pig() -> Image.Image:
    """Crop winged Lorenzo from gameLogo.png and remove pure white background cleanly."""
    im = Image.open(SRC_LOGO).convert("RGBA")
    # Lorenzo occupies the left/upper portion; text starts around x=280, y=340
    w, h = im.size
    crop = im.crop((0, 0, int(w * 0.56), int(h * 0.84)))
    arr = np.array(crop, dtype=np.float32)
    ch, cw, _ = arr.shape
    rgb = arr[:, :, :3]

    # Cut out any stray black logo edge near bottom-right corner if present
    # Flood-fill near-white background starting from all 4 outer edges
    dist_to_white = np.linalg.norm(rgb - 255.0, axis=2)
    bg = np.zeros((ch, cw), dtype=bool)
    q = deque()
    tol = 28.0
    for x in range(cw):
        if dist_to_white[0, x] < tol:
            bg[0, x] = True; q.append((0, x))
        if dist_to_white[ch - 1, x] < tol:
            bg[ch - 1, x] = True; q.append((ch - 1, x))
    for y in range(ch):
        if dist_to_white[y, 0] < tol and not bg[y, 0]:
            bg[y, 0] = True; q.append((y, 0))
        if dist_to_white[y, cw - 1] < tol and not bg[y, cw - 1]:
            bg[y, cw - 1] = True; q.append((y, cw - 1))

    while q:
        cy, cx = q.popleft()
        for ny, nx in ((cy - 1, cx), (cy + 1, cx), (cy, cx - 1), (cy, cx + 1)):
            if 0 <= ny < ch and 0 <= nx < cw and not bg[ny, nx]:
                if dist_to_white[ny, nx] < tol:
                    bg[ny, nx] = True
                    q.append((ny, nx))

    # Soften & defringe bright border pixels next to transparent bg
    alpha = np.where(bg, 0.0, 255.0)
    # Remove any detached tiny black corner pixel from text label
    # Keep largest connected foreground component
    fg = ~bg
    labels = np.zeros((ch, cw), dtype=np.int32)
    best_id = 0
    best_sz = 0
    cid = 0
    for y in range(ch):
        for x in range(cw):
            if fg[y, x] and labels[y, x] == 0:
                cid += 1
                qq = deque([(y, x)])
                labels[y, x] = cid
                sz = 0
                while qq:
                    cy, cx = qq.popleft()
                    sz += 1
                    for ny, nx in ((cy - 1, cx), (cy + 1, cx), (cy, cx - 1), (cy, cx + 1)):
                        if 0 <= ny < ch and 0 <= nx < cw and fg[ny, nx] and labels[ny, nx] == 0:
                            labels[ny, nx] = cid
                            qq.append((ny, nx))
                if sz > best_sz:
                    best_sz = sz
                    best_id = cid
    fg = labels == best_id
    alpha = np.where(fg, 255, 0).astype(np.uint8)
    mask = Image.fromarray(alpha).filter(ImageFilter.GaussianBlur(radius=0.6))
    a_arr = np.array(mask, dtype=np.float32)
    a_arr = np.clip((a_arr - 28.0) * (255.0 / 227.0), 0.0, 255.0).astype(np.uint8)

    out = crop.copy()
    out.putalpha(Image.fromarray(a_arr))
    bbox = out.getbbox()
    if bbox:
        out = out.crop(bbox)
    return out


def make_centered_on_canvas(pig: Image.Image, size: int, fit_ratio: float) -> Image.Image:
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    target = int(round(size * fit_ratio))
    p = pig.copy()
    p.thumbnail((target, target), Image.Resampling.LANCZOS)
    canvas.paste(p, ((size - p.width) // 2, (size - p.height) // 2), p)
    return canvas


def make_round_icon(pig: Image.Image, size: int) -> Image.Image:
    """Anti-aliased 4x supersampled true circular icon with transparent outer corners."""
    ss = size * 4
    circle = Image.new("RGBA", (ss, ss), (0, 0, 0, 0))
    dr = ImageDraw.Draw(circle)
    dr.ellipse([0, 0, ss - 1, ss - 1], fill=BG_RGB + (255,))
    base = circle.resize((size, size), Image.Resampling.LANCZOS)
    fg = make_centered_on_canvas(pig, size, 0.78)
    base.alpha_composite(fg)
    return base


def make_legacy_icon(pig: Image.Image, size: int) -> Image.Image:
    """Anti-aliased 4x supersampled rounded-square icon matching modern Android style."""
    ss = size * 4
    rect = Image.new("RGBA", (ss, ss), (0, 0, 0, 0))
    dr = ImageDraw.Draw(rect)
    dr.rounded_rectangle([0, 0, ss - 1, ss - 1], radius=int(ss * 0.22), fill=BG_RGB + (255,))
    base = rect.resize((size, size), Image.Resampling.LANCZOS)
    fg = make_centered_on_canvas(pig, size, 0.78)
    base.alpha_composite(fg)
    return base


def main():
    pig = extract_transparent_pig()
    print(f"Extracted transparent Lorenzo pig: {pig.size} {pig.mode}")

    # 1. Adaptive foreground (432x432 RGBA; 66% safe zone -> fit_ratio 0.58 gives generous margin)
    fg_dir = RES_DIR / "drawable-nodpi"
    fg_dir.mkdir(parents=True, exist_ok=True)
    fg_432 = make_centered_on_canvas(pig, 432, 0.58)
    fg_path = fg_dir / "ic_launcher_foreground.png"
    fg_432.save(fg_path, optimize=True)
    print(f"Wrote {fg_path} ({fg_432.size})")

    # 2. Remove old opaque XML inset wrapper if present (avoids AAPT2 duplicate name error)
    old_xml = RES_DIR / "drawable-v26/ic_launcher_foreground.xml"
    if old_xml.exists():
        old_xml.unlink()
        print(f"Removed {old_xml}")

    # 3. Legacy square/rounded + true round mipmaps
    for dpi, sz in DENSITIES.items():
        mdir = RES_DIR / f"mipmap-{dpi}"
        mdir.mkdir(parents=True, exist_ok=True)
        make_legacy_icon(pig, sz).save(mdir / "ic_launcher.png", optimize=True)
        make_round_icon(pig, sz).save(mdir / "ic_launcher_round.png", optimize=True)
        print(f"Wrote mipmap-{dpi} ({sz}px): ic_launcher.png + ic_launcher_round.png")

    # 4. Also refresh drawable-* fallbacks as true round icons so nothing stays an opaque white square
    for dpi in ("mdpi", "hdpi", "xhdpi", "xxhdpi"):
        sz = DENSITIES[dpi]
        ddir = RES_DIR / f"drawable-{dpi}"
        if ddir.exists():
            make_round_icon(pig, sz).save(ddir / "ic_launcher.png", optimize=True)
            print(f"Wrote drawable-{dpi}/ic_launcher.png ({sz}px)")


if __name__ == "__main__":
    main()
