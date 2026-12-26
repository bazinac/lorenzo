#!/usr/bin/env python3
"""Build a genuine Public Domain vintage airline Eurasia atlas (1600x720 PNG).

Sources (Public Domain, Natural Earth):
- 1:50m Grayscale Shaded Relief raster (SR_50M.zip, ~11 MB)
- 1:110m Admin-0 country polygons / coastlines GeoJSON (ne_110m_admin_0_countries.geojson)
"""
import csv
import io
import json
import math
import os
import urllib.request
import zipfile

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT_PNG = os.path.join(ROOT, "android", "assets", "data", "flight_map.png")
OUT_CSV = os.path.join(ROOT, "art_src", "flight_map_attribution.csv")
CACHE_DIR = os.path.join(ROOT, "art_src", "map_cache")

LON_MIN, LON_MAX = 2.0, 154.0
LAT_MIN, LAT_MAX = 2.0, 72.0
OUT_W, OUT_H = 1600, 720

RASTER_URL = "https://naciscdn.org/naturalearth/50m/raster/SR_50M.zip"
RASTER_DESC = "Natural Earth 1:50m Shaded Relief (SR_50M)"
GEOJSON_URL = "https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_110m_admin_0_countries.geojson"


def download(url, dest):
    if os.path.exists(dest) and os.path.getsize(dest) > 10000:
        print(f"cached: {dest}")
        return
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    req = urllib.request.Request(url, headers={"User-Agent": "LorenzoGameAssetBuilder/1.0"})
    print(f"downloading: {url}")
    with urllib.request.urlopen(req, timeout=60) as resp:
        data = resp.read()
    with open(dest, "wb") as f:
        f.write(data)
    print(f"saved: {dest} ({len(data)} bytes)")


def fetch_raster():
    zip_path = os.path.join(CACHE_DIR, "SR_50M.zip")
    download(RASTER_URL, zip_path)
    with zipfile.ZipFile(zip_path, "r") as zf:
        tif_names = [n for n in zf.namelist() if n.lower().endswith((".tif", ".tiff", ".jpg", ".png"))]
        tif_names.sort(key=lambda n: zf.getinfo(n).file_size, reverse=True)
        raw = zf.read(tif_names[0])
        img = Image.open(io.BytesIO(raw)).convert("L")
        print(f"opened raster {tif_names[0]} size={img.size}")
        return img


def fetch_geojson():
    gj_path = os.path.join(CACHE_DIR, "ne_110m_admin_0_countries.geojson")
    download(GEOJSON_URL, gj_path)
    with open(gj_path, "r", encoding="utf-8") as f:
        return json.load(f)


def ll_to_xy(lon, lat):
    x = (lon - LON_MIN) / (LON_MAX - LON_MIN) * OUT_W
    y = (LAT_MAX - lat) / (LAT_MAX - LAT_MIN) * OUT_H
    return (x, y)


def iter_rings(geojson):
    for feat in geojson.get("features", []):
        geom = feat.get("geometry") or {}
        gtype = geom.get("type")
        coords = geom.get("coordinates", [])
        polys = coords if gtype == "MultiPolygon" else ([coords] if gtype == "Polygon" else [])
        for poly in polys:
            if not poly:
                continue
            outer = poly[0]
            holes = poly[1:]
            yield outer, holes


def build_land_mask(geojson):
    mask = Image.new("L", (OUT_W, OUT_H), 0)
    draw = ImageDraw.Draw(mask)
    for outer, holes in iter_rings(geojson):
        if len(outer) < 3:
            continue
        pts = [ll_to_xy(lon, lat) for lon, lat in outer]
        # Skip polygons that jump across antimeridian or are completely outside viewport
        if max(abs(pts[i][0] - pts[i - 1][0]) for i in range(1, len(pts))) > OUT_W * 0.5:
            continue
        xs = [p[0] for p in pts]
        ys = [p[1] for p in pts]
        if max(xs) < -20 or min(xs) > OUT_W + 20 or max(ys) < -20 or min(ys) > OUT_H + 20:
            continue
        draw.polygon(pts, fill=255)
        for hole in holes:
            if len(hole) >= 3:
                hpts = [ll_to_xy(lon, lat) for lon, lat in hole]
                draw.polygon(hpts, fill=0)
    return np.asarray(mask, dtype=np.float32) / 255.0


