#!/usr/bin/env python3
"""Deterministic true-silhouette builder for Lorenzo's real-photo regional food spritesheet.

Matches Lorenzo's original 2014 collage style (tex_bonuses / tex_maluses / tex_neutrals / tex_specials):
- ZERO circular or elliptical photo medallions.
- ZERO AI-generated imagery (100% real Wikimedia Commons CC0 / PD / CC-BY / CC-BY-SA photos).
- True organic silhouettes lifted via macOS Vision (VNGenerateForegroundInstanceMaskRequest),
  native PNG alpha, adaptive studio flood-fill, or per-row studio bottle scan.

Outputs:
  - android/assets/data/tex_regional_foods.png  (600x450 RGBA, 8x6 grid of 75x75 cells)
  - android/assets/data/regional_foods.txt      (UTF-8 manifest: KIND_NAME,x,y,w,h)
  - art_src/foods_attribution.csv               (kind,source_url,author,license)
  - /tmp/lorenzo_foods/qa_preview.png           (dark-sky + light-sky QA sheet + legacy comparison)
"""
import csv
import json
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageEnhance, ImageFilter

REPO_ROOT = Path(__file__).resolve().parents[2]
TMP_ROOT = Path("/tmp/lorenzo_foods")

OUT_PNG = REPO_ROOT / "android/assets/data/tex_regional_foods.png"
OUT_TXT = REPO_ROOT / "android/assets/data/regional_foods.txt"
OUT_CSV = REPO_ROOT / "art_src/foods_attribution.csv"
QA_PREVIEW = TMP_ROOT / "qa_preview.png"

CELL = 75
PAD = 2
INNER = CELL - 2 * PAD  # 71x71
COLS = 8

