#!/usr/bin/env python3
"""
Deterministic builder for Lorenzo's 9 real-photo country horizon strips (Milestone 5.3A).

Sources 100% real CC0 / Public Domain / CC-BY landscape photography from Wikimedia Commons,
caches intermediate raw downloads in /tmp/lorenzo_horizons/raw/ (outside the git repo),
builds 960x240 horizontally seamless RGBA PNG strips with sky removal & soft atmospheric
feathering into android/assets/data/horizon_<country>.png, and writes full provenance to
art_src/horizons_attribution.csv.

Usage:
    python3 tools/assets/build_horizons.py                  # download missing + process all
    python3 tools/assets/build_horizons.py --download-only  # fetch raw photos to /tmp only
    python3 tools/assets/build_horizons.py --process-only   # process cached raw photos only
"""

import argparse
import collections
import csv
import json
import math
import os
import subprocess
import urllib.parse

import numpy as np
from PIL import Image, ImageEnhance, ImageFilter

REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT_DATA_DIR = os.path.join(REPO_ROOT, "android", "assets", "data")
ATTRIBUTION_CSV = os.path.join(REPO_ROOT, "art_src", "horizons_attribution.csv")
CACHE_DIR = "/tmp/lorenzo_horizons/raw"

TARGET_W = 960
TARGET_H = 240
USER_AGENT = "LorenzoHorizonCurator/1.0 (https://github.com/bazinac/lorenzo; open-source game asset build)"

