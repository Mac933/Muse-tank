#!/usr/bin/env python3
"""Generate the HD graphics set in assets/texture_hd/ (mirroring texture/).

Style: the user's reference - light green field, sand patches, grey roads
and concrete blocks, dark firs/palms, bright UI panel. All art is drawn
or restyled here from our own code / the game's own classic sheets; no
assets are copied from the reference screenshot.

Prebuilt HD art (tools/hd_assets/*.webp.b64, base64 WebP decoded here so
the repository stays text-only): wall atlas and enemy tank/turret sheets,
redrawn tile by tile from the original TankzorsPro sheets with the
original proportions preserved and colours calibrated to the original
pixels. If a prebuilt sheet is missing, the procedural fallback below
is used instead.
Redrawn from scratch: explosions, touch buttons (play/pause/knob),
menu background.
Restyled + upscaled from the classic sheets (layout/semantics preserved):
terrain, buildings, palms, icons, powerups, bullets, mines,
spikes, triggers, clouds, tracks, rings, health bars, overlays, aircraft.
Classic sheets in assets/texture/ are never modified, so the in-game
"Classic / HD" switch can pick either set at load time.
"""
import base64
import io
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageEnhance, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "assets")
CLASSIC = os.path.join(ASSETS, "texture")
HD = os.path.join(ASSETS, "texture_hd")
sys.path.insert(0, HERE)
import make_hd_tank  # noqa: E402


def save(img, rel):
    path = os.path.join(HD, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if rel.lower().endswith((".jpg", ".jpeg")):
        img.convert("RGB").save(path, quality=92)
    else:
        img.save(path, optimize=True)
    print("hd:", rel, img.size)


def load_classic(rel):
    return Image.open(os.path.join(CLASSIC, rel)).convert("RGBA")


def load_prebuilt(name):
    """Decode a prebuilt HD sheet from tools/hd_assets/<name>.webp.b64.

    Returns None when the file is absent (procedural fallback then runs).
    """
    path = os.path.join(HERE, "hd_assets", name + ".webp.b64")
    if not os.path.exists(path):
        return None
    with open(path, "rb") as fh:
        raw = base64.b64decode(fh.read())
    img = Image.open(io.BytesIO(raw))
    img.load()
    return img.convert("RGBA")


def frames(img, count):
    w = img.width // count
    return [img.crop((i * w, 0, (i + 1) * w, img.height)) for i in range(count)]


def sheet(frame_list):
    w = sum(f.width for f in frame_list)
    h = max(f.height for f in frame_list)
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    x = 0
    for f in frame_list:
        out.paste(f, (x, 0))
        x += f.width
    return out


def enhance(img, color=1.18, bright=1.08, contrast=1.05, sharp=90):
    img = ImageEnhance.Color(img).enhance(color)
    img = ImageEnhance.Brightness(img).enhance(bright)
    img = ImageEnhance.Contrast(img).enhance(contrast)
    return img.filter(ImageFilter.UnsharpMask(radius=2, percent=sharp, threshold=2))


def restyle_frame(frame, tw, th, seed=0, detail=None):
    """Upscale one classic frame into the light reference palette."""
    img = frame.resize((tw, th), Image.LANCZOS)
    # Lift shadows toward the bright reference look, keep hue/layout.
    px = img.load()
    for y in range(th):
        for x in range(tw):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            r = min(255, int(r * 1.12 + 14))
            g = min(255, int(g * 1.14 + 16))
            b = min(255, int(b * 1.08 + 10))
            px[x, y] = (r, g, b, a)
    img = enhance(img)
    if detail:
        detail(img, seed)
    return img


def speckle(img, seed, colours, count=90, alpha=70):
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img, "RGBA")
    for _ in range(count):
        x, y = rnd.randrange(img.width), rnd.randrange(img.height)
        if img.getpixel((x, y))[3] == 0:
            continue
        c = rnd.choice(colours)
        d.line([x, y, x + rnd.randint(-2, 2), y - rnd.randint(2, 5)],
               fill=c + (alpha,), width=1)