# Placeholder recipes — finalized after visually inspecting fresh v5 Wikipedia/Commons candidates.
# Tuple: (KIND, source_tag, cand_idx, mode, crop_norm, params)
# mode:
#   "vision"  : load pre-lifted RGBA PNG from params["vision_path"] (or run vision_cutout first)
#   "alpha"   : use source PNG's native alpha channel
#   "rowscan" : per-row horizontal border scan (upright studio bottles/glasses)
#   "flood"   : multi-corner solid-background flood-fill + largest component cleanup
RECIPES = [
    # Priority 1 — All 9 Country Specials
    ("VODKA",          "v1", 1, "vision",  None, {"vision_path": "vision_existing/VODKA.png"}),
    ("OUZO",           "v1", 1, "vision",  None, {"vision_path": "vision_existing/OUZO.png"}),
    ("TURKISH_COFFEE", "v5", 1, "vision",  None, {"vision_path": "vision_v5/TURKISH_COFFEE_1.png"}),
    ("QVEVRI_WINE",    "v3", 0, "vision",  None, {"vision_path": "vision_existing/QVEVRI_WINE.png"}),
    ("CHILI_MASALA",   "v1", 1, "vision",  None, {"vision_path": "vision_existing/CHILI_MASALA.png"}),
    ("YAK_BUTTER_TEA", "v1", 0, "vision",  None, {"vision_path": "vision_existing/YAK_BUTTER_TEA.png"}),
    ("BAIJIU",         "v1", 0, "vision",  None, {"vision_path": "vision_existing/BAIJIU.png"}),
    ("SOJU",           "v1", 0, "vision",  None, {"vision_path": "vision_existing/SOJU.png"}),
    ("SAKE",           "v3", 5, "vision",  None, {"vision_path": "vision_existing/SAKE.png"}),

    # Priority 2 — Greece
    ("GYROS",          "v5", 3, "vision",  None, {"vision_path": "vision_v5/GYROS.png"}),
    ("BAKLAVA",        "v5", 2, "vision",  None, {"vision_path": "vision_v5/BAKLAVA.png"}),
    ("MOUSSAKA",       "v5", 0, "vision",  None, {"vision_path": "vision_v5/MOUSSAKA.png"}),
    ("OLIVES",         "v5", 3, "vision",  None, {"vision_path": "vision_v5/OLIVES.png"}),

    # Turkey
    ("DONER_KEBAB",    "v1", 0, "vision",  None, {"vision_path": "vision_existing/DONER_KEBAB.png"}),
    ("BOREK",          "v1", 0, "vision",  None, {"vision_path": "vision_existing/BOREK.png"}),
    ("LOKUM",          "v4", 3, "vision",  None, {"vision_path": "vision_existing/LOKUM.png"}),
    ("SIMIT",          "v1", 0, "vision",  None, {"vision_path": "vision_existing/SIMIT.png"}),

    # Georgia
    ("KHACHAPURI",     "v5", 2, "vision",  None, {"vision_path": "vision_v5/KHACHAPURI_2.png", "meta_kind": "KHACHAPURI_ADJ"}),
    ("KHINKALI",       "v5", 2, "vision",  None, {"vision_path": "vision_v5/KHINKALI.png"}),
    ("CHURCHKHELA",    "v5", 4, "vision",  None, {"vision_path": "vision_v5/CHURCHKHELA.png"}),

    # Russia
    ("PELMENI",        "v1", 0, "vision",  None, {"vision_path": "vision_existing/PELMENI.png"}),
    ("BLINI",          "v1", 0, "vision",  None, {"vision_path": "vision_existing/BLINI.png"}),
    ("PIROZHKI",       "v1", 1, "vision",  None, {"vision_path": "vision_existing/PIROZHKI.png"}),
    ("BORSCHT",        "v5", 0, "vision",  None, {"vision_path": "vision_v5/BORSCHT.png"}),

    # India
    ("SAMOSA",         "v5", 0, "vision",  None, {"vision_path": "vision_v5/SAMOSA.png"}),
    ("BUTTER_CHICKEN", "v5", 9, "vision",  (0.24, 0.0, 1.0, 1.0), {"vision_path": "vision_v5/BC2_9.png", "meta_kind": "BUTTER_CHICKEN_2"}),
    ("GULAB_JAMUN",    "v5", 4, "vision",  None, {"vision_path": "vision_v5/GULAB_JAMUN_4.png"}),
    ("NAAN",           "v1", 0, "vision",  None, {"vision_path": "vision_existing/NAAN.png"}),

    # Nepal
    ("MOMOS",          "v1", 0, "vision",  None, {"vision_path": "vision_existing/MOMOS.png"}),
    ("SEL_ROTI",       "v1", 0, "vision",  None, {"vision_path": "vision_existing/SEL_ROTI.png"}),
    ("DAL_BHAT",       "v5", 1, "vision",  None, {"vision_path": "vision_v5/DAL_BHAT_1.png"}),

    # China
    ("BAOZI",          "v5", 3, "vision",  None, {"vision_path": "vision_v5/BAOZI.png"}),
    ("PEKING_DUCK",    "v5", 3, "vision",  None, {"vision_path": "vision_v5/PEKING_DUCK.png"}),
    ("MOONCAKE",       "v1", 0, "vision",  None, {"vision_path": "vision_existing/MOONCAKE.png"}),
    ("SPRING_ROLLS",   "v5", 0, "vision",  None, {"vision_path": "vision_v5/SPRING_ROLLS.png"}),

    # South Korea
    ("TTEOKBOKKI",     "v5", 1, "vision",  None, {"vision_path": "vision_v5/TTEOKBOKKI.png"}),
    ("CORN_DOG",       "v1", 1, "vision",  None, {"vision_path": "vision_existing/CORN_DOG.png"}),
    ("HOTTEOK",        "v5", 2, "vision",  None, {"vision_path": "vision_v5/HOTTEOK.png"}),

    # Japan
    ("RAMEN",          "v1", 0, "vision",  None, {"vision_path": "vision_existing/RAMEN.png"}),
    ("TEMPURA",        "v1", 0, "vision",  (0.0, 0.0, 1.0, 0.87), {"vision_path": "vision_existing/TEMPURA.png"}),
    ("TAKOYAKI",       "v5", 4, "vision",  None, {"vision_path": "vision_v5/TAKOYAKI_4.png"}),
    ("MOCHI",          "v1", 0, "vision",  None, {"vision_path": "vision_existing/MOCHI.png"}),
    ("ONIGIRI",        "v3", 0, "vision",  None, {"vision_path": "vision_existing/ONIGIRI.png"}),
]