# Curated Wikimedia Commons real photographs (verified CC0 / Public Domain / CC-BY only).
# Crop coordinates are normalized (x0, y0, x1, y1) in [0, 1].
# seam_mode: "wrap" (cosine cross-dissolve wrap) or "mirror" (480px horizontal mirror).
COUNTRIES = [
    {
        "key": "greece",
        "country": "Greece",
        "filename": "horizon_greece.png",
        "commons_title": "File:SantoriniPartialPano.jpg",
        "source_url": "https://commons.wikimedia.org/wiki/File:SantoriniPartialPano.jpg",
        "author": "Leonard G.",
        "license": "Public domain",
        "crop": (0.04, 0.00, 0.96, 0.96),
        "seam_mode": "mirror",
        "sky_mode": "blue_sky",
        "sky_tol": 86.0,
        "min_luma": 92.0,
        "min_blue_diff": 14.0,
        "max_sky_frac": 0.42,
        "cloud_max_frac": 0.28,
        "feather_radius": 2.0,
        "sat_boost": 1.08,
        "contrast_boost": 1.05,
        "rgb_quant_step": 6,
    },
    {
        "key": "turkey",
        "country": "Turkey",
        "filename": "horizon_turkey.png",
        "commons_title": "File:Goreme (8273665335).jpg",
        "source_url": "https://commons.wikimedia.org/wiki/File:Goreme_(8273665335).jpg",
        "author": "Moyan Brenn",
        "license": "CC BY 2.0",
        "crop": (0.00, 0.02, 1.00, 0.86),
        "seam_mode": "mirror",
        "sky_mode": "bright_or_blue",
        "sky_tol": 56.0,
        "min_luma": 165.0,
        "min_blue_diff": -5.0,
        "max_sky_frac": 0.52,
        "cloud_max_frac": 0.40,
        "feather_radius": 2.0,
        "sat_boost": 1.08,
        "contrast_boost": 1.05,
        "rgb_quant_step": 7,
    },
    {
        "key": "georgia",
        "country": "Georgia",
        "filename": "horizon_georgia.png",
        "commons_title": "File:Svaneti, Georgia. 2018 105.jpg",
        "source_url": "https://commons.wikimedia.org/wiki/File:Svaneti,_Georgia._2018_105.jpg",
        "author": "hr.icio",
        "license": "CC BY 2.0",
        "crop": (0.14, 0.04, 0.62, 0.95),
        "seam_mode": "mirror",
        "sky_mode": "blue_sky",
        "sky_tol": 72.0,
        "min_luma": 135.0,
        "min_blue_diff": 26.0,
        "max_sky_frac": 0.60,
        "cloud_max_frac": 0.44,
        "cloud_min_nb_luma": 205.0,
        "feather_radius": 2.4,
        "sat_boost": 1.10,
        "contrast_boost": 1.06,
        "rgb_quant_step": 6,
    },
    {
        "key": "russia",
        "country": "Russia",
        "filename": "horizon_russia.png",
        "commons_title": "File:Lake Baikal (3635270533).jpg",
        "source_url": "https://commons.wikimedia.org/wiki/File:Lake_Baikal_(3635270533).jpg",
        "author": "Sergey Gabdurakhmanov",
        "license": "CC BY 2.0",
        "crop": (0.04, 0.24, 0.96, 0.94),
        "seam_mode": "mirror",
        "sky_mode": "blue_sky",
        "sky_tol": 88.0,
        "min_luma": 122.0,
        "min_blue_diff": 38.0,
        "max_sky_frac": 0.44,
        "cloud_max_frac": 0.30,
        "feather_radius": 2.0,
        "sat_boost": 1.10,
        "contrast_boost": 1.06,
        "rgb_quant_step": 6,
    },
    {
        "key": "india",
        "country": "India",
        "filename": "horizon_india.png",
        "commons_title": "File:Amber Fort in Jaipur 2.jpg",
        "source_url": "https://commons.wikimedia.org/wiki/File:Amber_Fort_in_Jaipur_2.jpg",
        "author": "Dudva",
        "license": "CC0",
        "crop": (0.00, 0.08, 1.00, 0.80),
        "seam_mode": "mirror",
        "sky_mode": "blue_sky",
        "sky_tol": 56.0,
        "min_luma": 145.0,
        "min_blue_diff": 10.0,
        "max_sky_frac": 0.45,
        "cloud_max_frac": 0.35,
        "feather_radius": 1.8,
        "sat_boost": 1.10,
        "contrast_boost": 1.06,
        "rgb_quant_step": 7,
    },
    {
        "key": "nepal",
        "country": "Nepal",
        "filename": "horizon_nepal.png",
        "commons_title": "File:Snowy Annapurna Range - panorama.jpg",
        "source_url": "https://commons.wikimedia.org/wiki/File:Snowy_Annapurna_Range_-_panorama.jpg",
        "author": "Ali Sabbagh",
        "license": "CC0",
        "crop": (0.02, 0.16, 0.98, 0.94),
        "seam_mode": "wrap",
        "wrap_px": 144,
        "sky_mode": "bright_or_blue",
        "sky_tol": 66.0,
        "min_luma": 152.0,
        "min_blue_diff": 10.0,
        "max_sky_frac": 0.56,
        "cloud_max_frac": 0.50,
        "cloud_min_nb_luma": 156.0,
        "feather_radius": 2.2,
        "sat_boost": 1.08,
        "contrast_boost": 1.08,
        "rgb_quant_step": 6,
    },
    {
        "key": "china",
        "country": "China",
        "filename": "horizon_china.png",
        "commons_title": "File:Li River, Yongshuo, Guilin, China (18751558398).jpg",
        "source_url": "https://commons.wikimedia.org/wiki/File:Li_River,_Yongshuo,_Guilin,_China_(18751558398).jpg",
        "author": "shutterstuman",
        "license": "CC BY 2.0",
        "crop": (0.00, 0.14, 1.00, 0.84),
        "seam_mode": "wrap",
        "wrap_px": 144,
        "sky_mode": "overcast_bright",
        "sky_tol": 68.0,
        "min_luma": 168.0,
        "min_blue_diff": -15.0,
        "max_sky_frac": 0.62,
        "cloud_max_frac": 0.55,
        "feather_radius": 2.2,
        "sat_boost": 1.12,
        "contrast_boost": 1.06,
        "rgb_quant_step": 4,
    },
    {
        "key": "korea",
        "country": "Korea",
        "filename": "horizon_korea.png",
        "commons_title": "File:Bukhansan Spring in Korea.jpg",
        "source_url": "https://commons.wikimedia.org/wiki/File:Bukhansan_Spring_in_Korea.jpg",
        "author": "Jo Hanshin",
        "license": "CC0",
        "crop": (0.00, 0.15, 1.00, 0.72),
        "seam_mode": "wrap",
        "wrap_px": 120,
        "sky_mode": "overcast_bright",
        "sky_tol": 50.0,
        "min_luma": 205.0,
        "min_blue_diff": -15.0,
        "max_sky_frac": 0.55,
        "cloud_max_frac": 0.50,
        "feather_radius": 1.8,
        "sat_boost": 1.12,
        "contrast_boost": 1.08,
        "rgb_quant_step": 6,
    },
    {
        "key": "japan",
        "country": "Japan",
        "filename": "horizon_japan.png",
        "commons_title": "File:Lake Kawaguchiko Sakura Mount Fuji 4.JPG",
        "source_url": "https://commons.wikimedia.org/wiki/File:Lake_Kawaguchiko_Sakura_Mount_Fuji_4.JPG",
        "author": "Midori",
        "license": "CC BY 3.0",
        "crop": (0.00, 0.20, 0.515, 0.85),
        "seam_mode": "mirror",
        "sky_mode": "blue_sky",
        "sky_tol": 44.0,
        "min_luma": 176.0,
        "min_blue_diff": 16.0,
        "max_sky_frac": 0.56,
        "cloud_max_frac": 0.25,
        "feather_radius": 2.0,
        "sat_boost": 1.12,
        "contrast_boost": 1.08,
        "rgb_quant_step": 4,
    },
]


