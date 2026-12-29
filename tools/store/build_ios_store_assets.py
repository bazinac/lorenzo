#!/usr/bin/env python3
"""
Builds Apple App Store Connect icon assets and enforces strict opaque RGB PNGs
for all iOS screenshots under store_assets/ios/.

Outputs:
  - store_assets/ios/icon_1024.png            (1024x1024 strict opaque RGB PNG)
  - store_assets/ios/AppIcon.appiconset/      (Complete iOS AppIcon asset catalog + Contents.json)
  - Validates & strips alpha from every PNG in:
      iphone_6.9_en/ (2868x1320 RGB)
      iphone_6.9_cs/ (2868x1320 RGB)
      ipad_13_en/    (2752x2064 RGB)
      ipad_13_cs/    (2752x2064 RGB)
  - Optional: copies curated preview PNGs into --preview-dir for artifact embedding.
"""
import argparse
import json
import math
import shutil
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "android" / "res"
IOS_OUT = ROOT / "store_assets" / "ios"

EXPECTED_SIZES = {
    "iphone_6.3_en": (2622, 1206),
    "iphone_6.3_cs": (2622, 1206),
    "iphone_6.9_en": (2868, 1320),
    "iphone_6.9_cs": (2868, 1320),
    "ipad_13_en": (2752, 2064),
    "ipad_13_cs": (2752, 2064),
}

APPICON_SPECS = [
    ("iphone", "20x20", "2x", 40),
    ("iphone", "20x20", "3x", 60),
    ("iphone", "29x29", "2x", 58),
    ("iphone", "29x29", "3x", 87),
    ("iphone", "40x40", "2x", 80),
    ("iphone", "40x40", "3x", 120),
    ("iphone", "60x60", "2x", 120),
    ("iphone", "60x60", "3x", 180),
    ("ipad", "20x20", "1x", 20),
    ("ipad", "20x20", "2x", 40),
    ("ipad", "29x29", "1x", 29),
    ("ipad", "29x29", "2x", 58),
    ("ipad", "40x40", "1x", 40),
    ("ipad", "40x40", "2x", 80),
    ("ipad", "76x76", "1x", 76),
    ("ipad", "76x76", "2x", 152),
    ("ipad", "83.5x83.5", "2x", 167),
    ("ios-marketing", "1024x1024", "1x", 1024),
]


def resize_fit(img: Image.Image, max_w: int, max_h: int) -> Image.Image:
    w, h = img.size
    scale = min(max_w / w, max_h / h)
    return img.resize((max(1, int(round(w * scale))), max(1, int(round(h * scale)))), Image.LANCZOS)


def paste_with_shadow(canvas: Image.Image, sprite: Image.Image, x: int, y: int,
                      dx: int = 8, dy: int = 24, blur: float = 20.0, alpha_scale: float = 0.34):
    pad = int(math.ceil(blur * 3)) + max(abs(dx), abs(dy)) + 8
    sw, sh = sprite.size
    sh_canvas = Image.new("RGBA", (sw + pad * 2, sh + pad * 2), (0, 0, 0, 0))
    sa = sprite.split()[3].point(lambda p: int(p * alpha_scale))
    sil = Image.merge("RGBA", (
        Image.new("L", (sw, sh), 10),
        Image.new("L", (sw, sh), 18),
        Image.new("L", (sw, sh), 34),
        sa,
    ))
    sh_canvas.alpha_composite(sil, (pad + dx, pad + dy))
    sh_canvas = sh_canvas.filter(ImageFilter.GaussianBlur(blur))
    canvas.alpha_composite(sh_canvas, (x - pad, y - pad))
    canvas.alpha_composite(sprite, (x, y))


def make_icon_1024() -> Image.Image:
    """Full-bleed 1024x1024 opaque RGB App Store icon matching store_assets/icon_512.png."""
    size = 1024
    img = Image.new("RGBA", (size, size), (142, 170, 181, 255))
    px = img.load()
    cx, cy = size * 0.50, size * 0.45
    for y in range(size):
        t = y / (size - 1)
        base_r = 128 + 30 * (1.0 - t)
        base_g = 160 + 26 * (1.0 - t)
        base_b = 176 + 22 * (1.0 - t)
        for x in range(size):
            dx = (x - cx) / (size * 0.58)
            dy = (y - cy) / (size * 0.58)
            glow = max(0.0, 1.0 - (dx * dx + dy * dy)) ** 1.7 * 36.0
            px[x, y] = (
                int(max(0, min(255, base_r + glow))),
                int(max(0, min(255, base_g + glow))),
                int(max(0, min(255, base_b + glow * 0.85))),
                255,
            )

    fg = Image.open(RES / "drawable-nodpi" / "ic_launcher_foreground.png").convert("RGBA")
    bb = fg.getbbox()
    lor = resize_fit(fg.crop(bb) if bb else fg, 784, 784)
    # Subtle RGB unsharp mask after scaling 432 -> 784 so feathers/eyes stay crisp
    r, g, b, a = lor.split()
    rgb = Image.merge("RGB", (r, g, b)).filter(ImageFilter.UnsharpMask(radius=1.2, percent=55, threshold=3))
    rr, gg, bb_ch = rgb.split()
    lor = Image.merge("RGBA", (rr, gg, bb_ch, a))

    fx = (size - lor.width) // 2 + 8
    fy = (size - lor.height) // 2 - 8
    paste_with_shadow(img, lor, fx, fy, dx=8, dy=24, blur=20.0, alpha_scale=0.34)

    rgb_icon = img.convert("RGB")
    out_path = IOS_OUT / "icon_1024.png"
    rgb_icon.save(out_path, "PNG", optimize=True)
    print(f"Wrote {out_path} ({rgb_icon.size}, {rgb_icon.mode})")
    return rgb_icon