def compose_vintage_atlas(relief_gray, land_mask):
    """Warm parchment/sage Natural Earth shaded relief + slate-blue vintage ocean."""
    rel = np.asarray(relief_gray, dtype=np.float32) / 255.0
    # Boost gentle hillshade contrast around mid-gray (~0.80 in SR_50M)
    shade = np.clip((rel - 0.55) / 0.45, 0.0, 1.35)
    shade = np.clip(0.58 + 0.42 * shade, 0.42, 1.12)

    # Land: warm vintage parchment-sage with crisp hillshade
    land_r = np.clip(0.84 * shade, 0.0, 1.0)
    land_g = np.clip(0.79 * shade, 0.0, 1.0)
    land_b = np.clip(0.64 * shade, 0.0, 1.0)

    # Ocean: calm slate-blue gradient (slightly richer in deep sea)
    yy, xx = np.mgrid[0:OUT_H, 0:OUT_W].astype(np.float32)
    sea_grad = 1.0 - 0.14 * (yy / OUT_H)
    sea_r = 0.24 * sea_grad + 0.04 * (shade - 0.7)
    sea_g = 0.37 * sea_grad + 0.04 * (shade - 0.7)
    sea_b = 0.48 * sea_grad + 0.04 * (shade - 0.7)

    m = land_mask
    out_r = sea_r * (1.0 - m) + land_r * m
    out_g = sea_g * (1.0 - m) + land_g * m
    out_b = sea_b * (1.0 - m) + land_b * m

    # Subtle edge vignette
    nx = (xx / OUT_W - 0.5) * 2.0
    ny = (yy / OUT_H - 0.5) * 2.0
    vig = 1.0 - 0.16 * np.clip(nx * nx * 0.65 + ny * ny * 0.85, 0.0, 1.2)
    out = np.stack([out_r * vig, out_g * vig, out_b * vig], axis=-1)
    return np.clip(out * 255.0, 0, 255).astype(np.uint8)


def draw_borders(draw, geojson):
    for feat in geojson.get("features", []):
        geom = feat.get("geometry") or {}
        gtype = geom.get("type")
        coords = geom.get("coordinates", [])
        polys = coords if gtype == "MultiPolygon" else ([coords] if gtype == "Polygon" else [])
        for poly in polys:
            for ring in poly:
                if len(ring) < 2:
                    continue
                pts = [ll_to_xy(lon, lat) for lon, lat in ring]
                seg = [pts[0]]
                for p in pts[1:]:
                    if abs(p[0] - seg[-1][0]) > OUT_W * 0.5:
                        if len(seg) >= 2:
                            draw.line(seg, fill=(84, 66, 46, 155), width=1)
                        seg = [p]
                    else:
                        seg.append(p)
                if len(seg) >= 2:
                    draw.line(seg, fill=(84, 66, 46, 155), width=1)


