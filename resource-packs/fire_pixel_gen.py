"""Generates the Fire Hit & Sweep particle textures at double vanilla resolution.

Outputs (in out/fire/):
  sweep_0..sweep_7.png  64x64  fire arc that follows vanilla's 8-frame sweep shape
  critical_hit.png      16x16  flaming four-point spark (crit)
  enchanted_hit.png, damage.png  fully transparent: enchanted-hit sparkles and damage hearts are hidden
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

VANILLA = Path(sys.argv[1])
OUT = Path(sys.argv[2])
OUT.mkdir(parents=True, exist_ok=True)


def hx(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


# hottest -> coolest
FIRE = [hx(c) for c in ["#fffbe6", "#fff1a8", "#ffd54a", "#ffad1f", "#f57a1a", "#e2481a", "#b52a14", "#7a170e"]]
GREYS = [hx(c) for c in ["#ffffff", "#f2f2f2", "#dcdcdc", "#c4c4c4", "#a8a8a8", "#8c8c8c", "#6e6e6e", "#505050"]]


def ramp(pal, t):
    """t: 0 = hottest, 1 = coolest."""
    t = min(max(t, 0.0), 1.0)
    return pal[min(int(t * (len(pal) - 1) + 0.5), len(pal) - 1)]


def noise1d(n, seed, scale=4.0):
    rnd = random.Random(seed)
    pts = [rnd.random() for _ in range(int(n / scale) + 3)]
    out = []
    for i in range(n):
        f = i / scale
        a, b = pts[int(f)], pts[int(f) + 1]
        t = f - int(f)
        t = t * t * (3 - 2 * t)
        out.append(a + (b - a) * t)
    return out


# ---------------------------------------------------------------- sweeps
def sweep(frame):
    base = Image.open(VANILLA / f"particle_sweep_{frame}.png").convert("RGBA")
    S = 2
    W, H = base.width * S, base.height * S
    mask = [[base.getpixel((x // S, y // S))[3] > 0 for x in range(W)] for y in range(H)]
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    # life: frames 0-3 burn hot, 4-7 cool toward embers
    life = frame / 7.0
    heat_shift = max(0.0, life - 0.35) * 0.9
    flame_h = noise1d(W, 100 + frame * 7, 3.0)
    flick = noise1d(W, 900 + frame * 13, 1.7)
    cols = {}
    for x in range(W):
        ys = [y for y in range(H) if mask[y][x]]
        if ys:
            cols[x] = (min(ys), max(ys))
    xs = sorted(cols)
    if not xs:
        return img
    x0, x1 = xs[0], xs[-1]
    for x, (top, bot) in cols.items():
        thick = bot - top + 1
        along = (x - x0) / max(1, x1 - x0)
        # body of the arc: white-hot along the inner (leading) edge, orange/red toward the outside
        for y in range(top, bot + 1):
            if not mask[y][x]:
                continue
            d = (bot - y) / max(1, thick - 1) if thick > 1 else 0.0
            t = 0.05 + d * 0.55 + heat_shift
            px[x, y] = (*ramp(FIRE, t), 255)
        # flame tongues licking outward (above the arc), tapering at the tips of the arc
        taper = math.sin(math.pi * min(max(along, 0.0), 1.0)) ** 0.6
        h = int((2 + flame_h[x] * 9) * taper * (1.0 - life * 0.55))
        if flick[x] < 0.18:
            h = h // 3
        for k in range(1, h + 1):
            y = top - k
            if y < 0:
                break
            t = 0.25 + (k / max(1, h)) * 0.7 + heat_shift
            a = 255 if k < h else 200
            px[x, y] = (*ramp(FIRE, t), a)
    # embers drifting off the arc
    rnd = random.Random(4242 + frame)
    embers = 6 + frame * 2
    for _ in range(embers):
        x = rnd.choice(xs)
        top, _ = cols[x]
        y = top - rnd.randint(3, 14) - int(life * 8)
        x += rnd.randint(-3, 3)
        if 0 <= x < W and 0 <= y < H and px[x, y][3] == 0:
            c = ramp(FIRE, 0.2 + rnd.random() * 0.5 + heat_shift * 0.6)
            px[x, y] = (*c, 255)
    return img


# ---------------------------------------------------------------- crit spark
def spark(pal, seed):
    N = 16
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    px = img.load()
    c = (N - 1) / 2.0
    for y in range(N):
        for x in range(N):
            dx, dy = x - c, y - c
            r = math.hypot(dx, dy)
            arm = min(abs(dx - dy), abs(dx + dy)) / math.sqrt(2)
            v = 0.0
            if r < 2.3:
                v = 1.0 - r / 7.0                      # white-hot core
            elif arm < max(0.5, 1.45 - r * 0.12) and r < 9.6:
                v = 0.92 - (r - 2.3) / 8.5             # arms cool toward the tips
            if v <= 0.0:
                continue
            px[x, y] = (*ramp(pal, 1.0 - v), 255)
    # flicker sparks between the arms
    for (sx, sy, t) in [(7, 2, 0.45), (13, 8, 0.55), (8, 13, 0.45), (2, 7, 0.55), (7, 0, 0.75), (15, 7, 0.8)]:
        if px[sx, sy][3] == 0:
            px[sx, sy] = (*ramp(pal, t), 255)
    return img


for f in range(8):
    sweep(f).save(OUT / f"sweep_{f}.png")
spark(FIRE, 7).save(OUT / "critical_hit.png")
# Only crits and sweeps show flames. Hide every other hit particle with a fully transparent texture.
for hidden in ("enchanted_hit", "damage"):
    Image.new("RGBA", (8, 8), (0, 0, 0, 0)).save(OUT / f"{hidden}.png")
print("done")