SOURCE_DIRS = {
    "v1": (TMP_ROOT / "raw",    TMP_ROOT / "candidates.json"),
    "v2": (TMP_ROOT / "raw_v2", TMP_ROOT / "candidates_v2.json"),
    "v3": (TMP_ROOT / "raw_v3", TMP_ROOT / "candidates_v3.json"),
    "v4": (TMP_ROOT / "raw_v4", TMP_ROOT / "candidates_v4.json"),
    "v5": (TMP_ROOT / "raw_v5", TMP_ROOT / "candidates_v5.json"),
}


def load_metadata():
    meta = {}
    for tag, (_, jpath) in SOURCE_DIRS.items():
        if jpath.exists():
            with open(jpath, "r", encoding="utf-8") as f:
                meta[tag] = json.load(f)
    return meta


def find_raw_file(kind: str, tag: str, idx: int) -> Path:
    rdir, _ = SOURCE_DIRS[tag]
    for ext in (".png", ".jpg", ".jpeg", ".webp"):
        p = rdir / f"{kind}__{idx}{ext}"
        if p.exists():
            return p
    raise FileNotFoundError(f"Missing raw file for {kind} ({tag}[{idx}]) in {rdir}")


def crop_norm(im: Image.Image, box) -> Image.Image:
    if not box:
        return im
    w, h = im.size
    x0 = max(0, min(w - 1, int(round(box[0] * w))))
    y0 = max(0, min(h - 1, int(round(box[1] * h))))
    x1 = max(x0 + 1, min(w, int(round(box[2] * w))))
    y1 = max(y0 + 1, min(h, int(round(box[3] * h))))
    return im.crop((x0, y0, x1, y1))


def keep_largest_components(fg_mask: np.ndarray, keep_k: int = 1, min_frac: float = 0.04) -> np.ndarray:
    """Drop tiny detached noise specks by keeping only the top-K foreground connected components."""
    h, w = fg_mask.shape
    labels = np.zeros((h, w), dtype=np.int32)
    sizes = []
    cid = 0
    for y in range(h):
        for x in range(w):
            if fg_mask[y, x] and labels[y, x] == 0:
                cid += 1
                q = deque([(y, x)])
                labels[y, x] = cid
                cnt = 0
                while q:
                    cy, cx = q.popleft()
                    cnt += 1
                    for ny, nx in ((cy - 1, cx), (cy + 1, cx), (cy, cx - 1), (cy, cx + 1)):
                        if 0 <= ny < h and 0 <= nx < w and fg_mask[ny, nx] and labels[ny, nx] == 0:
                            labels[ny, nx] = cid
                            q.append((ny, nx))
                sizes.append((cnt, cid))
    if not sizes:
        return fg_mask
    sizes.sort(reverse=True)
    max_sz = sizes[0][0]
    keep_ids = {c for sz, c in sizes[:keep_k] if sz >= max_sz * min_frac}
    return np.isin(labels, list(keep_ids))


def vision_cutout_load(vision_path: str, keep_k: int = 0) -> Image.Image:
    """Load pre-segmented RGBA PNG generated by tools/assets/vision_cutout.swift."""
    full_path = Path(vision_path)
    if not full_path.is_absolute():
        full_path = TMP_ROOT / vision_path
    if not full_path.exists():
        raise FileNotFoundError(f"Missing Vision cutout PNG: {full_path}")
    rgba = Image.open(full_path).convert("RGBA")
    if max(rgba.size) > 480:
        rgba.thumbnail((480, 480), Image.Resampling.LANCZOS)
    if keep_k > 0:
        arr = np.array(rgba)
        fg = keep_largest_components(arr[:, :, 3] > 32, keep_k=keep_k, min_frac=0.05)
        arr[:, :, 3] = np.where(fg, arr[:, :, 3], 0)
        rgba = Image.fromarray(arr)
    return rgba


