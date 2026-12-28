#!/usr/bin/env python3
"""Makes the lossless WebP pictures in assets from the PNG pictures in originals. Needs ffmpeg.

    compress.py [changed.png ...]

Without names it does all of them, which takes a few minutes.
"""
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from subprocess import run

ROOT = Path(__file__).resolve().parent.parent
LOSSLESS = ["-pix_fmt", "bgra", "-c:v", "libwebp", "-lossless", "1", "-compression_level", "6", "-quality", "100"]


def compress(picture):
    small = (ROOT / "assets" / picture.relative_to(ROOT / "originals")).with_suffix(".webp")
    small.parent.mkdir(parents=True, exist_ok=True)
    run(["ffmpeg", "-v", "error", "-y", "-i", picture, *LOSSLESS, small], check=True)


if __name__ == "__main__":
    pictures = [Path(name).resolve() for name in sys.argv[1:]] or (ROOT / "originals").rglob("*.png")
    with ThreadPoolExecutor(4) as workers:
        list(workers.map(compress, pictures))