def bevel(img, seed=0):
    d = ImageDraw.Draw(img, "RGBA")
    w, h = img.size
    d.rectangle([1, 1, w - 2, h - 2], outline=(255, 255, 255, 90), width=2)
    d.rectangle([3, 3, w - 4, h - 4], outline=(0, 0, 0, 70), width=2)
    for cx, cy in ((8, 8), (w - 9, 8), (8, h - 9), (w - 9, h - 9)):
        d.ellipse([cx - 3, cy - 3, cx + 3, cy + 3], fill=(60, 62, 66, 200),
                  outline=(220, 224, 228, 200))


def dominant(frame):
    small = frame.resize((8, 8)).convert("RGBA")
    r = g = b = n = 0
    for pr, pg, pb, pa in small.getdata():
        if pa > 40:
            r += pr; g += pg; b += pb; n += 1
    if not n:
        return (0, 0, 0)
    return (r // n, g // n, b // n)


# ---------------------------------------------------------------- sheets
def ground():
    src = load_classic("terrain/ground.png")
    out = []
    for i, f in enumerate(frames(src, 106)):
        r, g, b = dominant(f)

        def detail(img, seed, r=r, g=g, b=b):
            if g >= r and g >= b:      # grass: light green + blades
                speckle(img, seed, [(70, 140, 40), (150, 210, 90)], 110, 80)
            elif r > g > b:            # sand / dirt
                speckle(img, seed, [(190, 160, 100), (240, 220, 170)], 70, 70)
            else:                      # road / plate: light grey speckle
                speckle(img, seed, [(150, 152, 156), (225, 228, 232)], 60, 60)
        out.append(restyle_frame(f, 32, 32, seed=i, detail=detail))
    save(sheet(out), "terrain/ground.png")


def walls():
    prebuilt = load_prebuilt("walls")
    if prebuilt is not None:
        # 18 tiles of 224x224, same order/geometry as the classic sheet
        # (the game splits the atlas by its height).
        save(prebuilt, "terrain/walls.png")
        return
    src = load_classic("terrain/walls.png")
    out = []
    for i, f in enumerate(frames(src, 18)):
        def detail(img, seed, i=i):
            if i <= 12:
                bevel(img)
            speckle(img, seed, [(255, 255, 255), (40, 44, 40)], 40, 45)
        out.append(restyle_frame(f, 80, 80, seed=100 + i, detail=detail))
    save(sheet(out), "terrain/walls.png")


def simple_sheet(rel, count, tw, th, detail=None, **enh):
    src = load_classic(rel)
    out = [restyle_frame(f, tw, th, seed=i, detail=detail)
           for i, f in enumerate(frames(src, count))]
    save(sheet(out), rel)


def palette(base, hull, turret, light):
    p = dict(base)
    p.update(hull_top=hull[0], hull_bottom=hull[1], skirt=hull[0],
             turret_base=turret, rings=[turret,
                                        tuple(min(255, c + 24) for c in turret),
                                        tuple(min(255, c + 48) for c in turret),
                                        tuple(min(255, c + 72) for c in turret)],
             hatch=turret, box=turret, mantlet=turret,
             light=light, light_dark=tuple(c // 3 for c in light),
             camo=None, accent=None)
    return p


def enemy_tanks():
    base = make_hd_tank.SILVER
    specs = [
        ("tanks/tank_light.png",
         palette(base, ((150, 190, 110), (92, 128, 64)), (96, 128, 62),
                 (255, 220, 80))),
        ("tanks/tank_heavy.png",
         palette(base, ((210, 120, 96), (140, 66, 48)), (128, 52, 40),
                 (255, 90, 60))),
        ("tanks/tank_siege.png",
         palette(base, ((150, 170, 200), (92, 110, 140)), (76, 96, 128),
                 (120, 220, 255))),
        ("tanks/tank_kamikaze.png",
         palette(base, ((245, 190, 90), (196, 128, 44)), (180, 104, 32),
                 (255, 60, 40))),
        ("tanks/turret.png",
         palette(base, ((170, 178, 186), (110, 118, 128)), (96, 104, 112),
                 (255, 200, 80))),
    ]
    for rel, pal in specs:
        # Prebuilt HD sheet redrawn from the original tank (16 frames of
        # 160x160, frame 0 facing down, same rotation order as below).
        prebuilt = load_prebuilt(os.path.splitext(os.path.basename(rel))[0])
        if prebuilt is not None:
            save(prebuilt, rel)
            continue
        master = make_hd_tank.draw_master(pal)
        fr = []
        for i in range(16):
            f = master.rotate(-22.5 * i, resample=Image.BICUBIC,
                              center=(512, 512)).resize((160, 160), Image.LANCZOS)
            fr.append(f)
        save(sheet(fr), rel)


def explosion(rel, count, size, colours):
    out = []
    for i in range(count):
        t = i / max(1, count - 1)
        img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        rnd = random.Random(i * 7 + size)
        cx = cy = size // 2
        radius = int(size * (0.12 + 0.38 * math.sin(math.pi * min(1, t * 1.15))))
        for layer, col in enumerate(colours):
            r = max(4, int(radius * (1 - layer * 0.22)))
            alpha = int(235 * (1 - t * 0.55))
            blob = Image.new("RGBA", (size, size), (0, 0, 0, 0))
            d = ImageDraw.Draw(blob, "RGBA")
            for _ in range(14):
                ang = rnd.uniform(0, 6.28)
                dist = rnd.uniform(0, r * 0.55)
                x, y = cx + dist * math.cos(ang), cy + dist * math.sin(ang)
                rr = rnd.uniform(r * 0.35, r * 0.7)
                d.ellipse([x - rr, y - rr, x + rr, y + rr], fill=col + (alpha,))
            img.alpha_composite(blob.filter(ImageFilter.GaussianBlur(3)))
        d = ImageDraw.Draw(img, "RGBA")
        for _ in range(26):  # sparks / smoke flecks
            ang = rnd.uniform(0, 6.28)
            dist = rnd.uniform(radius * 0.5, radius * 1.25)
            x, y = cx + dist * math.cos(ang), cy + dist * math.sin(ang)
            d.ellipse([x - 2, y - 2, x + 2, y + 2],
                      fill=(70, 66, 62, int(160 * (1 - t))))
        out.append(img)
    save(sheet(out), rel)


def button(rel, kind, size=192):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    hot = rel.endswith("_h.png")
    fill = (70, 150, 235, 215) if hot else (30, 44, 64, 190)
    d.rounded_rectangle([10, 10, size - 11, size - 11], 42, fill=fill,
                        outline=(255, 255, 255, 220), width=6)
    c = size // 2
    if kind == "play":
        d.polygon([(c - 34, c - 52), (c - 34, c + 52), (c + 58, c)],
                  fill=(255, 255, 255, 245))
    else:  # pause
        for dx in (-46, 14):
            d.rounded_rectangle([c + dx, c - 52, c + dx + 32, c + 52], 10,
                                fill=(255, 255, 255, 245))
    save(img, rel)


def knob():
    size = 224
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    d.ellipse([14, 14, size - 15, size - 15], fill=(30, 44, 64, 170),
              outline=(255, 255, 255, 210), width=6)
    d.ellipse([64, 64, size - 65, size - 65], fill=(70, 150, 235, 220),
              outline=(255, 255, 255, 230), width=5)
    save(img, "ui/knob.png")


def menu_background():
    w, h = 1280, 720
    img = Image.new("RGBA", (w, h), (126, 190, 84, 255))
    rnd = random.Random(42)
    d = ImageDraw.Draw(img, "RGBA")
    for _ in range(2600):
        x, y = rnd.randrange(w), rnd.randrange(h)
        d.line([x, y, x + rnd.randint(-3, 3), y - rnd.randint(4, 10)],
               fill=rnd.choice([(90, 160, 58, 120), (168, 220, 110, 120)]), width=2)
    for _ in range(7):  # sand patches
        x, y = rnd.randrange(w), rnd.randrange(h)
        d.ellipse([x - 150, y - 60, x + 150, y + 60], fill=(222, 198, 140, 160))
    d.rectangle([0, h // 2 - 46, w, h // 2 + 46], fill=(158, 160, 164, 255))
    d.rectangle([w // 2 - 46, 0, w // 2 + 46, h], fill=(158, 160, 164, 255))
    for x in range(20, w, 90):
        d.rectangle([x, h // 2 - 4, x + 44, h // 2 + 4], fill=(245, 245, 245, 230))
    for y in range(20, h, 90):
        d.rectangle([w // 2 - 4, y, w // 2 + 4, y + 44], fill=(245, 245, 245, 230))
    for _ in range(26):  # concrete blocks + firs
        x, y = rnd.randrange(40, w - 90), rnd.randrange(40, h - 90)
        if abs(y - h // 2) < 80 or abs(x - w // 2) < 80:
            continue
        if rnd.random() < 0.5:
            d.rounded_rectangle([x, y, x + 56, y + 56], 8,
                                fill=(196, 200, 204, 255),
                                outline=(110, 114, 118, 255), width=3)
        else:
            for k in range(3):
                ww = 52 - k * 13
                d.polygon([(x + 28 - ww // 2, y + 56 - k * 18),
                           (x + 28 + ww // 2, y + 56 - k * 18),
                           (x + 28, y + 8 - k * 4)], fill=(34, 96, 52, 255))
    save(img.filter(ImageFilter.GaussianBlur(0.6)), "ui/index.jpg")


def upscale_mirror(rel, max_dim=2048):
    src = load_classic(rel)
    factor = 1
    for f in (3, 2):
        if src.width * f <= max_dim and src.height * f <= max_dim:
            factor = f
            break
    img = src.resize((src.width * factor, src.height * factor), Image.LANCZOS)
    save(enhance(img), rel)


def main():
    ground()
    walls()
    enemy_tanks()
    explosion("explosion/expl_big.png", 28, 144,
              [(120, 110, 104), (240, 120, 40), (255, 190, 70), (255, 245, 200)])
    explosion("explosion/expl_big_red.png", 12, 160,
              [(110, 70, 66), (230, 60, 40), (255, 140, 60), (255, 230, 190)])
    explosion("explosion/expl_big_plasma.png", 12, 160,
              [(70, 90, 140), (60, 160, 255), (140, 230, 255), (240, 255, 255)])
    simple_sheet("terrain/tracks.png", 20, 80, 80)
    simple_sheet("builds/buildings.png", 5, 96, 96, detail=lambda i, s: bevel(i))
    simple_sheet("builds/big_builds.png", 2, 192, 192, detail=lambda i, s: bevel(i))
    simple_sheet("builds/aircrafts.png", 2, 224, 224)
    simple_sheet("ui/palms.png", 5, 192, 192)
    simple_sheet("terrain/palms.png", 5, 192, 192)
    simple_sheet("ui/icons.png", 43, 76, 76)
    simple_sheet("ui/icons_ts.png", 12, 192, 192)
    simple_sheet("ui/powerups.png", 20, 80, 80)
    simple_sheet("ui/rings.png", 5, 112, 112)
    simple_sheet("bullet/bullets.png", 23, 96, 96)
    simple_sheet("terrain/mines.png", 5, 80, 80)
    simple_sheet("terrain/spikes.png", 3, 80, 80)
    simple_sheet("terrain/triggers.png", 10, 80, 80)
    simple_sheet("terrain/clouds.png", 6, 240, 160)
    simple_sheet("ui/health_red.png", 12, 96, 20)
    simple_sheet("ui/health_yell.png", 12, 96, 20)
    simple_sheet("ui/panel_health.png", 6, 56, 48)
    simple_sheet("ui/overlays.png", 5, 256, 256)
    simple_sheet("ui/overlay_corn.png", 4, 256, 256)
    button("ui/black/play.png", "play")
    button("ui/black/play_h.png", "play")
    button("ui/black/pause.png", "pause")
    button("ui/black/pause_h.png", "pause")
    knob()
    menu_background()
    for rel in ("ui/billet.png", "ui/enemy_icon.png", "ui/unity_icon.png",
                "ui/intro_logo.png", "ui/panel.png", "ui/panel_digits.png"):
        if os.path.exists(os.path.join(CLASSIC, rel)):
            upscale_mirror(rel)
    print("HD graphics set done")


if __name__ == "__main__":
    sys.exit(main())
