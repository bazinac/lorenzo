#!/usr/bin/env python3
"""
Extends the four UpheavalPro BMFont sheets in android/assets/data/ with all
30 Czech diacritic characters (15 uppercase + 15 lowercase aliases pointing to
the same uppercase rects, matching UpheavalPro's all-caps design).

Idempotent: clears any previously added glyphs (id >= 128) and y >= 78 before
regenerating the Czech row.
"""

from pathlib import Path
from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
DATA_DIR = REPO_ROOT / "android" / "assets" / "data"

FONTS = [
    ("upheaval", True, (0, 0, 153)),
    ("upheaval2", False, (102, 102, 102)),
    ("upheavalGreen", False, (102, 204, 0)),
    ("upheavalRed", False, (255, 0, 0)),
]

# (uppercase char, lowercase char, base uppercase char, mark type)
CZECH_SPECS = [
    ("Á", "á", "A", "acute"),
    ("Č", "č", "C", "caron"),
    ("Ď", "ď", "D", "caron"),
    ("É", "é", "E", "acute"),
    ("Ě", "ě", "E", "caron"),
    ("Í", "í", "I", "acute"),
    ("Ň", "ň", "N", "caron"),
    ("Ó", "ó", "O", "acute"),
    ("Ř", "ř", "R", "caron"),
    ("Š", "š", "S", "caron"),
    ("Ť", "ť", "T", "caron"),
    ("Ú", "ú", "U", "acute"),
    ("Ů", "ů", "U", "ring"),
    ("Ý", "ý", "Y", "acute"),
    ("Ž", "ž", "Z", "caron"),
]

# Binary pixel masks (1 = solid inner stroke).
# For upheaval.png, a 1px white/AA border is wrapped around this mask.
MARKS = {
    "acute": [
        "....###",
        "...###.",
        "..###..",
        ".###...",
    ],
    "caron": [
        "##.....##",
        "###...###",
        ".###.###.",
        "..#####..",
    ],
    "ring": [
        ".#####.",
        "##...##",
        "##...##",
        ".#####.",
    ],
}

Y_PAD = 7
SHEET_START_Y = 82
CLEAR_Y = 76
GAP_X = 4
GAP_Y = 4


def parse_fnt(path: Path):
    header_lines = []
    char_lines = []
    footer_lines = []
    chars = {}

    for raw in path.read_text(encoding="utf-8").splitlines():
        if raw.startswith("char id="):
            fields = {}
            for token in raw.split()[1:]:
                k, v = token.split("=", 1)
                fields[k] = int(v)
            if fields["id"] < 128:
                char_lines.append(raw)
                chars[fields["id"]] = fields
        elif raw.startswith("chars count="):
            header_lines.append(raw)  # placeholder replaced on write
        elif raw.startswith("kernings "):
            footer_lines.append(raw)
        elif not char_lines and not footer_lines:
            header_lines.append(raw)
        else:
            footer_lines.append(raw)

    return header_lines, char_lines, footer_lines, chars


def render_mark_outlined(mask, inner_rgb):
    mh = len(mask)
    mw = len(mask[0])
    pad = 1
    out_w = mw + pad * 2
    out_h = mh + pad * 2

    def is_on(x, y):
        if 0 <= x < mw and 0 <= y < mh:
            return mask[y][x] == "#"
        return False

    img = Image.new("RGBA", (out_w, out_h), (0, 0, 0, 0))
    px = img.load()
    ir, ig, ib = inner_rgb

    for oy in range(out_h):
        for ox in range(out_w):
            mx = ox - pad
            my = oy - pad
            if is_on(mx, my):
                # Inside stroke: check if touching edge (4-connected) for crisp AA blend
                edge4 = (
                    not is_on(mx - 1, my)
                    or not is_on(mx + 1, my)
                    or not is_on(mx, my - 1)
                    or not is_on(mx, my + 1)
                )
                if edge4:
                    px[ox, oy] = (127, 127, 204, 255)
                else:
                    px[ox, oy] = (ir, ig, ib, 255)
            else:
                # White outer border (8-connected around the mask)
                near = False
                for dy in (-1, 0, 1):
                    for dx in (-1, 0, 1):
                        if dx == 0 and dy == 0:
                            continue
                        if is_on(mx + dx, my + dy):
                            near = True
                            break
                    if near:
                        break
                if near:
                    px[ox, oy] = (255, 255, 255, 255)
    return img


def render_mark_solid(mask, rgb):
    mh = len(mask)
    mw = len(mask[0])
    img = Image.new("RGBA", (mw, mh), (0, 0, 0, 0))
    px = img.load()
    r, g, b = rgb
    for y in range(mh):
        for x in range(mw):
            if mask[y][x] == "#":
                px[x, y] = (r, g, b, 255)
    return img


