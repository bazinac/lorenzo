#!/usr/bin/env python3
"""
Production Option C BMFont generator for Lorenzo.

Outputs two crisp 1024x1024 RGBA AngelCode BMFont atlases into android/assets/data/:
  1. upheaval.{fnt,png}  (fontDisplay): Fixed Retro UpheavalPro upscaled 2x with
     solid pure white interior, crisp 3px dark-navy (#0B1222) outer outline, subtle
     drop shadow, +2px tracking, all 30 Czech diacritics, and synthesized –, —, •.
  2. ui_roboto.{fnt,png} (fontUi): Clean unstroked Roboto-Bold 48px (Apache 2.0)
     for effortless mixed-case reading on cards, menus, Almanac, and gameplay pills.

Idempotent: reads original untouched source from art_src/upheaval_orig.{fnt,png}.
"""
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

REPO_ROOT = Path(__file__).resolve().parents[2]
ORIG_FNT = REPO_ROOT / "art_src" / "upheaval_orig.fnt"
ORIG_PNG = REPO_ROOT / "art_src" / "upheaval_orig.png"
OUT_DIR = REPO_ROOT / "android" / "assets" / "data"
ROBOTO_TTF = Path("/Users/bazinac/Library/Android/sdk/platforms/android-29/data/fonts/Roboto-Bold.ttf")

CZECH_CHARS = "ÁČĎÉĚÍŇÓŘŠŤÚŮÝŽáčďéěíňóřšťúůýž"
EXTRA_CHARS = "–—•"
ASCII_CHARS = "".join(chr(c) for c in range(32, 127))

_seen = set()
CHARSET = []
for _ch in ASCII_CHARS + CZECH_CHARS + EXTRA_CHARS:
    if _ch not in _seen:
        _seen.add(_ch)
        CHARSET.append(_ch)
CHARSET = "".join(CHARSET)


def dilate_max(mask: Image.Image, radius: int) -> Image.Image:
    """Smooth circular stroke dilation using PIL ImageChops.lighter."""
    if radius <= 0:
        return Image.new("L", mask.size, 0)
    w, h = mask.size
    out = Image.new("L", (w, h), 0)
    r2 = radius * radius + 1.0
    for dy in range(-radius, radius + 1):
        for dx in range(-radius, radius + 1):
            if dx * dx + dy * dy <= r2:
                shifted = ImageChops.offset(mask, dx, dy)
                if dx > 0:
                    shifted.paste(0, (0, 0, dx, h))
                elif dx < 0:
                    shifted.paste(0, (w + dx, 0, w, h))
                if dy > 0:
                    shifted.paste(0, (0, 0, w, dy))
                elif dy < 0:
                    shifted.paste(0, (0, h + dy, w, h))
                out = ImageChops.lighter(out, shifted)
    return out