def rowscan_cutout(im: Image.Image, tol: float = 32.0) -> Image.Image:
    """Per-row horizontal border scan cutout for upright studio bottles & glasses."""
    rgba = im.convert("RGBA")
    if max(rgba.size) > 480:
        rgba.thumbnail((480, 480), Image.Resampling.LANCZOS)
    arr = np.array(rgba, dtype=np.float32)
    h, w, _ = arr.shape
    rgb = arr[:, :, :3]
    bg = np.zeros((h, w), dtype=bool)
    margin = max(3, w // 18)

    for y in range(h):
        left_ref = np.median(rgb[y, :margin], axis=0)
        for x in range(w):
            if np.linalg.norm(rgb[y, x] - left_ref) < tol:
                bg[y, x] = True
            else:
                break
        right_ref = np.median(rgb[y, w - margin:], axis=0)
        for x in range(w - 1, -1, -1):
            if np.linalg.norm(rgb[y, x] - right_ref) < tol:
                bg[y, x] = True
            else:
                break

    for y in range(h):
        if np.mean(bg[y, :]) > 0.94:
            bg[y, :] = True

    fg = keep_largest_components(~bg, keep_k=1)
    bg_ext = np.zeros((h, w), dtype=bool)
    q = deque()
    for x in range(w):
        if not fg[0, x]:
            bg_ext[0, x] = True; q.append((0, x))
        if not fg[h - 1, x]:
            bg_ext[h - 1, x] = True; q.append((h - 1, x))
    for y in range(h):
        if not fg[y, 0] and not bg_ext[y, 0]:
            bg_ext[y, 0] = True; q.append((y, 0))
        if not fg[y, w - 1] and not bg_ext[y, w - 1]:
            bg_ext[y, w - 1] = True; q.append((y, w - 1))
    while q:
        cy, cx = q.popleft()
        for ny, nx in ((cy - 1, cx), (cy + 1, cx), (cy, cx - 1), (cy, cx + 1)):
            if 0 <= ny < h and 0 <= nx < w and not fg[ny, nx] and not bg_ext[ny, nx]:
                bg_ext[ny, nx] = True
                q.append((ny, nx))

    alpha = np.where(bg_ext, 0, 255).astype(np.uint8)
    rgba.putalpha(Image.fromarray(alpha).filter(ImageFilter.GaussianBlur(radius=0.8)))
    return rgba


def flood_fill_cutout(im: Image.Image, tol: float = 40.0, keep_k: int = 1) -> Image.Image:
    """Multi-corner adaptive border flood-fill with connected-component cleanup."""
    rgba = im.convert("RGBA")
    if max(rgba.size) > 480:
        rgba.thumbnail((480, 480), Image.Resampling.LANCZOS)
    arr = np.array(rgba, dtype=np.float32)
    h, w, _ = arr.shape
    rgb = arr[:, :, :3]
    p = max(4, min(h, w) // 16)
    corner_refs = [
        np.median(rgb[:p, :p].reshape(-1, 3), axis=0),
        np.median(rgb[:p, -p:].reshape(-1, 3), axis=0),
        np.median(rgb[-p:, :p].reshape(-1, 3), axis=0),
        np.median(rgb[-p:, -p:].reshape(-1, 3), axis=0),
    ]
    min_dist = np.min(np.stack([np.linalg.norm(rgb - ref, axis=2) for ref in corner_refs], axis=0), axis=0)
    visited = np.zeros((h, w), dtype=bool)
    q = deque()
    for x in range(w):
        if min_dist[0, x] < tol:
            visited[0, x] = True; q.append((0, x))
        if min_dist[h - 1, x] < tol:
            visited[h - 1, x] = True; q.append((h - 1, x))
    for y in range(h):
        if min_dist[y, 0] < tol and not visited[y, 0]:
            visited[y, 0] = True; q.append((y, 0))
        if min_dist[y, w - 1] < tol and not visited[y, w - 1]:
            visited[y, w - 1] = True; q.append((y, w - 1))
    while q:
        cy, cx = q.popleft()
        for ny, nx in ((cy - 1, cx), (cy + 1, cx), (cy, cx - 1), (cy, cx + 1)):
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx] and min_dist[ny, nx] < tol:
                visited[ny, nx] = True
                q.append((ny, nx))
    fg = keep_largest_components(~visited, keep_k=keep_k, min_frac=0.04)
    rgba.putalpha(Image.fromarray(np.where(fg, 255, 0).astype(np.uint8)).filter(ImageFilter.GaussianBlur(radius=0.8)))
    return rgba


def clean_and_fit(rgba: Image.Image, trim_pad: int = 0) -> Image.Image:
    """Trim transparent margins, defringe faint halo pixels, boost readability, center in 75x75."""
    arr = np.array(rgba)
    arr[:, :, 3] = np.where(arr[:, :, 3] < 24, 0, arr[:, :, 3])
    rgba = Image.fromarray(arr)
    bbox = rgba.getbbox()
    if bbox:
        rgba = rgba.crop(bbox)

    w, h = rgba.size
    inner = INNER - 2 * trim_pad
    scale = min(inner / max(1, w), inner / max(1, h))
    nw = max(1, int(round(w * scale)))
    nh = max(1, int(round(h * scale)))
    resized = rgba.resize((nw, nh), Image.Resampling.LANCZOS)

    rgb = resized.convert("RGB")
    a_ch = resized.getchannel("A")
    rgb = ImageEnhance.Contrast(rgb).enhance(1.06)
    rgb = ImageEnhance.Color(rgb).enhance(1.10)
    rgb = ImageEnhance.Sharpness(rgb).enhance(1.18)

    # Tighten faint halo pixels cleanly without clipping thin stems/tips
    a_arr = np.array(a_ch, dtype=np.float32)
    a_clean = np.clip((a_arr - 18.0) * (255.0 / 237.0), 0.0, 255.0).astype(np.uint8)
    final_fg = rgb.convert("RGBA")
    final_fg.putalpha(Image.fromarray(a_clean))

    cell = Image.new("RGBA", (CELL, CELL), (0, 0, 0, 0))
    cell.paste(final_fg, ((CELL - nw) // 2, (CELL - nh) // 2), final_fg)
    return cell


def build_qa_preview(cells: list):
    """Render every 75x75 cell on dark navy + light sky, plus a legacy-cutout comparison row."""
    cols = 8
    rows = (len(cells) + cols - 1) // cols + 1  # +1 row for legacy comparison
    tw, th = 160, 110
    canvas = Image.new("RGB", (cols * tw, rows * th), (30, 34, 46))
    draw = ImageDraw.Draw(canvas)

    def draw_cell(r, c, label, img):
        x0, y0 = c * tw, r * th
        draw.rectangle([x0, y0, x0 + tw // 2, y0 + 82], fill=(24, 34, 54))
        draw.rectangle([x0 + tw // 2, y0, x0 + tw - 1, y0 + 82], fill=(158, 212, 245))
        draw.rectangle([x0, y0 + 82, x0 + tw - 1, y0 + th - 1], fill=(22, 24, 30))
        bg_dark = Image.new("RGBA", (CELL, CELL), (24, 34, 54, 255))
        bg_light = Image.new("RGBA", (CELL, CELL), (158, 212, 245, 255))
        canvas.paste(Image.alpha_composite(bg_dark, img).convert("RGB"), (x0 + 2, y0 + 3))
        canvas.paste(Image.alpha_composite(bg_light, img).convert("RGB"), (x0 + tw // 2 + 2, y0 + 3))
        draw.rectangle([x0, y0, x0 + tw - 1, y0 + th - 1], outline=(70, 75, 90))
        draw.text((x0 + 6, y0 + 88), label, fill=(240, 244, 250))

    for i, (kind, cell) in enumerate(cells):
        r, c = divmod(i, cols)
        draw_cell(r, c, f"{i+1:02d} {kind}", cell)

    # Bottom comparison row from original 2014 sheets
    comp_row = rows - 1
    bon = Image.open(REPO_ROOT / "android/assets/data/tex_bonuses.png").convert("RGBA")
    neu = Image.open(REPO_ROOT / "android/assets/data/tex_neutrals.png").convert("RGBA")
    mal = Image.open(REPO_ROOT / "android/assets/data/tex_maluses.png").convert("RGBA")
    spe = Image.open(REPO_ROOT / "android/assets/data/tex_specials.png").convert("RGBA")
    samples = [
        ("ORIG BURGER", bon.crop((75, 0, 150, 75))),
        ("ORIG CAKE", bon.crop((150, 0, 225, 75))),
        ("ORIG PIZZA", bon.crop((150, 75, 225, 150))),
        ("ORIG RICE", neu.crop((150, 75, 225, 150))),
        ("ORIG SUSHI", neu.crop((300, 75, 375, 150))),
        ("ORIG APPLE", mal.crop((0, 0, 75, 75))),
        ("ORIG AMANITA", spe.crop((0, 0, 75, 75))),
        ("ORIG BEER", spe.crop((75, 0, 150, 75))),
    ]
    for c, (label, img) in enumerate(samples):
        draw_cell(comp_row, c, label, img)

    canvas.save(QA_PREVIEW)
    print(f"Saved QA preview -> {QA_PREVIEW} ({canvas.size})")


def main():
    meta_all = load_metadata()
    rows = (len(RECIPES) + COLS - 1) // COLS
    sheet = Image.new("RGBA", (COLS * CELL, rows * CELL), (0, 0, 0, 0))
    manifest_lines = []
    attribution_rows = []
    qa_cells = []

    for idx, (kind, tag, cand_idx, mode, crop_box, params) in enumerate(RECIPES):
        meta_kind = params.get("meta_kind", kind)
        cinfo = meta_all[tag][meta_kind][cand_idx]
        if mode == "vision":
            cut = vision_cutout_load(params["vision_path"], keep_k=params.get("keep_k", 0))
            if crop_box:
                cut = crop_norm(cut, crop_box)
        elif mode == "alpha":
            raw_path = find_raw_file(kind, tag, cand_idx)
            cut = crop_norm(Image.open(raw_path).convert("RGBA"), crop_box)
            keep_k = params.get("keep_k", 0)
            if keep_k > 0:
                arr = np.array(cut)
                fg = keep_largest_components(arr[:, :, 3] > 32, keep_k=keep_k)
                arr[:, :, 3] = np.where(fg, arr[:, :, 3], 0)
                cut = Image.fromarray(arr)
        elif mode == "rowscan":
            raw_path = find_raw_file(kind, tag, cand_idx)
            cut = rowscan_cutout(crop_norm(Image.open(raw_path).convert("RGBA"), crop_box), tol=params.get("tol", 32.0))
        elif mode == "flood":
            raw_path = find_raw_file(kind, tag, cand_idx)
            cut = flood_fill_cutout(crop_norm(Image.open(raw_path).convert("RGBA"), crop_box),
                                    tol=params.get("tol", 40.0), keep_k=params.get("keep_k", 1))
        else:
            raise ValueError(f"Unsupported cutout mode (circles/ellipses banned): {mode}")

        cell = clean_and_fit(cut, trim_pad=params.get("trim_pad", 0))
        r, c = divmod(idx, COLS)
        x, y = c * CELL, r * CELL
        sheet.paste(cell, (x, y))
        manifest_lines.append(f"{kind},{x},{y},{CELL},{CELL}")
        attribution_rows.append({
            "kind": kind,
            "source_url": cinfo.get("page_url") or cinfo.get("url", ""),
            "author": cinfo.get("author", "Wikimedia Commons contributor"),
            "license": cinfo.get("license", ""),
        })
        qa_cells.append((kind, cell))

    OUT_PNG.parent.mkdir(parents=True, exist_ok=True)
    OUT_CSV.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT_PNG, optimize=True)
    OUT_TXT.write_text("\n".join(manifest_lines) + "\n", encoding="utf-8")
    with open(OUT_CSV, "w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=["kind", "source_url", "author", "license"], lineterminator="\n")
        writer.writeheader()
        writer.writerows(attribution_rows)

    build_qa_preview(qa_cells)
    print(f"Wrote {OUT_PNG} ({sheet.size}, {OUT_PNG.stat().st_size} bytes)")
    print(f"Wrote {OUT_TXT} ({len(manifest_lines)} entries)")
    print(f"Wrote {OUT_CSV} ({len(attribution_rows)} rows)")


if __name__ == "__main__":
    main()
