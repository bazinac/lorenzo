#!/usr/bin/env python3
"""Generate 10 visual per-level asset overview cards directly from Lorenzo's real game assets and configs."""
import csv
import re
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

REPO_ROOT = Path(__file__).resolve().parents[2]
ARTIFACT_DIR = Path("/Users/bazinac/.gemini/antigravity/brain/bc7fc1c6-0cec-45c7-b172-92b5a39db36c")
OUT_DIR = ARTIFACT_DIR / "assets_overview"

ASSETS_DIR = REPO_ROOT / "android/assets"


def load_font(size: int, bold: bool = False):
    candidates = [
        "/System/Library/Fonts/Supplemental/Arial Bold.ttf" if bold else "/System/Library/Fonts/Supplemental/Arial.ttf",
        "/System/Library/Fonts/Helvetica.ttc",
        "/System/Library/Fonts/SFNS.ttf",
    ]
    for p in candidates:
        if Path(p).exists():
            try:
                return ImageFont.truetype(p, size)
            except Exception:
                pass
    return ImageFont.load_default()


def hex_to_rgb(val: int):
    return ((val >> 16) & 0xFF, (val >> 8) & 0xFF, val & 0xFF)


def load_food_sprites():
    """Read exact coordinates from GameAssets.java + regional_foods.txt."""
    sprites = {}
    regional_kinds = set()

    tex_map = {
        "bonusesTex": Image.open(ASSETS_DIR / "data/tex_bonuses.png").convert("RGBA"),
        "malusesTex": Image.open(ASSETS_DIR / "data/tex_maluses.png").convert("RGBA"),
        "neutralsTex": Image.open(ASSETS_DIR / "data/tex_neutrals.png").convert("RGBA"),
        "specialsTex": Image.open(ASSETS_DIR / "data/tex_specials.png").convert("RGBA"),
    }
    ga_src = (REPO_ROOT / "core/src/com/vocom/Helpers/GameAssets.java").read_text(encoding="utf-8")
    for kind, tex_var, x, y in re.findall(r'putFood\(Food\.Kind\.([A-Z0-9_]+),\s*(\w+),\s*(\d+),\s*(\d+)\)', ga_src):
        if tex_var in tex_map:
            sprites[kind] = tex_map[tex_var].crop((int(x), int(y), int(x) + 75, int(y) + 75))

    reg_sheet = Image.open(ASSETS_DIR / "data/tex_regional_foods.png").convert("RGBA")
    for line in (ASSETS_DIR / "data/regional_foods.txt").read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line:
            continue
        k, x, y, w, h = line.split(",")
        sprites[k] = reg_sheet.crop((int(x), int(y), int(x) + int(w), int(y) + int(h)))
        regional_kinds.add(k)
    return sprites, regional_kinds


def load_food_specs():
    """Parse lard deltas and special effects from FoodRegistry.java."""
    specs = {}
    src = (REPO_ROOT / "core/src/com/vocom/Journey/FoodRegistry.java").read_text(encoding="utf-8")
    for m in re.finditer(
        r'put\(Kind\.([A-Z0-9_]+),\s*EffectType\.(\w+),\s*(-?\d+)(?:,\s*SpecialEffectType\.(\w+),\s*"([^"]+)")?',
        src
    ):
        kind, eff, lard, spec_eff, tint = m.groups()
        specs[kind] = {
            "effect": eff,
            "lard": int(lard),
            "special": spec_eff or "NONE",
            "tint": tint or "",
        }
    return specs


def parse_kind_list(expr: str):
    return re.findall(r'Kind\.([A-Z0-9_]+)', expr)


def load_countries():
    """Parse all 10 CountryConfig definitions from JourneyConfig.java."""
    src = (REPO_ROOT / "core/src/com/vocom/Journey/JourneyConfig.java").read_text(encoding="utf-8")
    pattern = re.compile(
        r'list\.add\(new CountryConfig\(\s*'
        r'(\d+),\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*'
        r'(\d+),\s*(\d+),\s*0x([0-9A-Fa-f]{6}),\s*0x([0-9A-Fa-f]{6}),\s*'
        r'"([^"]+)",\s*([\d.]+)f,\s*AmbientParticles\.(\w+),\s*"([^"]+)",\s*'
        r'(-?\d+),\s*(\d+),\s*(\d+),\s*([\d.]+)f,\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*'
        r'(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*'
        r'(Arrays\.asList\([^)]*\)|Collections\.singletonList\([^)]*\)),\s*'
        r'(Arrays\.asList\([^)]*\)|Collections\.singletonList\([^)]*\)),\s*'
        r'(Arrays\.asList\([^)]*\)|Collections\.singletonList\([^)]*\)),\s*'
        r'(Arrays\.asList\([^)]*\)|Collections\.singletonList\([^)]*\))\s*'
        r'\)\);',
        re.S
    )
    countries = []
    for m in pattern.finditer(src):
        g = m.groups()
        countries.append({
            "idx": int(g[0]),
            "slug": g[1],
            "name": g[2],
            "subtitle": g[3],
            "floor_start": int(g[4]),
            "floor_end": int(g[5]),
            "sky_hex": g[6].upper(),
            "cloud_hex": g[7].upper(),
            "horizon_path": g[8],
            "parallax": float(g[9]),
            "particles": g[10],
            "music_path": g[11],
            "scroll_speed": int(g[12]),
            "min_width": int(g[13]),
            "max_width": int(g[14]),
            "gravity": float(g[15]),
            "bonuses": parse_kind_list(g[29]),
            "neutrals": parse_kind_list(g[30]),
            "maluses": parse_kind_list(g[31]),
            "specials": parse_kind_list(g[32]),
        })
    assert len(countries) == 10, f"Expected 10 countries, parsed {len(countries)}"
    return countries