def make_appiconset(icon_1024: Image.Image):
    """Generates complete Xcode AppIcon.appiconset with opaque RGB PNGs + Contents.json."""
    iconset = IOS_OUT / "AppIcon.appiconset"
    iconset.mkdir(parents=True, exist_ok=True)
    entries = []
    written = {}
    for idiom, size_pt, scale, px_size in APPICON_SPECS:
        fname = f"icon_{px_size}.png"
        if px_size not in written:
            scaled = icon_1024 if px_size == 1024 else icon_1024.resize((px_size, px_size), Image.LANCZOS)
            scaled.convert("RGB").save(iconset / fname, "PNG", optimize=True)
            written[px_size] = fname
        entries.append({
            "filename": fname,
            "idiom": idiom,
            "scale": scale,
            "size": size_pt,
        })
    contents = {
        "images": entries,
        "info": {"author": "xcode", "version": 1},
    }
    with open(iconset / "Contents.json", "w", encoding="utf-8") as f:
        json.dump(contents, f, indent=2)
    print(f"Wrote {iconset} ({len(written)} unique opaque RGB PNG sizes + Contents.json)")


def sanitize_and_validate_screenshots():
    """Strips alpha channels (strict RGB) and validates exact Apple App Store dimensions."""
    total = 0
    for folder, expected_size in EXPECTED_SIZES.items():
        d = IOS_OUT / folder
        if not d.exists():
            print(f"WARNING: Missing folder {d}")
            continue
        pngs = sorted(d.glob("*.png"))
        for p in pngs:
            im = Image.open(p)
            if im.size != expected_size:
                raise RuntimeError(f"Dimension mismatch for {p}: got {im.size}, expected {expected_size}")
            if im.mode != "RGB":
                im = im.convert("RGB")
                im.save(p, "PNG", optimize=True)
            # Re-verify saved file
            check = Image.open(p)
            assert check.mode == "RGB", f"{p} is still {check.mode}"
            assert check.size == expected_size, f"{p} size changed to {check.size}"
            total += 1
        print(f"Validated {folder}: {len(pngs)} opaque RGB PNGs @ {expected_size[0]}x{expected_size[1]}")
    print(f"TOTAL VALIDATED iOS SCREENSHOTS: {total}")


def copy_previews(preview_dir: Path):
    preview_dir.mkdir(parents=True, exist_ok=True)
    pairs = [
        (IOS_OUT / "icon_1024.png", "icon_1024.png"),
        (IOS_OUT / "iphone_6.9_en" / "01_main_menu.png", "iphone_01_main_menu.png"),
        (IOS_OUT / "iphone_6.9_en" / "02_gameplay_czechia.png", "iphone_02_gameplay_czechia.png"),
        (IOS_OUT / "iphone_6.9_en" / "04_gameplay_japan.png", "iphone_04_gameplay_japan.png"),
        (IOS_OUT / "iphone_6.9_en" / "05_flight_atlas_map.png", "iphone_05_flight_atlas_map.png"),
        (IOS_OUT / "iphone_6.9_en" / "07_how_to_play.png", "iphone_07_how_to_play.png"),
        (IOS_OUT / "iphone_6.9_en" / "08_victory_japan.png", "iphone_08_victory_japan.png"),
        (IOS_OUT / "ipad_13_en" / "01_main_menu.png", "ipad_01_main_menu.png"),
        (IOS_OUT / "ipad_13_en" / "04_gameplay_japan.png", "ipad_04_gameplay_japan.png"),
        (IOS_OUT / "ipad_13_en" / "05_flight_atlas_map.png", "ipad_05_flight_atlas_map.png"),
        (IOS_OUT / "ipad_13_cs" / "01_main_menu_cs.png", "ipad_01_main_menu_cs.png"),
    ]
    for src, dst_name in pairs:
        if src.exists():
            shutil.copy2(src, preview_dir / dst_name)
    print(f"Copied preview images to {preview_dir}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview-dir", type=Path, default=None)
    args = parser.parse_args()

    IOS_OUT.mkdir(parents=True, exist_ok=True)
    icon = make_icon_1024()
    make_appiconset(icon)
    sanitize_and_validate_screenshots()
    if args.preview_dir is not None:
        copy_previews(args.preview_dir)


if __name__ == "__main__":
    main()
