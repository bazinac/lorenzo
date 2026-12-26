#!/usr/bin/env python3
"""
Generate authentic, non-AI-slop Google Play Store graphics directly from
Lorenzo's real in-game artwork and baked UpheavalPro bitmap font sheets:
  - store_assets/icon_512.png          (512x512 full-bleed App Icon)
  - store_assets/feature_graphic_en.png (1024x500 EN Feature Graphic)
  - store_assets/feature_graphic_cs.png (1024x500 CS Feature Graphic)
"""
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageOps

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "android" / "assets" / "data"
RES = ROOT / "android" / "res"
OUT = ROOT / "store_assets"


class BitmapFont:
    def __init__(self, fnt_path: Path, png_path: Path):
        self.sheet = Image.open(png_path).convert("RGBA")
        self.chars = {}
        self.line_height = 32
        with open(fnt_path, "r", encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if line.startswith("common "):
                    for tok in line.split()[1:]:
                        if tok.startswith("lineHeight="):
                            self.line_height = int(tok.split("=")[1])
                elif line.startswith("char "):
                    d = {}
                    for tok in line.split()[1:]:
                        if "=" in tok:
                            k, v = tok.split("=", 1)
                            d[k] = int(v)
                    if "id" in d:
                        self.chars[d["id"]] = d

    def render(self, text: str, scale: float = 1.0, tint=(255, 255, 255, 255),
               shadow_offset=(3, 4), shadow_alpha=185) -> Image.Image:
        raw_w = 0
        raw_h = self.line_height + 28
        for ch in text:
            info = self.chars.get(ord(ch)) or self.chars.get(ord(ch.upper())) or self.chars.get(32)
            if info:
                raw_w += info["xadvance"]
        raw_w = max(1, raw_w + 20)
        base = Image.new("RGBA", (raw_w, raw_h), (0, 0, 0, 0))
        x = 8
        y_off = 14
        for ch in text:
            info = self.chars.get(ord(ch)) or self.chars.get(ord(ch.upper())) or self.chars.get(32)
            if not info:
                continue
            cw, ch_h = info["width"], info["height"]
            if cw > 0 and ch_h > 0:
                crop = self.sheet.crop((info["x"], info["y"], info["x"] + cw, info["y"] + ch_h))
                base.alpha_composite(crop, (x + info["xoffset"], y_off + info["yoffset"]))
            x += info["xadvance"]

        bbox = base.getbbox()
        if bbox:
            base = base.crop((max(0, bbox[0] - 2), max(0, bbox[1] - 2),
                              min(base.width, bbox[2] + 2), min(base.height, bbox[3] + 2)))

        if abs(scale - 1.0) > 1e-3:
            nw = max(1, int(round(base.width * scale)))
            nh = max(1, int(round(base.height * scale)))
            base = base.resize((nw, nh), Image.LANCZOS)

        r, g, b, a = base.split()
        tr, tg, tb, ta = tint
        r = r.point(lambda p: (p * tr) // 255)
        g = g.point(lambda p: (p * tg) // 255)
        b = b.point(lambda p: (p * tb) // 255)
        a = a.point(lambda p: (p * ta) // 255)
        tinted = Image.merge("RGBA", (r, g, b, a))

        if shadow_offset:
            sx, sy = shadow_offset
            blur_pad = 10
            out_w = tinted.width + abs(sx) + blur_pad * 2
            out_h = tinted.height + abs(sy) + blur_pad * 2
            out = Image.new("RGBA", (out_w, out_h), (0, 0, 0, 0))
            sh_layer = Image.new("RGBA", (out_w, out_h), (0, 0, 0, 0))
            sh_a = a.point(lambda p: (p * shadow_alpha) // 255)
            sh_img = Image.merge("RGBA", (
                Image.new("L", tinted.size, 8),
                Image.new("L", tinted.size, 14),
                Image.new("L", tinted.size, 28),
                sh_a,
            ))
            sh_layer.alpha_composite(sh_img, (blur_pad + max(0, sx), blur_pad + max(0, sy)))
            sh_layer = sh_layer.filter(ImageFilter.GaussianBlur(2.0))
            out.alpha_composite(sh_layer, (0, 0))
            out.alpha_composite(tinted, (blur_pad + max(0, -sx), blur_pad + max(0, -sy)))
            bb = out.getbbox()
            return out.crop(bb) if bb else out
        return tinted


def paste_with_shadow(canvas: Image.Image, sprite: Image.Image, x: int, y: int,
                      dx: int = 5, dy: int = 10, blur: float = 8.0, alpha_scale: float = 0.36):
    """Composites sprite onto canvas with a properly padded Gaussian drop shadow (zero clipping box!)."""
    pad = int(math.ceil(blur * 3)) + max(abs(dx), abs(dy)) + 4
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


def resize_fit(img: Image.Image, max_w: int, max_h: int) -> Image.Image:
    """Scales image UP or DOWN proportionally to fit within (max_w, max_h)."""
    w, h = img.size
    scale = min(max_w / w, max_h / h)
    return img.resize((max(1, int(round(w * scale))), max(1, int(round(h * scale)))), Image.LANCZOS)


def extract_lorenzo_hero() -> Image.Image:
    """Extracts crisp transparent Lorenzo from gameLogo.png / ic_launcher_foreground.png."""
    fg = Image.open(RES / "drawable-nodpi" / "ic_launcher_foreground.png").convert("RGBA")
    bb = fg.getbbox()
    return fg.crop(bb) if bb else fg


def extract_food_cutout(sheet_path: Path, col: int, row: int, cols: int, rows: int) -> Image.Image:
    sh = Image.open(sheet_path).convert("RGBA")
    cw = sh.width // cols
    ch = sh.height // rows
    tile = sh.crop((col * cw, row * ch, (col + 1) * cw, (row + 1) * ch))
    bb = tile.getbbox()
    return tile.crop(bb) if bb else tile


def extract_regional_food(name: str) -> Image.Image:
    manifest = ASSETS / "regional_foods.txt"
    sheet = Image.open(ASSETS / "tex_regional_foods.png").convert("RGBA")
    with open(manifest, "r", encoding="utf-8") as f:
        for line in f:
            parts = [p.strip() for p in line.strip().split(",")]
            if len(parts) == 5 and parts[0] == name:
                x, y, w, h = map(int, parts[1:])
                tile = sheet.crop((x, y, x + w, y + h))
                bb = tile.getbbox()
                return tile.crop(bb) if bb else tile
    raise ValueError(f"Food not found: {name}")


def draw_flag_cz(draw: ImageDraw.ImageDraw, x: int, y: int, w: int, h: int):
    draw.rectangle([x, y, x + w, y + h // 2], fill=(246, 248, 252, 255))
    draw.rectangle([x, y + h // 2, x + w, y + h], fill=(215, 20, 26, 255))
    draw.polygon([(x, y), (x + w // 2, y + h // 2), (x, y + h)], fill=(17, 69, 126, 255))
    draw.rectangle([x, y, x + w, y + h], outline=(255, 255, 255, 235), width=2)


def draw_flag_jp(draw: ImageDraw.ImageDraw, x: int, y: int, w: int, h: int):
    draw.rectangle([x, y, x + w, y + h], fill=(250, 250, 252, 255))
    r = int(h * 0.30)
    cx, cy = x + w // 2, y + h // 2
    draw.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(188, 0, 45, 255))
    draw.rectangle([x, y, x + w, y + h], outline=(255, 255, 255, 235), width=2)


def make_icon_512():
    """Full-bleed 512x512 Google Play App Icon matching the authentic adaptive icon."""
    size = 512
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

    # Fit Lorenzo generously (scaled UP cleanly to 392px within the safe zone)
    lor = resize_fit(extract_lorenzo_hero(), 392, 392)
    fx = (size - lor.width) // 2 + 4
    fy = (size - lor.height) // 2 - 4
    paste_with_shadow(img, lor, fx, fy, dx=4, dy=12, blur=10.0, alpha_scale=0.34)

    out_path = OUT / "icon_512.png"
    img.convert("RGB").save(out_path, "PNG", optimize=True)
    print(f"Wrote {out_path} ({img.size})")


def make_feature_graphic(lang: str):
    """1024x500 authentic Feature Graphic composed purely from in-game artwork."""
    W, H = 1024, 500
    font = BitmapFont(ASSETS / "upheaval.fnt", ASSETS / "upheaval.png")

    # 1. Crisp alpine-to-golden-horizon sky gradient
    canvas = Image.new("RGBA", (W, H), (44, 96, 158, 255))
    px = canvas.load()
    for y in range(H):
        t = y / (H - 1)
        r = int(28 + 132 * (t ** 1.25))
        g = int(76 + 128 * (t ** 1.1))
        b = int(146 + 86 * (t ** 0.9))
        for x in range(W):
            # Subtle warm sunrise tint toward Japan on the right
            east = (x / W) ** 1.6
            warm = east * (0.35 + 0.65 * t)
            rr = min(255, int(r + warm * 68))
            gg = min(255, int(g + warm * 34))
            bb = max(0, int(b - warm * 18))
            px[x, y] = (rr, gg, bb, 255)

    # 2. Subtle vintage Eurasia Flight Atlas watermark across the upper sky
    fmap = Image.open(ASSETS / "flight_map.png").convert("RGBA")
    fmap = ImageOps.fit(fmap, (W, H), method=Image.LANCZOS)
    fmap_mask = Image.new("L", (W, H), 0)
    fmpx = fmap_mask.load()
    for y in range(H):
        # Gently fade map out toward bottom where Mt. Fuji horizon sits
        v = max(0.0, 1.0 - max(0.0, (y - 140) / 240.0))
        a = int(42 * v)
        for x in range(W):
            fmpx[x, y] = a
    fmap.putalpha(fmap_mask)
    canvas.alpha_composite(fmap, (0, 0))

    # 3. Real Mt. Fuji horizon (horizon_japan.png) naturally blended across the full bottom
    hor_jp = Image.open(ASSETS / "horizon_japan.png").convert("RGBA")
    hor_jp = ImageOps.fit(hor_jp, (W, H), method=Image.LANCZOS)
    # Use a smooth vertical fade from y=85 down to y=260 so Fuji peak rises naturally into the sky
    hr, hg, hb, ha = hor_jp.split()
    hpx = ha.load()
    for y in range(H):
        if y < 65:
            scale = 0.0
        elif y < 230:
            scale = ((y - 65) / 165.0) ** 1.25
        else:
            scale = 1.0
        for x in range(W):
            hpx[x, y] = int(hpx[x, y] * scale * 0.94)
    hor_jp.putalpha(ha)
    canvas.alpha_composite(hor_jp, (0, 0))

    # 4. Left-side dark gradient scrim for crisp text legibility
    scrim = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    spx = scrim.load()
    for y in range(H):
        for x in range(W):
            left_s = max(0.0, 1.0 - x / 640.0) ** 1.4
            top_s = max(0.0, 1.0 - y / 220.0) * 0.20
            a = int(min(175, left_s * 165 + top_s * 85))
            spx[x, y] = (12, 22, 46, a)
    canvas.alpha_composite(scrim, (0, 0))

    # 5. Fluffy real in-game cloud platforms cleanly framing the right flying action
    cloud = Image.open(ASSETS / "tex_platform.png").convert("RGBA")
    c_main = cloud.resize((300, 62), Image.LANCZOS)
    canvas.alpha_composite(c_main, (672, 404))

    # 6. Authentic Lorenzo hero artwork (generously sized & crisp shadow)
    lor = resize_fit(extract_lorenzo_hero(), 336, 336)
    lx, ly = 648, 42
    # Warm sun-halo behind Lorenzo
    glow = Image.new("RGBA", (420, 420), (0, 0, 0, 0))
    gdraw = ImageDraw.Draw(glow)
    gdraw.ellipse([60, 60, 360, 360], fill=(255, 244, 200, 92))
    glow = glow.filter(ImageFilter.GaussianBlur(34))
    canvas.alpha_composite(glow, (lx - 42, ly - 38))
    paste_with_shadow(canvas, lor, lx, ly, dx=6, dy=14, blur=9.0, alpha_scale=0.36)

    # 7. Curated floating in-game items (cleanly spaced, ZERO collisions with wings, pill, or text!)
    lard_sheet = Image.open(ASSETS / "lard.png").convert("RGBA")
    lard_full = resize_fit(lard_sheet.crop((74, 0, 148, 120)), 58, 92)
    khachapuri = resize_fit(extract_regional_food("KHACHAPURI"), 72, 72)
    ramen = resize_fit(extract_regional_food("RAMEN"), 74, 74)
    sake = resize_fit(extract_regional_food("SAKE"), 64, 64)

    for item, (ix, iy) in [
        (lard_full, (592, 344)),
        (khachapuri, (554, 152)),
        (ramen, (922, 304)),
        (sake, (932, 118)),
    ]:
        paste_with_shadow(canvas, item, ix, iy, dx=3, dy=6, blur=5.0, alpha_scale=0.38)

    # 8. Authentic UpheavalPro game-font title, localized subtitle & route row
    draw = ImageDraw.Draw(canvas, "RGBA")
    if lang == "cs":
        title_main = "LORENZO"
        title_sub = "CHROCHTAJÍCÍ AERONAUT"
        tagline = "Z ČESKA DO JAPONSKA"
        pill_text = "10 ZEMÍ  |  9 000 KM  |  75 JÍDEL"
    else:
        title_main = "LORENZO"
        title_sub = "THE GRUNTY AERONAUT"
        tagline = "CZECHIA TO JAPAN"
        pill_text = "10 COUNTRIES  |  9,000 KM  |  75 FOODS"

    t1 = font.render(title_main, scale=2.80, tint=(255, 230, 82, 255), shadow_offset=(5, 6), shadow_alpha=225)
    t2 = font.render(title_sub, scale=1.24, tint=(255, 255, 255, 255), shadow_offset=(3, 4), shadow_alpha=215)
    t3 = font.render(tagline, scale=1.14, tint=(152, 238, 255, 255), shadow_offset=(3, 4), shadow_alpha=205)

    canvas.alpha_composite(t1, (48, 52))
    canvas.alpha_composite(t2, (52, 160))

    # Clean route row: [CZ] CZECHIA TO JAPAN [JP]
    flag_y = 244
    draw_flag_cz(draw, 52, flag_y, 50, 32)
    canvas.alpha_composite(t3, (116, flag_y - 4))
    jp_x = 116 + t3.width + 12
    draw_flag_jp(draw, jp_x, flag_y, 50, 32)

    # Subtle golden dotted route arc underneath the tagline leading toward Lorenzo
    for i in range(9):
        t = i / 8.0
        px_d = int(124 + t * 340)
        py_d = int(336 - math.sin(t * math.pi) * 26)
        draw.ellipse([px_d - 4, py_d - 4, px_d + 4, py_d + 4], fill=(255, 224, 96, 220))

    # Crisp dark-navy gold-rimmed stat pill cleanly placed in bottom-left
    tpill = font.render(pill_text, scale=0.86, tint=(255, 246, 212, 255), shadow_offset=(2, 2), shadow_alpha=170)
    pill_w = tpill.width + 38
    pill_h = 54
    px0, py0 = 48, 396
    draw.rounded_rectangle([px0, py0, px0 + pill_w, py0 + pill_h], radius=14,
                           fill=(16, 26, 50, 232), outline=(255, 210, 82, 245), width=3)
    canvas.alpha_composite(tpill, (px0 + 19, py0 + (pill_h - tpill.height) // 2 + 1))

    out_path = OUT / f"feature_graphic_{lang}.png"
    canvas.convert("RGB").save(out_path, "PNG", optimize=True)
    print(f"Wrote {out_path} ({canvas.size})")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    make_icon_512()
    make_feature_graphic("en")
    make_feature_graphic("cs")


if __name__ == "__main__":
    main()