def load_music_meta():
    meta = {
        "data/baltic_levity.mp3": ("Baltic Levity", "Kevin MacLeod (CC BY 4.0)")
    }
    p = REPO_ROOT / "art_src/music_attribution.csv"
    if p.exists():
        for r in csv.DictReader(open(p, encoding="utf-8")):
            meta[f"data/{r['filename']}"] = (r["track_title"], r["artist"])
    return meta


def render_card(c, sprites, regional_kinds, food_specs, music_meta) -> Path:
    W = 1040
    PAD = 24
    INNER_W = W - 2 * PAD
    TILE_W, TILE_H = 114, 114
    GAP = 10
    COLS = 8

    sections = [
        ("SPECIAL", c["specials"], (245, 190, 75)),
        ("BONUSES (+ lard)", c["bonuses"], (92, 204, 128)),
        ("NEUTRALS (+ lard)", c["neutrals"], (140, 190, 235)),
        ("MALUSES (- lard)", c["maluses"], (235, 102, 102)),
    ]

    # Measure total height dynamically
    header_h = 88
    horizon_h = 248
    sec_heights = []
    for _, items, _ in sections:
        nrows = max(1, (len(items) + COLS - 1) // COLS)
        sec_heights.append(30 + nrows * (TILE_H + GAP) + 10)
    H = PAD + header_h + 14 + horizon_h + 18 + sum(sec_heights) + PAD

    img = Image.new("RGB", (W, H), (22, 27, 38))
    dr = ImageDraw.Draw(img)

    f_title = load_font(28, bold=True)
    f_sub = load_font(16, bold=False)
    f_sec = load_font(15, bold=True)
    f_lbl = load_font(11, bold=True)
    f_small = load_font(11, bold=False)
    f_badge = load_font(10, bold=True)

    sky_rgb = hex_to_rgb(int(c["sky_hex"], 16))
    cloud_rgb = hex_to_rgb(int(c["cloud_hex"], 16))

    # Header band
    dr.rounded_rectangle([PAD, PAD, W - PAD, PAD + header_h], radius=10, fill=(32, 40, 56), outline=(58, 70, 94))
    dr.text((PAD + 18, PAD + 14), f"{c['idx'] + 1:02d}. {c['name']}", fill=(250, 252, 255), font=f_title)
    dr.text((PAD + 18, PAD + 50), c["subtitle"], fill=(180, 200, 224), font=f_sub)

    km_start = (c["floor_start"] - 1) * 18
    km_end = c["floor_end"] * 18
    m_title, m_artist = music_meta.get(c["music_path"], (Path(c["music_path"]).name, ""))
    meta_r1 = f"Floors {c['floor_start']}-{c['floor_end']}  |  {km_start:,}-{km_end:,} km  |  Particles: {c['particles']}"
    meta_r2 = f"Music: {m_title} ({Path(c['music_path']).name})  |  Speed {c['scroll_speed']}  |  Width {c['min_width']}-{c['max_width']}px"
    dr.text((W - PAD - 560, PAD + 18), meta_r1, fill=(224, 234, 246), font=f_small)
    dr.text((W - PAD - 560, PAD + 38), meta_r2, fill=(166, 186, 210), font=f_small)

    # Sky & cloud color swatches
    sx = W - PAD - 210
    sy = PAD + 59
    dr.rectangle([sx, sy, sx + 18, sy + 16], fill=sky_rgb, outline=(220, 220, 220))
    dr.text((sx + 24, sy + 1), f"Sky #{c['sky_hex']}", fill=(200, 215, 232), font=f_small)
    dr.rectangle([sx + 106, sy, sx + 124, sy + 16], fill=cloud_rgb, outline=(220, 220, 220))
    dr.text((sx + 130, sy + 1), f"#{c['cloud_hex']}", fill=(200, 215, 232), font=f_small)

    # Horizon preview composited on actual country sky color
    hy = PAD + header_h + 14
    sky_canvas = Image.new("RGBA", (INNER_W, horizon_h), sky_rgb + (255,))
    h_img = Image.open(ASSETS_DIR / c["horizon_path"]).convert("RGBA")
    hw, hh = h_img.size
    # Scale horizon cleanly to fit width and anchor to bottom
    scale = INNER_W / max(1, hw)
    nh = min(horizon_h - 8, int(round(hh * scale)))
    nw = int(round(hw * (nh / hh)))
    h_res = h_img.resize((nw, nh), Image.Resampling.LANCZOS)
    hx = (INNER_W - nw) // 2
    hy_off = horizon_h - nh
    sky_canvas.alpha_composite(h_res, (hx, hy_off))
    img.paste(sky_canvas.convert("RGB"), (PAD, hy))
    dr.rectangle([PAD, hy, W - PAD, hy + horizon_h], outline=(68, 82, 108), width=2)
    # File tag badge top-left of horizon
    dr.rounded_rectangle([PAD + 10, hy + 10, PAD + 250, hy + 32], radius=5, fill=(18, 22, 32))
    dr.text((PAD + 18, hy + 14), f"BG: {Path(c['horizon_path']).name} ({hw}x{hh})", fill=(235, 242, 250), font=f_small)

    # Food sections
    cy = hy + horizon_h + 18
    for (sec_label, items, accent), sh in zip(sections, sec_heights):
        dr.rectangle([PAD, cy + 3, PAD + 5, cy + 20], fill=accent)
        dr.text((PAD + 14, cy + 2), f"{sec_label}  ({len(items)})", fill=accent, font=f_sec)
        ty = cy + 28
        for i, kind in enumerate(items):
            r, col = divmod(i, COLS)
            tx = PAD + col * (TILE_W + GAP)
            ty_cell = ty + r * (TILE_H + GAP)
            is_new = kind in regional_kinds

            # Tile frame with sky-blue interior matching in-game look
            dr.rounded_rectangle([tx, ty_cell, tx + TILE_W, ty_cell + TILE_H], radius=7,
                                 fill=(158, 212, 245), outline=(accent if is_new else (70, 82, 104)),
                                 width=(2 if is_new else 1))
            # Draw bottom label strip inside tile
            dr.rectangle([tx + 1, ty_cell + TILE_H - 30, tx + TILE_W - 1, ty_cell + TILE_H - 1], fill=(20, 26, 36))

            sp = sprites.get(kind)
            if sp:
                # Center 75x75 sprite over sky blue
                sp_fit = sp.copy()
                sp_fit.thumbnail((75, 75), Image.Resampling.LANCZOS)
                px = tx + (TILE_W - sp_fit.width) // 2
                py = ty_cell + (TILE_H - 30 - sp_fit.height) // 2
                tile_bg = Image.new("RGBA", sp_fit.size, (158, 212, 245, 255))
                img.paste(Image.alpha_composite(tile_bg, sp_fit).convert("RGB"), (px, py))

            if is_new:
                dr.rounded_rectangle([tx + 4, ty_cell + 4, tx + 38, ty_cell + 18], radius=3, fill=(240, 180, 40))
                dr.text((tx + 8, ty_cell + 5), "NEW", fill=(20, 20, 20), font=f_badge)

            spec = food_specs.get(kind, {"lard": 0, "special": "NONE"})
            lard = spec["lard"]
            lard_str = f"+{lard} lard" if lard > 0 else f"{lard} lard"
            if spec["special"] != "NONE":
                lard_str = f"{lard_str} ({spec['special']})"
            short_name = kind.replace("_", " ")
            if len(short_name) > 15:
                short_name = short_name[:14] + "."
            dr.text((tx + 6, ty_cell + TILE_H - 27), short_name, fill=(245, 248, 252), font=f_lbl)
            dr.text((tx + 6, ty_cell + TILE_H - 14), lard_str, fill=accent, font=f_small)
        cy += sh

    out_path = OUT_DIR / f"level_{c['idx'] + 1:02d}_{c['slug']}.png"
    img.save(out_path, optimize=True)
    return out_path


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    sprites, regional_kinds = load_food_sprites()
    food_specs = load_food_specs()
    countries = load_countries()
    music_meta = load_music_meta()

    for c in countries:
        p = render_card(c, sprites, regional_kinds, food_specs, music_meta)
        print(f"Wrote {p} ({p.stat().st_size // 1024} KB)")

    print(f"Done: {len(countries)} level cards, {len(sprites)} food sprites ({len(regional_kinds)} regional)")


if __name__ == "__main__":
    main()