def draw_compass_rose(draw, cx, cy, radius):
    draw.ellipse((cx - radius, cy - radius, cx + radius, cy + radius), outline=(238, 224, 185, 135), width=2)
    draw.ellipse((cx - radius * 0.82, cy - radius * 0.82, cx + radius * 0.82, cy + radius * 0.82),
                 outline=(238, 224, 185, 85), width=1)
    for i in range(4):
        ang = i * math.pi * 0.5 - math.pi * 0.5
        tip = (cx + math.cos(ang) * radius * 0.96, cy + math.sin(ang) * radius * 0.96)
        left = (cx + math.cos(ang - 0.24) * radius * 0.24, cy + math.sin(ang - 0.24) * radius * 0.24)
        right = (cx + math.cos(ang + 0.24) * radius * 0.24, cy + math.sin(ang + 0.24) * radius * 0.24)
        draw.polygon([tip, left, (cx, cy)], fill=(242, 212, 132, 210))
        draw.polygon([tip, (cx, cy), right], fill=(120, 96, 62, 200))
    for i in range(4):
        ang = i * math.pi * 0.5 - math.pi * 0.25
        tip = (cx + math.cos(ang) * radius * 0.62, cy + math.sin(ang) * radius * 0.62)
        left = (cx + math.cos(ang - 0.22) * radius * 0.18, cy + math.sin(ang - 0.22) * radius * 0.18)
        right = (cx + math.cos(ang + 0.22) * radius * 0.18, cy + math.sin(ang + 0.22) * radius * 0.18)
        draw.polygon([tip, left, (cx, cy)], fill=(238, 224, 185, 160))
        draw.polygon([tip, (cx, cy), right], fill=(95, 78, 56, 160))
    draw.ellipse((cx - 4, cy - 4, cx + 4, cy + 4), fill=(250, 232, 175, 225))


def main():
    world_img = fetch_raster()
    geojson = fetch_geojson()

    w, h = world_img.size
    x0 = int(round((LON_MIN + 180.0) / 360.0 * w))
    x1 = int(round((LON_MAX + 180.0) / 360.0 * w))
    y0 = int(round((90.0 - LAT_MAX) / 180.0 * h))
    y1 = int(round((90.0 - LAT_MIN) / 180.0 * h))

    cropped = world_img.crop((x0, y0, x1, y1)).resize((OUT_W, OUT_H), Image.Resampling.LANCZOS)
    land_mask = build_land_mask(geojson)
    graded = Image.fromarray(compose_vintage_atlas(cropped, land_mask), mode="RGB").convert("RGBA")

    overlay = Image.new("RGBA", (OUT_W, OUT_H), (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay, "RGBA")

    # Delicate 15-degree lat/lon graticule
    for lon in range(15, 155, 15):
        draw.line([ll_to_xy(lon, LAT_MAX), ll_to_xy(lon, LAT_MIN)], fill=(242, 234, 210, 42), width=1)
    for lat in range(15, 72, 15):
        draw.line([ll_to_xy(LON_MIN, lat), ll_to_xy(LON_MAX, lat)], fill=(242, 234, 210, 42), width=1)

    draw_borders(draw, geojson)
    # Compass rose in the quiet open Arabian Sea (below Persia/Pakistan, west of India)
    draw_compass_rose(draw, cx=642, cy=488, radius=38)

    final_img = Image.alpha_composite(graded, overlay).convert("RGB")
    os.makedirs(os.path.dirname(OUT_PNG), exist_ok=True)
    final_img.save(OUT_PNG, "PNG", optimize=True)
    print(f"saved {OUT_PNG} ({final_img.size}, {os.path.getsize(OUT_PNG)} bytes)")

    os.makedirs(os.path.dirname(OUT_CSV), exist_ok=True)
    with open(OUT_CSV, "w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["asset", "source", "url", "license", "bounds", "notes"])
        writer.writerow([
            "android/assets/data/flight_map.png",
            RASTER_DESC,
            RASTER_URL,
            "Public Domain (Natural Earth)",
            f"lon {LON_MIN}..{LON_MAX}E, lat {LAT_MIN}..{LAT_MAX}N",
            "Cropped 1600x720 equirectangular Eurasia vintage airline atlas with shaded relief",
        ])
        writer.writerow([
            "android/assets/data/flight_map.png (borders & land mask)",
            "Natural Earth 1:110m Admin 0 Countries GeoJSON",
            GEOJSON_URL,
            "Public Domain (Natural Earth)",
            f"lon {LON_MIN}..{LON_MAX}E, lat {LAT_MIN}..{LAT_MAX}N",
            "Country borders and coastline polygon mask",
        ])
    print(f"wrote {OUT_CSV}")


if __name__ == "__main__":
    main()
