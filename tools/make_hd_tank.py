#!/usr/bin/env python3
"""Draw the HD player-tank skins: one crisp master sprite per skin
(facing down, like frame 0 of the original sheet) rotated into 16
direction frames.

Skins:
  tank_user_hd.png         "Silver Guardian" - silver hull, bronze turret,
                           red marker lights (colours of the original).
  tank_user_hd_night.png   "Night Predator"  - matte graphite hull, dark
                           turret, glowing cyan lights.
  tank_user_hd_desert.png  "Desert Scorpion" - sand hull with brown/olive
                           camouflage, amber lights.

Each sheet is 4096x256 (16 frames of 256x256). The sheets are generated
at build time (tools/upscale_assets.py calls this module), so no binary
art needs to live in the repository.
"""
import os
import random
from PIL import Image, ImageDraw, ImageFilter

S = 1024          # master canvas (supersampled 4x, frames end up 256)
FRAME = 256
OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                       "assets", "texture", "tanks")

SILVER = dict(
    track_top=(74, 78, 86), track_bottom=(28, 30, 36),
    tread=(16, 17, 20), tread_hi=(112, 118, 128),
    wheel=(52, 56, 64), wheel_hub=(150, 156, 166),
    hull_top=(226, 230, 236), hull_bottom=(148, 154, 164),
    hull_outline=(52, 56, 64), plate=(96, 102, 112), vent=(84, 90, 100),
    skirt=(178, 184, 194), skirt_outline=(70, 76, 86), rivet=(90, 96, 106),
    light_dark=(120, 16, 16), light=(255, 52, 40), light_hi=(255, 190, 170),
    barrel_top=(196, 202, 210), barrel_bottom=(104, 110, 120),
    barrel_outline=(44, 48, 56), barrel_hi=(238, 242, 246),
    muzzle=(128, 134, 144), muzzle_line=(52, 56, 64),
    turret_base=(122, 78, 36), turret_outline=(58, 38, 18),
    rings=[(146, 96, 44), (170, 114, 54), (196, 138, 68), (220, 164, 88)],
    turret_hi=(246, 204, 130), hatch=(150, 100, 48), hatch_center=(84, 56, 28),
    box=(104, 68, 34), mantlet=(138, 90, 42), mantlet_center=(70, 46, 22),
    camo=None, accent=None,
)

NIGHT = dict(
    track_top=(44, 48, 56), track_bottom=(14, 16, 20),
    tread=(8, 9, 12), tread_hi=(86, 96, 110),
    wheel=(30, 34, 42), wheel_hub=(110, 124, 140),
    hull_top=(74, 82, 96), hull_bottom=(34, 38, 48),
    hull_outline=(10, 12, 16), plate=(104, 120, 140), vent=(20, 24, 32),
    skirt=(48, 54, 66), skirt_outline=(14, 16, 22), rivet=(140, 156, 176),
    light_dark=(0, 70, 84), light=(0, 229, 255), light_hi=(200, 250, 255),
    barrel_top=(96, 106, 122), barrel_bottom=(40, 46, 58),
    barrel_outline=(12, 14, 18), barrel_hi=(190, 210, 230),
    muzzle=(58, 66, 80), muzzle_line=(16, 20, 26),
    turret_base=(30, 36, 48), turret_outline=(8, 10, 14),
    rings=[(42, 50, 66), (54, 64, 84), (68, 80, 102), (86, 100, 124)],
    turret_hi=(150, 190, 220), hatch=(52, 62, 80), hatch_center=(18, 24, 34),
    box=(36, 44, 58), mantlet=(46, 56, 74), mantlet_center=(14, 20, 30),
    camo=None, accent=(0, 200, 230),
)

DESERT = dict(
    track_top=(92, 74, 54), track_bottom=(42, 32, 22),
    tread=(30, 22, 14), tread_hi=(150, 124, 88),
    wheel=(70, 56, 38), wheel_hub=(196, 164, 112),
    hull_top=(232, 202, 144), hull_bottom=(182, 144, 90),
    hull_outline=(84, 62, 34), plate=(140, 108, 64), vent=(110, 84, 48),
    skirt=(206, 172, 114), skirt_outline=(96, 72, 40), rivet=(120, 92, 54),
    light_dark=(120, 64, 8), light=(255, 170, 0), light_hi=(255, 230, 170),
    barrel_top=(214, 182, 128), barrel_bottom=(140, 108, 66),
    barrel_outline=(72, 52, 28), barrel_hi=(248, 232, 196),
    muzzle=(166, 130, 82), muzzle_line=(84, 62, 34),
    turret_base=(140, 104, 58), turret_outline=(72, 50, 26),
    rings=[(162, 122, 70), (184, 142, 84), (206, 164, 102), (226, 188, 124)],
    turret_hi=(250, 226, 176), hatch=(170, 130, 78), hatch_center=(96, 70, 38),
    box=(128, 96, 54), mantlet=(156, 118, 68), mantlet_center=(84, 60, 32),
    camo=[(122, 92, 52), (106, 104, 58), (150, 116, 66)], accent=None,
)