def curl_fetch(url, dest=None):
    cmd = ["curl", "-fsSL", "--max-time", "30", "-A", USER_AGENT, url]
    if dest:
        cmd.extend(["-o", dest])
        r = subprocess.run(cmd, capture_output=True, text=True)
        if r.returncode != 0 or not os.path.exists(dest) or os.path.getsize(dest) < 10000:
            raise RuntimeError(f"Failed downloading {url}: {r.stderr.strip()}")
        return dest
    r = subprocess.run(cmd, capture_output=True, text=True)
    if r.returncode != 0:
        raise RuntimeError(f"Failed fetching {url}: {r.stderr.strip()}")
    return r.stdout


def resolve_download_url(commons_title, target_width=1600):
    params = {
        "action": "query",
        "titles": commons_title,
        "prop": "imageinfo",
        "iiprop": "url|size",
        "iiurlwidth": str(target_width),
        "format": "json",
    }
    api_url = "https://commons.wikimedia.org/w/api.php?" + urllib.parse.urlencode(params)
    data = json.loads(curl_fetch(api_url))
    pages = data.get("query", {}).get("pages", {})
    for p in pages.values():
        iis = p.get("imageinfo", [])
        if iis:
            ii = iis[0]
            if ii.get("width", 0) > target_width and ii.get("thumburl"):
                return ii["thumburl"]
            return ii["url"]
    raise RuntimeError(f"Could not resolve imageinfo for {commons_title}")


def download_all(force=False):
    os.makedirs(CACHE_DIR, exist_ok=True)
    for cfg in COUNTRIES:
        raw_path = os.path.join(CACHE_DIR, f"{cfg['key']}.jpg")
        if os.path.exists(raw_path) and os.path.getsize(raw_path) > 10000 and not force:
            print(f"[cache] {cfg['key']}: {raw_path} ({os.path.getsize(raw_path)//1024} KB)")
            continue
        url = resolve_download_url(cfg["commons_title"], target_width=1600)
        print(f"[download] {cfg['key']} <- {cfg['commons_title']}")
        curl_fetch(url, dest=raw_path)
        im = Image.open(raw_path)
        print(f"           saved {raw_path} ({im.size[0]}x{im.size[1]}, {os.path.getsize(raw_path)//1024} KB)")