def format_char_line(cid, x, y, w, h, xoffset, yoffset, xadvance):
    return (
        f"char id={cid:<4d} x={x:<5d} y={y:<5d} width={w:<5d} height={h:<5d} "
        f"xoffset={xoffset:<5d} yoffset={yoffset:<5d} xadvance={xadvance:<5d} page=0  chnl=0 "
    )


def alpha_composite_clip(dst: Image.Image, src: Image.Image, dest_x: int, dest_y: int):
    # Safe alpha-over paste (handles edge clipping if any)
    dw, dh = dst.size
    sw, sh = src.size
    sx0 = max(0, -dest_x)
    sy0 = max(0, -dest_y)
    dx0 = max(0, dest_x)
    dy0 = max(0, dest_y)
    cw = min(sw - sx0, dw - dx0)
    ch = min(sh - sy0, dh - dy0)
    if cw <= 0 or ch <= 0:
        return
    crop = src.crop((sx0, sy0, sx0 + cw, sy0 + ch))
    dst.alpha_composite(crop, (dx0, dy0))


def process_font(name: str, outlined: bool, rgb):
    fnt_path = DATA_DIR / f"{name}.fnt"
    png_path = DATA_DIR / f"{name}.png"

    header_lines, char_lines, footer_lines, chars = parse_fnt(fnt_path)
    sheet = Image.open(png_path).convert("RGBA")

    # Clear previously generated area below CLEAR_Y so reruns stay clean
    clear_box = Image.new("RGBA", (sheet.width, sheet.height - CLEAR_Y), (0, 0, 0, 0))
    sheet.paste(clear_box, (0, CLEAR_Y))

    cur_x = 0
    cur_y = SHEET_START_Y
    row_max_h = 0
    new_char_lines = []

    for upper_ch, lower_ch, base_ch, mark_type in CZECH_SPECS:
        base = chars[ord(base_ch)]
        bw, bh = base["width"], base["height"]
        bx, by = base["x"], base["y"]
        base_crop = sheet.crop((bx, by, bx + bw, by + bh))

        mask = MARKS[mark_type]
        if outlined:
            mark_img = render_mark_outlined(mask, rgb)
        else:
            mark_img = render_mark_solid(mask, rgb)

        gh = bh + Y_PAD
        gw = max(bw, mark_img.width)

        if cur_x + gw > sheet.width:
            cur_x = 0
            cur_y += row_max_h + GAP_Y
            row_max_h = 0

        glyph = Image.new("RGBA", (gw, gh), (0, 0, 0, 0))
        base_dx = (gw - bw) // 2
        alpha_composite_clip(glyph, base_crop, base_dx, Y_PAD)

        mark_dx = (gw - mark_img.width) // 2
        # Slight optical shift right for acute so it sits nicely over the letter
        if mark_type == "acute":
            mark_dx = min(gw - mark_img.width, mark_dx + 1)
        # Outlined mark sits directly above the white base border (1px overlap blends cleanly)
        mark_dy = (Y_PAD - mark_img.height + 1) if outlined else (Y_PAD - mark_img.height - 1)
        alpha_composite_clip(glyph, mark_img, mark_dx, mark_dy)

        sheet.alpha_composite(glyph, (cur_x, cur_y))

        new_yoffset = base["yoffset"] - Y_PAD
        new_xoffset = base["xoffset"] - base_dx
        xadv = base["xadvance"]

        new_char_lines.append(
            format_char_line(ord(upper_ch), cur_x, cur_y, gw, gh, new_xoffset, new_yoffset, xadv)
        )
        new_char_lines.append(
            format_char_line(ord(lower_ch), cur_x, cur_y, gw, gh, new_xoffset, new_yoffset, xadv)
        )

        cur_x += gw + GAP_X
        row_max_h = max(row_max_h, gh)

    all_char_lines = char_lines + new_char_lines
    updated_header = []
    for line in header_lines:
        if line.startswith("chars count="):
            updated_header.append(f"chars count={len(all_char_lines)}")
        else:
            updated_header.append(line)

    out_lines = updated_header + all_char_lines + footer_lines
    fnt_path.write_text("\n".join(out_lines) + "\n", encoding="utf-8")
    sheet.save(png_path)
    print(f"{name}: wrote {len(all_char_lines)} chars (added {len(new_char_lines)} Czech entries)")


def main():
    for name, outlined, rgb in FONTS:
        process_font(name, outlined, rgb)


if __name__ == "__main__":
    main()