def write_bmfont(out_base: Path, atlas_img: Image.Image, face_name: str, font_size: int,
                 line_height: int, base_px: int, glyph_records: list):
    png_name = out_base.name + ".png"
    png_path = out_base.with_suffix(".png")
    fnt_path = out_base.with_suffix(".fnt")
    atlas_img.save(png_path, "PNG", optimize=True)

    lines = [
        f'info face="{face_name}" size={font_size} bold=1 italic=0 charset="" unicode=1 stretchH=100 smooth=1 aa=1 padding=2,2,2,2 spacing=2,2 outline=0',
        f'common lineHeight={line_height} base={base_px} scaleW={atlas_img.width} scaleH={atlas_img.height} pages=1 packed=0 alphaChnl=0 redChnl=4 greenChnl=4 blueChnl=4',
        f'page id=0 file="{png_name}"',
        f'chars count={len(glyph_records)}',
    ]
    for rec in glyph_records:
        lines.append(
            f'char id={rec["id"]:<5} x={rec["x"]:<5} y={rec["y"]:<5} '
            f'width={rec["w"]:<5} height={rec["h"]:<5} '
            f'xoffset={rec["xo"]:<5} yoffset={rec["yo"]:<5} '
            f'xadvance={rec["xa"]:<5} page=0  chnl=15'
        )
    fnt_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Wrote {fnt_path} ({len(glyph_records)} chars, atlas {atlas_img.size}, {png_path.stat().st_size // 1024} KB)")


def pack_atlas(rendered: list, atlas_size: int = 1024, cell_pad: int = 5) -> Image.Image:
    packable = [r for r in rendered if r["img"] is not None]
    packable.sort(key=lambda r: -r["h"])
    atlas = Image.new("RGBA", (atlas_size, atlas_size), (0, 0, 0, 0))
    px = cell_pad
    py = cell_pad
    shelf_h = 0
    for r in packable:
        w, h = r["w"], r["h"]
        if px + w + cell_pad > atlas_size:
            px = cell_pad
            py += shelf_h + cell_pad
            shelf_h = 0
        if py + h + cell_pad > atlas_size:
            raise RuntimeError(f"Atlas overflow at {atlas_size}x{atlas_size} (y={py}, h={h})")
        atlas.paste(r["img"], (px, py))
        r["x"] = px
        r["y"] = py
        px += w + cell_pad
        shelf_h = max(shelf_h, h)
    for r in rendered:
        if r["img"] is None:
            r["x"] = 0
            r["y"] = 0
    return atlas


def wrap_outlined_glyph(up_mask: Image.Image, stroke_width: int, stroke_rgb=(11, 18, 34)) -> tuple:
    """Takes a white alpha glyph mask, wraps with dark outer stroke + 2px subtle shadow."""
    pad = stroke_width + 4
    tile_w = up_mask.width + pad * 2 + 2
    tile_h = up_mask.height + pad * 2 + 2
    fill_mask = Image.new("L", (tile_w, tile_h), 0)
    fill_mask.paste(up_mask, (pad, pad))

    stroke_mask = dilate_max(fill_mask, stroke_width)
    tile = Image.new("RGBA", (tile_w, tile_h), (0, 0, 0, 0))

    sh_mask = Image.new("L", (tile_w, tile_h), 0)
    sh_mask.paste(stroke_mask, (2, 2))
    sh_a = sh_mask.point(lambda a: int(a * 0.50))
    tile.alpha_composite(Image.merge("RGBA", (
        Image.new("L", (tile_w, tile_h), 0),
        Image.new("L", (tile_w, tile_h), 0),
        Image.new("L", (tile_w, tile_h), 0),
        sh_a,
    )))

    tile.alpha_composite(Image.merge("RGBA", (
        Image.new("L", (tile_w, tile_h), stroke_rgb[0]),
        Image.new("L", (tile_w, tile_h), stroke_rgb[1]),
        Image.new("L", (tile_w, tile_h), stroke_rgb[2]),
        stroke_mask,
    )))

    tile.alpha_composite(Image.merge("RGBA", (
        Image.new("L", (tile_w, tile_h), 255),
        Image.new("L", (tile_w, tile_h), 255),
        Image.new("L", (tile_w, tile_h), 255),
        fill_mask,
    )))

    bb = tile.getbbox()
    if bb is None:
        return None, 0, 0
    return tile.crop(bb), bb[0] - pad, bb[1] - pad + 2


def build_fixed_upheaval(upscale: int = 2, stroke_width: int = 3, stroke_rgb=(11, 18, 34)):
    assert ORIG_FNT.exists() and ORIG_PNG.exists(), "Missing art_src/upheaval_orig.{fnt,png}"
    sheet = Image.open(ORIG_PNG).convert("RGBA")

    line_h_src = 21
    base_src = 16
    src_chars = []
    for line in ORIG_FNT.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line.startswith("common "):
            for tok in line.split()[1:]:
                if tok.startswith("lineHeight="):
                    line_h_src = int(tok.split("=")[1])
                elif tok.startswith("base="):
                    base_src = int(tok.split("=")[1])
        elif line.startswith("char "):
            d = {}
            for tok in line.split()[1:]:
                if "=" in tok:
                    k, v = tok.split("=", 1)
                    d[k] = int(v)
            if "id" in d:
                src_chars.append(d)

    line_height = line_h_src * upscale + 4
    base_px = base_src * upscale + 2

    present_ids = set()
    rendered = []
    for d in src_chars:
        cid = d["id"]
        present_ids.add(cid)
        w, h = d["width"], d["height"]
        xo = d["xoffset"] * upscale
        yo = d["yoffset"] * upscale
        xa = d["xadvance"] * upscale + (2 if cid != 32 else 4)
        if w <= 0 or h <= 0:
            rendered.append({
                "id": cid, "img": None, "w": 0, "h": 0,
                "xo": 0, "yo": base_px, "xa": max(1, xa)
            })
            continue

        crop = sheet.crop((d["x"], d["y"], d["x"] + w, d["y"] + h))
        cw, ch_h = crop.size
        interior = Image.new("L", (cw, ch_h), 0)
        spx = crop.load()
        ipx = interior.load()
        for yy in range(ch_h):
            for xx in range(cw):
                r, g, b, a = spx[xx, yy]
                if a > 60 and (b - r > 35) and (b - g > 35):
                    ipx[xx, yy] = 255
                elif a > 128 and r < 110 and g < 110 and b > 90:
                    ipx[xx, yy] = 255

        up_mask = interior.resize((cw * upscale, ch_h * upscale), Image.NEAREST)
        up_mask = up_mask.filter(ImageFilter.GaussianBlur(0.35))
        up_mask = up_mask.point(lambda v: 0 if v < 64 else (255 if v > 192 else int((v - 64) * 2)))

        cropped, dx, dy = wrap_outlined_glyph(up_mask, stroke_width, stroke_rgb)
        if cropped is None:
            rendered.append({
                "id": cid, "img": None, "w": 0, "h": 0,
                "xo": 0, "yo": base_px, "xa": max(1, xa)
            })
            continue
        rendered.append({
            "id": cid, "img": cropped,
            "w": cropped.width, "h": cropped.height,
            "xo": xo + dx, "yo": yo + dy, "xa": max(1, xa)
        })

    # Synthesize crisp retro en-dash (–), em-dash (—), and bullet (•) matching Upheaval stroke thickness
    synth_specs = [
        (0x2013, "en-dash", 24, 6, 17, 28),   # wide dash
        (0x2014, "em-dash", 38, 6, 17, 42),   # extra wide dash
        (0x2022, "bullet",  12, 12, 14, 18),  # square/rounded retro bullet
    ]
    for code, kind, gw, gh, yo_base, xa in synth_specs:
        if code in present_ids:
            continue
        mask = Image.new("L", (gw, gh), 0)
        dr = ImageDraw.Draw(mask)
        if kind == "bullet":
            dr.rounded_rectangle([0, 0, gw - 1, gh - 1], radius=3, fill=255)
        else:
            dr.rectangle([0, 0, gw - 1, gh - 1], fill=255)
        cropped, dx, dy = wrap_outlined_glyph(mask, stroke_width, stroke_rgb)
        rendered.append({
            "id": code, "img": cropped,
            "w": cropped.width, "h": cropped.height,
            "xo": dx + 2, "yo": yo_base + dy, "xa": xa
        })
        present_ids.add(code)

    rendered.sort(key=lambda r: r["id"])
    atlas = pack_atlas(rendered, atlas_size=1024, cell_pad=5)
    write_bmfont(OUT_DIR / "upheaval", atlas, "UpheavalProFixed", 32 * upscale, line_height, base_px, rendered)


def build_roboto_ui(font_size: int = 48, atlas_size: int = 1024):
    assert ROBOTO_TTF.exists(), f"Missing Roboto-Bold.ttf: {ROBOTO_TTF}"
    font = ImageFont.truetype(str(ROBOTO_TTF), font_size)
    ascent, descent = font.getmetrics()
    extra_top = 10
    extra_bot = 6
    line_height = ascent + descent
    base_px = ascent
    pad_x = 6

    rendered = []
    for ch in CHARSET:
        code = ord(ch)
        adv = int(round(font.getlength(ch)))
        if ch == " ":
            rendered.append({
                "id": code, "img": None, "w": 0, "h": 0,
                "xo": 0, "yo": base_px, "xa": max(1, adv)
            })
            continue

        bb = font.getbbox(ch, anchor="ls")
        tile_w = max(8, (bb[2] - bb[0]) + pad_x * 2 + 8)
        tile_h = max(8, (bb[3] - bb[1]) + extra_top + extra_bot + 8)
        ox = pad_x + 4 - bb[0]
        oy = extra_top + 4 - bb[1]

        fill_mask = Image.new("L", (tile_w, tile_h), 0)
        ImageDraw.Draw(fill_mask).text((ox, oy), ch, font=font, fill=255, anchor="ls")
        tile = Image.merge("RGBA", (
            Image.new("L", (tile_w, tile_h), 255),
            Image.new("L", (tile_w, tile_h), 255),
            Image.new("L", (tile_w, tile_h), 255),
            fill_mask,
        ))
        crop = tile.getbbox()
        if crop is None:
            rendered.append({
                "id": code, "img": None, "w": 0, "h": 0,
                "xo": 0, "yo": base_px, "xa": max(1, adv)
            })
            continue
        cropped = tile.crop(crop)
        rendered.append({
            "id": code, "img": cropped,
            "w": cropped.width, "h": cropped.height,
            "xo": crop[0] - ox,
            "yo": crop[1] - (oy - base_px),
            "xa": max(1, adv)
        })

    rendered.sort(key=lambda r: r["id"])
    atlas = pack_atlas(rendered, atlas_size=atlas_size, cell_pad=5)
    write_bmfont(OUT_DIR / "ui_roboto", atlas, "Roboto-Bold-Clean", font_size, line_height, base_px, rendered)


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    build_fixed_upheaval(upscale=2, stroke_width=3, stroke_rgb=(11, 18, 34))
    build_roboto_ui(font_size=48, atlas_size=1024)


if __name__ == "__main__":
    main()