def box_smooth_1d(arr, radius):
    k = 2 * radius + 1
    pad = np.pad(arr, ((radius, radius), (0, 0)), mode="edge")
    cs = np.cumsum(np.vstack([np.zeros((1, arr.shape[1])), pad]), axis=0)
    return (cs[k:] - cs[:-k]) / float(k)


def detect_sky_mask(rgb_f, cfg):
    """
    Detect connected sky (and upper-sky clouds) starting from the top edge (y=0) using
    local sky color modeling + luminance/chroma constraints so snow peaks and white
    buildings below the skyline are preserved intact.
    Returns float32 mask in [0, 1] where 1.0 = sky (transparent), 0.0 = terrain (opaque).
    """
    h, w, _ = rgb_f.shape
    r, g, b = rgb_f[:, :, 0], rgb_f[:, :, 1], rgb_f[:, :, 2]
    luma = 0.299 * r + 0.587 * g + 0.114 * b
    cmax = np.maximum(np.maximum(r, g), b)
    cmin = np.minimum(np.minimum(r, g), b)
    sat = np.zeros_like(cmax)
    np.divide(cmax - cmin, cmax, out=sat, where=cmax > 1.0)

    # Estimate per-column top sky color from the top 6 rows (smoothed horizontally)
    top_rgb = np.median(rgb_f[:6, :, :], axis=0)  # (w, 3)
    col_sky = box_smooth_1d(top_rgb, radius=24)  # (w, 3)
    global_sky = np.median(top_rgb, axis=0)

    diff_col = rgb_f - col_sky[None, :, :]
    dist_col = np.sqrt(np.sum(diff_col * diff_col, axis=2))
    diff_glob = rgb_f - global_sky[None, None, :]
    dist_glob = np.sqrt(np.sum(diff_glob * diff_glob, axis=2))
    dist = np.minimum(dist_col, dist_glob * 1.15)

    sky_mode = cfg["sky_mode"]
    sky_tol = cfg["sky_tol"]
    min_luma = cfg["min_luma"]
    min_blue_diff = cfg["min_blue_diff"]
    max_y = int(h * cfg["max_sky_frac"])
    cloud_max_y = int(h * cfg.get("cloud_max_frac", 0.38))
    blue_diff = b - r

    # Minimum luminance in a 9x9 neighborhood: sky/clouds stay uniformly bright (no nearby dark rock),
    # whereas rocky snow peaks sit right next to dark rock shadows.
    luma_img = Image.fromarray(np.clip(luma, 0, 255).astype(np.uint8))
    nb_min_luma = np.asarray(luma_img.filter(ImageFilter.MinFilter(9)), dtype=np.float32)
    cloud_min_nb = cfg.get("cloud_min_nb_luma", 0.0)

    if sky_mode == "blue_sky":
        is_sky_color = (
            ((dist < sky_tol) & (luma >= min_luma) & (blue_diff >= min_blue_diff))
            | ((blue_diff >= max(20.0, min_blue_diff + 8.0)) & (luma >= min_luma) & (dist < sky_tol * 1.45))
        )
        # Allow bright clouds above cloud_max_y where no dark terrain rock is within 4px
        top_clouds = (luma >= 182.0) & (sat < 0.28) & (nb_min_luma >= cloud_min_nb)
        is_sky_color[:cloud_max_y, :] |= top_clouds[:cloud_max_y, :]
    elif sky_mode == "overcast_bright":
        is_sky_color = (
            (luma >= min_luma)
            & (sat < 0.24)
            & (dist < sky_tol * 1.35)
        )
    else:  # bright_or_blue (handles both blue sky and bright upper-sky clouds)
        is_sky_color = (
            ((dist < sky_tol) & (luma >= min_luma) & ((blue_diff >= min_blue_diff) | (nb_min_luma >= cloud_min_nb)))
            | ((blue_diff >= max(14.0, min_blue_diff + 6.0)) & (luma >= min_luma) & (dist < sky_tol * 1.4))
        )
        clouds = (luma >= 180.0) & (sat < 0.28) & (nb_min_luma >= cloud_min_nb)
        is_sky_color[:cloud_max_y, :] |= clouds[:cloud_max_y, :]

    is_sky_color[max_y:, :] = False
    is_sky_color[:2, :] = True

    # Connected 4-neighbor BFS from top row y=0
    visited = np.zeros((h, w), dtype=np.bool_)
    q = collections.deque()
    for x in range(w):
        if is_sky_color[0, x]:
            visited[0, x] = True
            q.append((0, x))

    while q:
        y, x = q.popleft()
        if y + 1 < max_y and not visited[y + 1, x] and is_sky_color[y + 1, x]:
            visited[y + 1, x] = True
            q.append((y + 1, x))
        if y - 1 >= 0 and not visited[y - 1, x] and is_sky_color[y - 1, x]:
            visited[y - 1, x] = True
            q.append((y - 1, x))
        if x + 1 < w and not visited[y, x + 1] and is_sky_color[y, x + 1]:
            visited[y, x + 1] = True
            q.append((y, x + 1))
        if x - 1 >= 0 and not visited[y, x - 1] and is_sky_color[y, x - 1]:
            visited[y, x - 1] = True
            q.append((y, x - 1))

    # Remove any completely isolated floating cloud islands suspended inside the upper sky
    # (connected components of non-sky pixels that never touch the bottom half of the image)
    terrain = ~visited
    grounded = np.zeros((h, w), dtype=np.bool_)
    gq = collections.deque()
    for x in range(w):
        if terrain[h - 1, x]:
            grounded[h - 1, x] = True
            gq.append((h - 1, x))
    while gq:
        y, x = gq.popleft()
        if y - 1 >= 0 and not grounded[y - 1, x] and terrain[y - 1, x]:
            grounded[y - 1, x] = True
            gq.append((y - 1, x))
        if y + 1 < h and not grounded[y + 1, x] and terrain[y + 1, x]:
            grounded[y + 1, x] = True
            gq.append((y + 1, x))
        if x + 1 < w and not grounded[y, x + 1] and terrain[y, x + 1]:
            grounded[y, x + 1] = True
            gq.append((y, x + 1))
        if x - 1 >= 0 and not grounded[y, x - 1] and terrain[y, x - 1]:
            grounded[y, x - 1] = True
            gq.append((y, x - 1))
    # Any pixel not grounded to the terrain base is floating sky/cloud/speckle -> mark as sky
    visited = ~grounded

    sky_img = Image.fromarray((visited.astype(np.uint8) * 255))
    sky_img = sky_img.filter(ImageFilter.MaxFilter(3))
    sky_img = sky_img.filter(ImageFilter.MinFilter(3))
    sky_dilated = sky_img.filter(ImageFilter.MaxFilter(3))
    sky_soft = Image.blend(sky_img, sky_dilated, 0.35)

    feather = cfg.get("feather_radius", 2.0)
    sky_soft = sky_soft.filter(ImageFilter.GaussianBlur(radius=feather))
    sky_mask = np.asarray(sky_soft, dtype=np.float32) / 255.0

    # Guarantee clean atmospheric top-edge fade (top 14px smoothly fades to 100% transparent)
    top_fade_rows = 14
    fade = np.linspace(1.0, 0.0, top_fade_rows, dtype=np.float32)[:, None]
    fade = 0.5 * (1.0 - np.cos(math.pi * fade))
    sky_mask[:top_fade_rows, :] = np.maximum(sky_mask[:top_fade_rows, :], fade)

    return np.clip(sky_mask, 0.0, 1.0)