SKINS = [
    ("tank_user_hd.png", SILVER),
    ("tank_user_hd_night.png", NIGHT),
    ("tank_user_hd_desert.png", DESERT),
]


def rgba(col, a=255):
    return col + (a,)


def gradient(size, top, bottom):
    """Vertical RGBA gradient image."""
    base = Image.new("RGBA", (1, size))
    for y in range(size):
        t = y / max(1, size - 1)
        base.putpixel((0, y), tuple(int(top[i] + (bottom[i] - top[i]) * t)
                                     for i in range(3)) + (255,))
    return base.resize((size, size))


def rounded_mask(box, radius):
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle(box, radius, fill=255)
    return mask


def camo_blotches(img, clip_mask, colours, seed=7, count=26):
    """Irregular camouflage spots clipped to clip_mask."""
    rnd = random.Random(seed)
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer, "RGBA")
    for _ in range(count):
        cx, cy = rnd.randint(280, 744), rnd.randint(200, 860)
        rx, ry = rnd.randint(46, 120), rnd.randint(30, 74)
        col = rnd.choice(colours)
        d.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], fill=rgba(col, 215))
        d.ellipse([cx - rx // 2, cy - ry, cx + rx // 2, cy + ry // 3],
                  fill=rgba(col, 215))
    layer.putalpha(Image.composite(layer.getchannel("A"),
                                   Image.new("L", (S, S), 0), clip_mask))
    img.alpha_composite(layer)


def draw_master(p):
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    # Soft baked shadow (the game adds another one, keep this subtle).
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle([268, 226, 806, 912], 90,
                                             fill=(0, 0, 0, 110))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(26)))
    d = ImageDraw.Draw(img, "RGBA")

    # Tracks.
    for x0, x1 in ((238, 392), (632, 786)):
        img.paste(gradient(S, p["track_top"], p["track_bottom"]),
                  (0, 0), rounded_mask([x0, 168, x1, 864], 66))
        d = ImageDraw.Draw(img, "RGBA")
        d.rounded_rectangle([x0, 168, x1, 864], 66,
                            outline=rgba(p["hull_outline"]), width=10)
        # Tread bars.
        for y in range(216, 840, 52):
            d.line([x0 + 14, y, x1 - 14, y], fill=rgba(p["tread"], 220), width=16)
            d.line([x0 + 14, y + 10, x1 - 14, y + 10],
                   fill=rgba(p["tread_hi"], 160), width=5)
        # Road wheels.
        cx = (x0 + x1) // 2
        for y in (268, 420, 572, 724):
            d.ellipse([cx - 52, y - 52, cx + 52, y + 52],
                      fill=rgba(p["wheel"]), outline=rgba(p["hull_outline"]), width=8)
            d.ellipse([cx - 20, y - 20, cx + 20, y + 20], fill=rgba(p["wheel_hub"]))

    # Hull, beveled at the front (bottom, facing down).
    hull = [(348, 196), (676, 196), (716, 300), (716, 716),
            (648, 848), (376, 848), (308, 716), (308, 300)]
    hull_mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(hull_mask).polygon(hull, fill=255)
    img.paste(gradient(S, p["hull_top"], p["hull_bottom"]), (0, 0), hull_mask)
    if p["camo"]:
        camo_blotches(img, hull_mask, p["camo"])
    d = ImageDraw.Draw(img, "RGBA")
    d.polygon(hull, outline=rgba(p["hull_outline"]), width=10)
    # Hull top plate and panel lines.
    d.rounded_rectangle([356, 232, 668, 800], 40,
                        outline=rgba(p["plate"], 200), width=6)
    d.line([356, 640, 668, 640], fill=rgba(p["plate"], 170), width=6)
    # Rear deck vents (top).
    for i in range(5):
        y = 258 + i * 30
        d.line([404, y, 620, y], fill=rgba(p["vent"], 220), width=12)
    # Side skirts over the tracks.
    for x0, x1 in ((292, 356), (668, 732)):
        d.rounded_rectangle([x0, 300, x1, 720], 26, fill=rgba(p["skirt"]),
                            outline=rgba(p["skirt_outline"]), width=7)
        if p["accent"]:
            d.line([(x0 + x1) // 2, 330, (x0 + x1) // 2, 690],
                   fill=rgba(p["accent"], 230), width=9)
    if p["camo"]:
        camo_blotches(img, hull_mask, p["camo"], seed=21, count=10)
        d = ImageDraw.Draw(img, "RGBA")
    # Rivets.
    for x in (376, 648):
        for y in range(280, 780, 84):
            d.ellipse([x - 9, y - 9, x + 9, y + 9], fill=rgba(p["rivet"]))
    # Marker lights on the front fenders, with a soft glow.
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow, "RGBA")
    for cx in (352, 672):
        gd.ellipse([cx - 54, 662, cx + 54, 770], fill=rgba(p["light"], 110))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(22)))
    d = ImageDraw.Draw(img, "RGBA")
    for cx in (352, 672):
        d.ellipse([cx - 26, 690, cx + 26, 742], fill=rgba(p["light_dark"]),
                  outline=rgba(p["hull_outline"]), width=7)
        d.ellipse([cx - 13, 700, cx + 13, 730], fill=rgba(p["light"]))
        d.ellipse([cx - 6, 704, cx + 4, 716], fill=rgba(p["light_hi"]))

    # Barrel (under the turret dome, pointing down).
    img.paste(gradient(S, p["barrel_top"], p["barrel_bottom"]),
              (0, 0), rounded_mask([482, 430, 542, 958], 26))
    d = ImageDraw.Draw(img, "RGBA")
    d.rounded_rectangle([482, 430, 542, 958], 26,
                        outline=rgba(p["barrel_outline"]), width=8)
    d.line([500, 470, 500, 930], fill=rgba(p["barrel_hi"], 200), width=9)
    if p["accent"]:
        d.line([528, 470, 528, 840], fill=rgba(p["accent"], 200), width=7)
    # Muzzle brake.
    d.rounded_rectangle([462, 856, 562, 946], 22, fill=rgba(p["muzzle"]),
                        outline=rgba(p["barrel_outline"]), width=8)
    for y in (884, 912):
        d.line([474, y, 550, y], fill=rgba(p["muzzle_line"]), width=10)
    d.ellipse([492, 930, 532, 962], fill=(18, 19, 22, 255))

    # Turret dome.
    turret = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(turret, "RGBA").ellipse([322, 246, 702, 626],
                                           fill=rgba(p["turret_base"]))
    img.alpha_composite(turret.filter(ImageFilter.GaussianBlur(2)))
    d = ImageDraw.Draw(img, "RGBA")
    d.ellipse([322, 246, 702, 626], outline=rgba(p["turret_outline"]), width=10)
    # Dome shading: concentric rings toward the highlight.
    for r, col in zip((168, 138, 104, 70), p["rings"]):
        d.ellipse([512 - r, 436 - r, 512 + r, 436 + r], fill=rgba(col))
    if p["camo"]:
        turret_mask = Image.new("L", (S, S), 0)
        ImageDraw.Draw(turret_mask).ellipse([322, 246, 702, 626], fill=255)
        camo_blotches(img, turret_mask, p["camo"], seed=33, count=12)
        d = ImageDraw.Draw(img, "RGBA")
        d.ellipse([322, 246, 702, 626],
                  outline=rgba(p["turret_outline"]), width=10)
    if p["accent"]:
        d.arc([352, 276, 672, 596], start=200, end=340,
              fill=rgba(p["accent"], 220), width=10)
    d.ellipse([448, 330, 540, 404], fill=rgba(p["turret_hi"], 190))
    # Hatch and details.
    d.ellipse([556, 300, 646, 390], fill=rgba(p["hatch"]),
              outline=rgba(p["turret_outline"]), width=8)
    d.ellipse([588, 332, 614, 358], fill=rgba(p["hatch_center"]))
    d.rounded_rectangle([382, 520, 470, 574], 16, fill=rgba(p["box"]),
                        outline=rgba(p["turret_outline"]), width=6)
    # Mantlet where the barrel leaves the turret.
    d.rounded_rectangle([452, 540, 572, 648], 30, fill=rgba(p["mantlet"]),
                        outline=rgba(p["turret_outline"]), width=8)
    d.ellipse([486, 574, 538, 626], fill=rgba(p["mantlet_center"]))
    return img


def make_sheet(palette, out_path):
    master = draw_master(palette)
    sheet = Image.new("RGBA", (FRAME * 16, FRAME), (0, 0, 0, 0))
    for i in range(16):
        # Original sheet: frame 0 faces down, frames turn counter-clockwise
        # in screen space (4 = left, 8 = up, 12 = right).
        frame = master.rotate(-22.5 * i, resample=Image.BICUBIC, center=(S / 2, S / 2))
        frame = frame.resize((FRAME, FRAME), Image.LANCZOS)
        sheet.paste(frame, (i * FRAME, 0))
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    sheet.save(out_path, optimize=True)
    print("wrote", out_path, sheet.size)


def main():
    for name, palette in SKINS:
        make_sheet(palette, os.path.join(OUT_DIR, name))


if __name__ == "__main__":
    main()
