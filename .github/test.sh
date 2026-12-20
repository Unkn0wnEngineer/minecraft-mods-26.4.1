#!/usr/bin/env bash
# Client game test for Trimmable Tools: real game on a virtual screen with software rendering.
set +e
ROOT=$(pwd); OUT=$ROOT/out
sudo apt-get update -qq >/dev/null 2>&1
sudo apt-get install -y -qq xvfb mesa-vulkan-drivers libgl1-mesa-dri libegl1 >/dev/null 2>&1
# Resource packs under test (built by resource-packs/build_packs.sh in ci.sh).
export RP_DIR=/tmp/rp
cd trimmable-tools
xvfb-run -a -s "-screen 0 1920x1080x24" gradle runClientGameTest --stacktrace --no-configuration-cache > $OUT/logs/client-gametest.log 2>&1
rc=$?
mkdir -p $OUT/screenshots
find . -path '*screenshots*' -name '*.png' -exec cp {} $OUT/screenshots/ \;
for f in $OUT/screenshots/*.png; do [ -f "$f" ] && base64 -w0 "$f" > "$f.b64"; done
grep -n -i -E "rp-test|resourcepack|trimmable|mixin.*(error|fail)|Unable to find texture|Failed to load palette|Couldn't|Exception|ERROR" $OUT/logs/client-gametest.log | grep -v -i -E "flite|narrator|ALSA|OpenAL|Realms|SignedJWT|resource path|Suppressed|Anisotropic|swapchain" | cut -c1-400 | head -200 > $OUT/logs/client-gametest.highlights.txt
find . -name 'latest.log' -path '*run*' -exec cp {} $OUT/logs/client-latest.log \;
echo "client gametest exit=$rc"
exit $rc
