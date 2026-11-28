"""Generates the addon textures from the Caster's Gauntlet originals.

usage: python3 make_textures.py <extracted casters_gauntlet jar dir> <resources dir>
"""
import random, sys, os
from PIL import Image

src, res = sys.argv[1], sys.argv[2]
rnd = random.Random(314)

def region(x, y):
    if x >= 32 and 9 <= y < 20: return 1          # focus setting (cap tint)
    if x >= 48 and y >= 20: return 2               # knuckles (cap tint)
    if 32 <= x < 40 and y >= 24: return 2
    return 0                                        # leather (dye tint)

# --- gauntlet: Thaumcraft 6 style leather, stitched seams, brighter metal -----------------
g = Image.open(os.path.join(src, 'assets/casters_gauntlet/textures/item/casters_gauntlet_basic.png')).convert('RGBA')
out = Image.new('RGBA', g.size)
for y in range(g.height):
    for x in range(g.width):
        r, gg, b, a = g.getpixel((x, y))
        if a == 0:
            continue
        lum = r / 255
        if region(x, y) == 0:
            # TC6 leather: light base (the dye tint darkens it), soft grain, darker seams
            v = 0.26 + lum * 1.0 + rnd.uniform(-0.03, 0.03)
            if lum < 0.17:                       # original dark details become seams
                v = 0.24
            if y in (11, 16, 26, 29) and x % 3 == 1 and lum >= 0.17:
                v = 0.78                         # stitches
            if y in (9, 19):                     # cuff edge
                v = 0.36
        else:
            # metal fittings: shade each stud/ring like polished metal -
            # bright top-left edge, dark bottom-right edge, specular dot, dark recesses
            def metal(xx, yy):
                return 0 <= xx < g.width and 0 <= yy < g.height and g.getpixel((xx, yy))[3] \
                    and region(xx, yy) == region(x, y)
            v = 0.62 + lum * 0.2
            if not metal(x, y - 1) or not metal(x - 1, y):
                v = 0.88                                        # lit edge
            if not metal(x, y + 1) or not metal(x + 1, y):
                v = 0.56                                        # soft shadowed edge
            if not metal(x - 1, y - 1) and not metal(x - 1, y) and not metal(x, y - 1):
                v = 1.0                                         # specular corner
            if lum < 0.35 and metal(x, y - 1) and metal(x, y + 1):
                v = 0.40                                        # recess inside the setting
        c = max(0, min(255, int(v * 255)))
        out.putpixel((x, y), (c, c, c, a))
dst = os.path.join(res, 'assets/casters_gauntlet/textures/item')
os.makedirs(dst, exist_ok=True)
out.save(os.path.join(dst, 'casters_gauntlet_basic.png'))

# --- inlays: recolour the wooden inlay sprite ----------------------------------------------
base = Image.open(os.path.join(src, 'assets/casters_gauntlet/textures/item/magic_circuit_inlay_wood.png')).convert('RGBA')
palettes = {
    # dark -> light ramp
    'flux': [(60, 10, 10), (150, 25, 20), (230, 60, 40), (255, 160, 120)],          # redstone + copper
    'pneumatic': [(70, 45, 20), (150, 105, 45), (215, 170, 85), (250, 225, 160)],    # brass
    'mana': [(15, 40, 90), (40, 110, 200), (90, 190, 250), (200, 245, 255)],         # manasteel / mana
}
idst = os.path.join(res, 'assets/classic_gauntlet/textures/item')
os.makedirs(idst, exist_ok=True)
for name, pal in palettes.items():
    img = Image.new('RGBA', base.size)
    for y in range(base.height):
        for x in range(base.width):
            r, g2, b, a = base.getpixel((x, y))
            if a == 0:
                continue
            l = (0.3 * r + 0.59 * g2 + 0.11 * b) / 255
            t = min(0.999, l * 1.25) * (len(pal) - 1)
            i = int(t); f = t - i
            c = tuple(int(pal[i][k] * (1 - f) + pal[i + 1][k] * f) for k in range(3))
            img.putpixel((x, y), c + (a,))
    # a glowing "circuit" node in the middle
    cx, cy = base.width // 2, base.height // 2
    if img.getpixel((cx, cy))[3]:
        img.putpixel((cx, cy), pal[-1] + (255,))
    img.save(os.path.join(idst, f'magic_circuit_inlay_{name}.png'))
print('textures written')
