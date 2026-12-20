"""Realistic Fire Hit & Sweep textures (high resolution, smooth gradients, soft alpha).

Outputs (in OUT):
  sweep_0..sweep_7.png  256x256  turbulent flame band that follows vanilla's 8-frame sweep arc
  critical_hit.png      64x64    fiery burst with streaking sparks
  enchanted_hit.png, damage.png  fully transparent: enchanted-hit sparkles and damage hearts are hidden
"""
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter

VANILLA = Path(sys.argv[1])
OUT = Path(sys.argv[2])
OUT.mkdir(parents=True, exist_ok=True)
RNG = np.random.default_rng(26041)


# ------------------------------------------------------------------ helpers
def value_noise(h, w, cell, rng):
    gh, gw = h // cell + 2, w // cell + 2
    g = rng.random((gh, gw))
    ys = np.linspace(0, h / cell, h, endpoint=False)
    xs = np.linspace(0, w / cell, w, endpoint=False)
    y0, x0 = ys.astype(int), xs.astype(int)
    ty, tx = ys - y0, xs - x0
    ty = ty * ty * (3 - 2 * ty)
    tx = tx * tx * (3 - 2 * tx)
    a = g[y0][:, x0]
    b = g[y0][:, x0 + 1]
    c = g[y0 + 1][:, x0]
    d = g[y0 + 1][:, x0 + 1]
    top = a + (b - a) * tx[None, :]
    bot = c + (d - c) * tx[None, :]
    return top + (bot - top) * ty[:, None]


def fbm(h, w, base_cell, octaves, rng):
    out = np.zeros((h, w))
    amp, total, cell = 1.0, 0.0, base_cell
    for _ in range(octaves):
        out += amp * value_noise(h, w, max(2, int(cell)), rng)
        total += amp
        amp *= 0.5
        cell /= 2
    return out / total


def blur(a, r):
    im = Image.fromarray(np.clip(a * 255, 0, 255).astype(np.uint8), "L")
    return np.asarray(im.filter(ImageFilter.GaussianBlur(r)), dtype=np.float64) / 255.0


# temperature 0..1 -> colour (deep red -> orange -> yellow -> white-hot)
STOPS = np.array([
    [0.00, 40, 4, 2],
    [0.18, 120, 14, 4],
    [0.35, 200, 45, 8],
    [0.52, 245, 105, 18],
    [0.68, 255, 165, 40],
    [0.82, 255, 215, 110],
    [0.93, 255, 245, 200],
    [1.00, 255, 255, 245],
], dtype=np.float64)


def fire_colour(t, grey=False):
    t = np.clip(t, 0, 1)
    rgb = np.stack([np.interp(t, STOPS[:, 0], STOPS[:, i]) for i in (1, 2, 3)], axis=-1)
    if grey:
        l = np.clip(t * 1.15, 0, 1) * 255
        rgb = np.stack([l, l, l], axis=-1)
    return rgb


def to_image(temp, alpha, grey=False):
    rgb = fire_colour(temp, grey)
    rgba = np.dstack([rgb, np.clip(alpha, 0, 1) * 255]).round().astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def embers(h, w, pts, rng, size=1.4):
    field = np.zeros((h, w))
    yy, xx = np.mgrid[0:h, 0:w]
    for (y, x, b) in pts:
        field += b * np.exp(-((yy - y) ** 2 + (xx - x) ** 2) / (2 * size * size))
    return np.clip(field, 0, 1)


# ------------------------------------------------------------------ sweep
def stretched_noise(h, w, cell, octaves, rng, stretch=3.5):
    """fbm squashed horizontally / stretched vertically, so it reads as rising flame tongues."""
    small = fbm(max(8, int(h / stretch)), w, cell, octaves, rng)
    im = Image.fromarray((small * 255).astype(np.uint8), "L").resize((w, h), Image.BICUBIC)
    return np.asarray(im, dtype=np.float64) / 255.0


