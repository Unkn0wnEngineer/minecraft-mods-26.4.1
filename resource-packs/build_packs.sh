#!/usr/bin/env bash
# Builds every resource pack zip into $1 (default /tmp/rp).
#  - Fire (pixel) and Fire (realistic) are generated from the scripts here, using Mojang's 26.4.1 sweep
#    frames as the shape reference (fetched from the misode/mcmeta mirror of the vanilla assets).
#  - The netherite scythe pack is stored ready-made as base64 text and checked against its sha256.
set -e
DEST=${1:-/tmp/rp}
HERE=$(cd "$(dirname "$0")" && pwd)
mkdir -p "$DEST"
python3 -m pip install -q --break-system-packages pillow numpy >/dev/null 2>&1 || python3 -m pip install -q pillow numpy >/dev/null 2>&1 || true

V=/tmp/vanilla-ref; rm -rf $V /tmp/mcmeta; mkdir -p $V
git clone -q --depth 1 --branch 26.4.1-assets --filter=blob:none --sparse https://github.com/misode/mcmeta.git /tmp/mcmeta
git -C /tmp/mcmeta sparse-checkout set assets/minecraft/textures/particle
for i in 0 1 2 3 4 5 6 7; do cp /tmp/mcmeta/assets/minecraft/textures/particle/sweep_$i.png $V/particle_sweep_$i.png; done

W=/tmp/packwork; rm -rf $W; mkdir -p $W
python3 "$HERE/fire_pixel_gen.py" $V $W/pixel-tex
python3 "$HERE/fire_realistic_gen.py" $V $W/real-tex

make_fire () { # name textures description resample
  local d=$W/$1
  mkdir -p $d/assets/minecraft/textures/particle
  cp $2/*.png $d/assets/minecraft/textures/particle/
  printf '{\n  "pack": {\n    "description": "%s",\n    "min_format": 104,\n    "max_format": 104\n  }\n}\n' "$3" > $d/pack.mcmeta
  python3 - "$2" "$d/pack.png" "$4" <<'PY'
import sys
from PIL import Image
src, out, mode = sys.argv[1], sys.argv[2], sys.argv[3]
rs = Image.LANCZOS if mode == "smooth" else Image.NEAREST
icon = Image.new("RGBA", (128, 128), (24, 18, 22, 255))
icon.alpha_composite(Image.open(f"{src}/sweep_3.png").convert("RGBA").resize((128, 128), rs), (0, 12))
icon.alpha_composite(Image.open(f"{src}/critical_hit.png").convert("RGBA").resize((64, 64), rs), (32, 58))
icon.save(out)
PY
  (cd $d && rm -f "$DEST/$1.zip" && zip -q -r -X "$DEST/$1.zip" pack.mcmeta pack.png assets)
}
make_fire Fire_Hit_And_Sweep_Pixel_26.4.1 $W/pixel-tex "Fire crits, hits and sweeps (pixel) \u2022 26.4.1" pixel
make_fire Fire_Hit_And_Sweep_Realistic_26.4.1 $W/real-tex "Fire crits, hits and sweeps (realistic) \u2022 26.4.1" smooth

for b in "$HERE"/*.zip.b64; do
  [ -f "$b" ] || continue
  z="$DEST/$(basename "$b" .b64)"
  base64 -d "$b" > "$z"
  if [ "$(sha256sum "$z" | cut -d' ' -f1)" != "$(cat "${b%.b64}.sha256")" ]; then
    echo "CHECKSUM MISMATCH: $z"; rm -f "$z"; exit 1
  fi
done
ls -l "$DEST"
