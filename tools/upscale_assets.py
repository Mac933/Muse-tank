#!/usr/bin/env python3
"""Upscale the original low-resolution sprite sheets for modern phone screens.

Tiles in the original game are ~20 px. We upscale sheets by an integer factor
(so sprite-sheet splitting by ratio keeps working) with Lanczos resampling
plus a light sharpen/contrast pass. Sheets that would exceed the maximum
texture size of typical phones are left alone.
"""
import os
import sys

from PIL import Image, ImageEnhance, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets", "texture")
MAX_DIMENSION = 4096


def scale_for(width, height):
    for factor in (4, 3, 2):
        if width * factor <= MAX_DIMENSION and height * factor <= MAX_DIMENSION:
            return factor
    return 1


def main():
    changed = 0
    for dirpath, _dirnames, filenames in os.walk(ROOT):
        for name in sorted(filenames):
            if not name.lower().endswith((".png", ".jpg", ".jpeg")):
                continue
            path = os.path.join(dirpath, name)
            with Image.open(path) as image:
                factor = scale_for(image.width, image.height)
                if factor == 1:
                    continue
                is_jpeg = name.lower().endswith((".jpg", ".jpeg"))
                image = image.convert("RGB" if is_jpeg else "RGBA")
                image = image.resize(
                    (image.width * factor, image.height * factor), Image.LANCZOS
                )
                image = image.filter(ImageFilter.UnsharpMask(radius=2, percent=85, threshold=2))
                image = ImageEnhance.Color(image).enhance(1.12)
                image = ImageEnhance.Contrast(image).enhance(1.06)
                if is_jpeg:
                    image.save(path, quality=92)
                else:
                    image.save(path, optimize=True)
                changed += 1
                print(f"upscaled x{factor}: {os.path.relpath(path, ROOT)}")
    print(f"done, {changed} textures upscaled")


if __name__ == "__main__":
    sys.exit(main())