def decontaminate_edge_rgb(rgb_f, alpha_f):
    """
    Push semi-transparent boundary pixels' RGB away from sky contamination by blending
    edge RGB toward an interior-weighted blurred terrain color.
    """
    opaque_w = np.clip((alpha_f - 0.65) / 0.35, 0.0, 1.0)
    weighted = rgb_f * opaque_w[:, :, None]
    w_img = Image.fromarray((opaque_w * 255.0).astype(np.uint8)).filter(
        ImageFilter.GaussianBlur(radius=4.0)
    )
    w_blur = np.asarray(w_img, dtype=np.float32) / 255.0

    out = rgb_f.copy()
    edge_blend = np.clip((0.92 - alpha_f) / 0.92, 0.0, 1.0) * (alpha_f > 0.004)
    for c in range(3):
        ch_img = Image.fromarray(np.clip(weighted[:, :, c], 0, 255).astype(np.uint8)).filter(
            ImageFilter.GaussianBlur(radius=4.0)
        )
        ch_blur = np.asarray(ch_img, dtype=np.float32)
        infill = np.where(w_blur > 0.02, ch_blur / np.maximum(w_blur, 0.02), rgb_f[:, :, c])
        out[:, :, c] = rgb_f[:, :, c] * (1.0 - edge_blend * 0.78) + infill * (edge_blend * 0.78)
    return np.clip(out, 0.0, 255.0)