def smooth1d(a, sigma):
    k = np.arange(-int(3 * sigma), int(3 * sigma) + 1)
    g = np.exp(-(k ** 2) / (2 * sigma * sigma))
    g /= g.sum()
    pad = np.pad(a, len(k) // 2, mode="edge")
    return np.convolve(pad, g, mode="valid")


def sweep(frame):
    base = Image.open(VANILLA / f"particle_sweep_{frame}.png").convert("RGBA")
    src = np.asarray(base, dtype=np.float64)[:, :, 3] > 0
    W = H = 256
    S = W / base.width
    life = frame / 7.0
    rng = np.random.default_rng(1000 + frame)
    # fit a smooth centre line + thickness to vanilla's arc (removes the 32px stair steps)
    cols = [x for x in range(base.width) if src[:, x].any()]
    cx = np.array(cols, dtype=np.float64)
    cy = np.array([np.nonzero(src[:, x])[0].mean() for x in cols])
    th = np.array([src[:, x].sum() for x in cols], dtype=np.float64)
    fine_x = np.arange(W) / S - 0.5 + 0.5 / S
    valid = (fine_x >= cx.min() - 0.5) & (fine_x <= cx.max() + 0.5)
    cyf = np.interp(fine_x, cx, cy) * S + S / 2
    thf = np.interp(fine_x, cx, th) * S
    cyf = smooth1d(cyf, 6)
    thf = smooth1d(thf, 6)
    along = np.clip((fine_x - cx.min()) / max(1e-6, cx.max() - cx.min()), 0, 1)
    taper = np.where(valid, np.sin(np.pi * along) ** 0.5, 0.0)
    yy = np.arange(H)[:, None].astype(np.float64)
    half = np.maximum(thf, 3.0)[None, :] * 0.62
    d = (yy - cyf[None, :]) / half          # <0 above the centre (outer edge), >0 below (leading edge)
    band = np.exp(-(d ** 2) * 1.6) * taper[None, :]
    # flames lick outward (upward) from the arc
    above = np.clip(-d - 0.2, 0, None)
    reach = (6.5 - 3.5 * life)
    rise_env = np.exp(-above / reach * 1.0) * (d < 0.6) * taper[None, :]
    tongues = stretched_noise(H, W, 18, 5, rng, 3.8)
    warp = stretched_noise(H, W, 40, 3, rng, 2.0)
    tongues = np.clip(tongues * 0.75 + warp * 0.45 - 0.42 - above * 0.025, 0, 1) * 2.4
    flame = np.clip(rise_env * tongues, 0, 1)
    flick = fbm(H, W, 12, 4, rng)
    core = np.clip(band * (0.65 + 0.6 * flick), 0, 1)
    heat = np.maximum(core * (1.05 - 0.6 * life), flame * (0.95 - 0.5 * life))
    # leading edge white-hot
    lead = np.exp(-((d - 0.55) ** 2) * 6) * taper[None, :] * (1 - life) * 0.45
    heat = np.clip(heat + lead, 0, 1)
    glow = blur(heat, 9.0) * (0.55 - 0.25 * life)
    # embers lifting off
    pts = []
    for _ in range(14 + frame * 5):
        xi = rng.integers(0, W)
        if taper[xi] <= 0.05:
            continue
        y = cyf[xi] - rng.uniform(12, 70) - life * 45
        pts.append((y, xi + rng.uniform(-10, 10), rng.uniform(0.55, 1.0)))
    sparks = embers(H, W, pts, rng, 1.25)
    temp = np.clip(np.maximum(heat, sparks * (0.9 - 0.35 * life)), 0, 1)
    # fade everything out before the texture border so nothing gets clipped
    edge = np.clip(np.minimum.reduce([yy / 28.0, (H - 1 - yy) / 10.0]) , 0, 1) * np.ones((1, W))
    xx = np.arange(W)[None, :].astype(np.float64)
    edge = edge * np.clip(np.minimum(xx / 10.0, (W - 1 - xx) / 10.0), 0, 1)
    temp = temp * edge
    alpha = np.clip(np.maximum(temp ** 0.8 * 1.5, glow * edge), 0, 1)
    alpha = np.where(alpha < 0.035, 0, alpha)
    return to_image(temp, alpha)


# ------------------------------------------------------------------ crit burst
def burst(grey=False, seed=7):
    rng = np.random.default_rng(seed)
    N = 64
    yy, xx = np.mgrid[0:N, 0:N] - (N - 1) / 2.0
    r = np.hypot(xx, yy) / (N / 2)
    ang = np.arctan2(yy, xx)
    core = np.exp(-(r / 0.18) ** 2)
    # four main diagonal rays (matches the vanilla X) plus thin secondary rays
    rays = np.abs(np.cos(2 * (ang - math.pi / 4))) ** 28 * np.exp(-(r / 0.85) ** 2)
    rays2 = np.abs(np.cos(6 * ang + 0.4)) ** 60 * np.exp(-(r / 0.6) ** 2) * 0.55
    n = value_noise(N, N, 6, rng)
    flick = np.clip(1.0 - r * 1.1 + (n - 0.5) * 0.5, 0, 1) ** 1.5
    heat = np.clip(core * 1.1 + rays * 0.95 + rays2 + flick * 0.35, 0, 1)
    pts = [(N / 2 + 26 * math.sin(a), N / 2 + 26 * math.cos(a), 0.9) for a in rng.uniform(0, 2 * math.pi, 7)]
    heat = np.maximum(heat, embers(N, N, pts, rng, 1.2) * 0.8)
    glow = blur(heat, 3.0) * 0.5
    alpha = np.clip(np.maximum(heat * 1.7, glow), 0, 1)
    alpha = np.where(alpha < 0.04, 0, alpha)
    return to_image(heat, alpha, grey)


for f in range(8):
    sweep(f).save(OUT / f"sweep_{f}.png")
burst(False).save(OUT / "critical_hit.png")
# Only crits and sweeps show flames. Hide every other hit particle with a fully transparent texture.
for hidden in ("enchanted_hit", "damage"):
    Image.new("RGBA", (8, 8), (0, 0, 0, 0)).save(OUT / f"{hidden}.png")
print("done")
