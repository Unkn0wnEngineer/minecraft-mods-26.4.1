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
# Survival Fly client test
cd $ROOT/survival-fly
xvfb-run -a -s "-screen 0 1920x1080x24" gradle runClientGameTest --stacktrace --no-configuration-cache > $OUT/logs/survivalfly-client-gametest.log 2>&1
rc2=$?
find . -path '*screenshots*' -name '*.png' -exec cp {} $OUT/screenshots/ \;
for f in $OUT/screenshots/*survivalfly*.png; do [ -f "$f" ] && base64 -w0 "$f" > "$f.b64"; done
grep -n -E "survivalfly-test|AssertionError|Exception|FAILED|Mixin.*(error|fail)" $OUT/logs/survivalfly-client-gametest.log | cut -c1-400 | head -100 > $OUT/logs/survivalfly-client.highlights.txt
echo "survivalfly client gametest exit=$rc2"
# Same test again, but in a production install (real launcher, finished jar in mods/)
gradle prodClient --stacktrace --no-configuration-cache > $OUT/logs/survivalfly-prod.log 2>&1
rc3=$?
grep -n -E "survivalfly-test|AssertionError|Exception|FAILED|Loading [0-9]+ mods|survivalfly" $OUT/logs/survivalfly-prod.log | cut -c1-400 | head -150 > $OUT/logs/survivalfly-prod.highlights.txt
mkdir -p $OUT/screenshots/prod
find build -path '*prod*' -name '*.png' -path '*screenshots*' -exec cp {} $OUT/screenshots/prod/ \;
echo "survivalfly production client test exit=$rc3"
[ $rc2 -eq 0 ] && rc2=$rc3
[ $rc -ne 0 ] && exit $rc
exit $rc2