def make_seamless_rgba(rgba_arr, seam_mode, wrap_px=96):
    """
    Convert an RGBA numpy array (H x W x 4, float32 in 0..255) into a 960x240 horizontally
    seamless RGBA uint8 array using either:
      - 'mirror': 480x240 concatenated with its horizontal flip (exact 0.00 seam diff)
      - 'wrap':   (960+wrap_px)x240 wrapped to 960x240 with a raised-cosine cross-dissolve
    """
    if seam_mode == "mirror":
        flipped = rgba_arr[:, ::-1, :]
        out = np.concatenate([rgba_arr, flipped], axis=1)
        return np.clip(np.round(out), 0, 255).astype(np.uint8)

    h, w, _ = rgba_arr.shape
    assert w == TARGET_W + wrap_px and h == TARGET_H
    a = rgba_arr[:, :, 3:4] / 255.0
    pm = np.concatenate([rgba_arr[:, :, :3] * a, rgba_arr[:, :, 3:4]], axis=2)

    body = pm[:, :TARGET_W, :].copy()
    tail = pm[:, TARGET_W:, :]

    t = np.linspace(0.0, 1.0, wrap_px, dtype=np.float32)[None, :, None]
    weight = 0.5 * (1.0 - np.cos(math.pi * t))
    body[:, :wrap_px, :] = tail * (1.0 - weight) + body[:, :wrap_px, :] * weight

    out_a = np.clip(body[:, :, 3:4], 0.0, 255.0)
    a_norm = out_a / 255.0
    out_rgb = np.where(a_norm > 1e-4, body[:, :, :3] / np.maximum(a_norm, 1e-4), 0.0)
    out = np.concatenate([out_rgb, out_a], axis=2)
    return np.clip(np.round(out), 0, 255).astype(np.uint8)


