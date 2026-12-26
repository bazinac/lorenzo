#!/usr/bin/env python3
"""Fetch a genuine Wikimedia Commons Czech passport cover photo and build a
clean transparent cutout PNG (~200x280 RGBA) with subtle rounded corners and drop shadow.
"""
import csv
import io
import json
import os
import subprocess
import urllib.parse
import urllib.request

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT_PNG = os.path.join(ROOT, "android", "assets", "data", "passport_icon.png")
OUT_CSV = os.path.join(ROOT, "art_src", "passport_attribution.csv")
VISION_BIN = os.path.join(ROOT, "tools", "assets", "vision_cutout")
CACHE_RAW = os.path.join(ROOT, "art_src", "map_cache", "czech_passport_raw.jpg")
CACHE_CUT = os.path.join(ROOT, "art_src", "map_cache", "czech_passport_cut.png")

UA = "LorenzoGameAssetBuilder/1.0 (https://github.com/bazinac/lorenzo)"

TITLE_CANDIDATES = [
    "File:Czech passport 2007 cover.jpg",
    "File:Czech passport 1993 noMRZ cover.jpg",
    "File:Czech passport cover.jpg",
]


def api_get(params):
    url = "https://commons.wikimedia.org/w/api.php?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read().decode("utf-8"))


def fetch_commons_image():
    for title in TITLE_CANDIDATES:
        data = api_get({
            "action": "query",
            "titles": title,
            "prop": "imageinfo",
            "iiprop": "url|size|mime|extmetadata",
            "iiurlwidth": "800",
            "format": "json",
        })
        pages = data.get("query", {}).get("pages", {})
        for page in pages.values():
            infos = page.get("imageinfo")
            if not infos:
                continue
            info = infos[0]
            img_url = info.get("thumburl") or info.get("url")
            meta = info.get("extmetadata", {})
            lic = (meta.get("LicenseShortName", {}).get("value") or "Wikimedia Commons").strip()
            author = (meta.get("Artist", {}).get("value") or "Unknown").strip()
            page_url = f"https://commons.wikimedia.org/wiki/{urllib.parse.quote(title.replace(' ', '_'))}"
            print(f"selected: {title} ({lic}) -> {img_url}")
            req = urllib.request.Request(img_url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=45) as resp:
                raw = resp.read()
            os.makedirs(os.path.dirname(CACHE_RAW), exist_ok=True)
            with open(CACHE_RAW, "wb") as f:
                f.write(raw)
            return title, page_url, img_url, lic, author, Image.open(io.BytesIO(raw)).convert("RGBA")
    raise RuntimeError("No Czech passport photo found on Wikimedia Commons")


def cutout_passport(img):
    # Trim only true pure-white / flat outer margin rows/cols so the textured
    # burgundy leather cover and gold embossing remain 100% solid and crisp.
    rgba = img.convert("RGBA")
    arr = np.asarray(rgba, dtype=np.int16)
    h, w = arr.shape[:2]
    is_white = (arr[..., 0] > 238) & (arr[..., 1] > 238) & (arr[..., 2] > 238)
    non_white_rows = np.where(~is_white.all(axis=1))[0]
    non_white_cols = np.where(~is_white.all(axis=0))[0]
    if len(non_white_rows) > 0 and len(non_white_cols) > 0:
        r0, r1 = int(non_white_rows[0]), int(non_white_rows[-1]) + 1
        c0, c1 = int(non_white_cols[0]), int(non_white_cols[-1]) + 1
        rgba = rgba.crop((c0, r0, c1, r1))
    # Slight 2px inset trim to clear any scan edge artifact
    rw, rh = rgba.size
    if rw > 20 and rh > 20:
        rgba = rgba.crop((2, 2, rw - 2, rh - 2))
    return rgba


def finalize_icon(cut):
    bbox = cut.getbbox()
    if bbox:
        cut = cut.crop(bbox)

    # Fit inside 172x244 leaving padding for rounded corners & drop shadow
    target_w, target_h = 200, 272
    inner_w, inner_h = 172, 240
    scale = min(inner_w / cut.width, inner_h / cut.height)
    nw = max(1, int(round(cut.width * scale)))
    nh = max(1, int(round(cut.height * scale)))
    resized = cut.resize((nw, nh), Image.Resampling.LANCZOS)

    # Ensure crisp slightly rounded booklet corners
    corner_mask = Image.new("L", (nw, nh), 0)
    cd = ImageDraw.Draw(corner_mask)
    cd.rounded_rectangle((0, 0, nw - 1, nh - 1), radius=10, fill=255)
    orig_alpha = resized.split()[3]
    final_alpha = Image.fromarray(np.minimum(np.asarray(orig_alpha), np.asarray(corner_mask)))
    resized.putalpha(final_alpha)

    canvas = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
    px = (target_w - nw) // 2
    py = (target_h - nh) // 2 - 2

    # Soft drop shadow
    shadow = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
    shadow_alpha = final_alpha.point(lambda a: int(a * 0.55))
    shadow_fill = Image.new("RGBA", (nw, nh), (0, 0, 0, 255))
    shadow_fill.putalpha(shadow_alpha)
    shadow.paste(shadow_fill, (px + 4, py + 7))
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=5))

    canvas = Image.alpha_composite(canvas, shadow)
    canvas.paste(resized, (px, py), resized)
    return canvas


def main():
    title, page_url, img_url, lic, author, img = fetch_commons_image()
    cut = cutout_passport(img)
    icon = finalize_icon(cut)
    os.makedirs(os.path.dirname(OUT_PNG), exist_ok=True)
    icon.save(OUT_PNG, "PNG", optimize=True)
    print(f"saved {OUT_PNG} ({icon.size}, {os.path.getsize(OUT_PNG)} bytes)")

    os.makedirs(os.path.dirname(OUT_CSV), exist_ok=True)
    with open(OUT_CSV, "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["asset", "commons_title", "page_url", "download_url", "license", "author"])
        w.writerow(["android/assets/data/passport_icon.png", title, page_url, img_url, lic, author])
    print(f"wrote {OUT_CSV}")


if __name__ == "__main__":
    main()