def process_country(cfg):
    raw_path = os.path.join(CACHE_DIR, f"{cfg['key']}.jpg")
    if not os.path.exists(raw_path):
        raise FileNotFoundError(f"Missing cached raw photo: {raw_path} (run without --process-only first)")

    im = Image.open(raw_path).convert("RGB")
    iw, ih = im.size
    x0, y0, x1, y1 = cfg["crop"]
    box = (int(iw * x0), int(ih * y0), int(iw * x1), int(ih * y1))
    im = im.crop(box)

    if cfg.get("sat_boost", 1.0) != 1.0:
        im = ImageEnhance.Color(im).enhance(cfg["sat_boost"])
    if cfg.get("contrast_boost", 1.0) != 1.0:
        im = ImageEnhance.Contrast(im).enhance(cfg["contrast_boost"])

    seam_mode = cfg["seam_mode"]
    wrap_px = cfg.get("wrap_px", 96)
    work_w = (TARGET_W // 2) if seam_mode == "mirror" else (TARGET_W + wrap_px)
    work_h = TARGET_H
    im = im.resize((work_w, work_h), Image.Resampling.LANCZOS)

    rgb_f = np.asarray(im, dtype=np.float32)
    sky_mask = detect_sky_mask(rgb_f, cfg)
    alpha_f = 1.0 - sky_mask

    rgb_clean = decontaminate_edge_rgb(rgb_f, alpha_f)
    rgba_f = np.concatenate([rgb_clean, (alpha_f * 255.0)[:, :, None]], axis=2)
    final_rgba = make_seamless_rgba(rgba_f, seam_mode, wrap_px=wrap_px)

    # Gentle imperceptible RGB step quantization (keeps full 8-bit smooth alpha!) to hit 150-350 KB PNG target
    q = cfg.get("rgb_quant_step", 6)
    if q > 1:
        rgb_q = np.clip(np.round(final_rgba[:, :, :3].astype(np.float32) / q) * q, 0, 255).astype(np.uint8)
        final_rgba[:, :, :3] = rgb_q

    # Zero RGB on fully transparent pixels for crisp PNG compression
    zero_mask = final_rgba[:, :, 3] == 0
    final_rgba[zero_mask, :3] = 0

    os.makedirs(OUT_DATA_DIR, exist_ok=True)
    out_path = os.path.join(OUT_DATA_DIR, cfg["filename"])
    out_img = Image.fromarray(final_rgba)
    out_img.save(out_path, format="PNG", optimize=True, compress_level=9)

    size_kb = os.path.getsize(out_path) / 1024.0
    seam_diff = float(np.abs(final_rgba[:, 0, :].astype(np.int32) - final_rgba[:, -1, :].astype(np.int32)).mean())
    top_alpha = float(final_rgba[:4, :, 3].mean())
    bot_alpha = float(final_rgba[-8:, :, 3].mean())
    sky_pct = float((final_rgba[:, :, 3] < 20).mean() * 100.0)
    print(
        f"[built] {cfg['filename']:22s} | {out_img.size[0]}x{out_img.size[1]} RGBA | "
        f"{size_kb:6.1f} KB | sky={sky_pct:4.1f}% | topA={top_alpha:4.1f} botA={bot_alpha:5.1f} | "
        f"seamDiff={seam_diff:4.2f} ({seam_mode})"
    )
    return out_path


def write_attribution_csv():
    os.makedirs(os.path.dirname(ATTRIBUTION_CSV), exist_ok=True)
    with open(ATTRIBUTION_CSV, "w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["filename", "country", "source_url", "author", "license"])
        for cfg in COUNTRIES:
            writer.writerow([
                cfg["filename"],
                cfg["country"],
                cfg["source_url"],
                cfg["author"],
                cfg["license"],
            ])
    print(f"[csv] wrote {ATTRIBUTION_CSV} ({len(COUNTRIES)} entries)")


def main():
    parser = argparse.ArgumentParser(description="Build Lorenzo 960x240 country horizon strips.")
    parser.add_argument("--download-only", action="store_true", help="Only download raw photos into /tmp cache.")
    parser.add_argument("--process-only", action="store_true", help="Only process cached photos into PNGs + CSV.")
    parser.add_argument("--force-download", action="store_true", help="Re-download raw photos even if cached.")
    args = parser.parse_args()

    if not args.process_only:
        download_all(force=args.force_download)
    if not args.download_only:
        for cfg in COUNTRIES:
            process_country(cfg)
        write_attribution_csv()


if __name__ == "__main__":
    main()
