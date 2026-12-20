#!/usr/bin/env bash
# All build + test logic lives here so it can change without editing the workflow file.
set +e
ROOT=$(pwd)
OUT=$ROOT/out
mkdir -p $OUT/logs $OUT/dist
status=0

if [ -f .github/png-bundle.tar.xz.b64 ]; then base64 -d .github/png-bundle.tar.xz.b64 | tar xJf -; fi

for m in merge-enchantments trimmable-tools; do
  if [ -f "$m/build.gradle" ]; then
    (cd $m && gradle build --stacktrace --no-configuration-cache) > $OUT/logs/$m.log 2>&1
    rc=$?
    echo "$m build exit=$rc" >> $OUT/logs/summary.txt
    [ $rc -ne 0 ] && status=1
    for j in $m/build/libs/*.jar; do
      case "$j" in *-sources.jar) ;; *) [ -f "$j" ] && cp "$j" $OUT/dist/ ;; esac
    done
  fi
done

# Copy selected vanilla sources so they can be read during porting.
if [ -f .github/inspect ]; then
  (cd merge-enchantments && gradle genSources --no-configuration-cache) > $OUT/logs/gensources.log 2>&1
  find ~/.gradle merge-enchantments/.gradle -name '*.jar' 2>/dev/null | grep -i -E 'minecraft.*sources' > $OUT/logs/source-jars.txt
  mkdir -p /tmp/mcsrc $OUT/vanilla-src
  while read j; do unzip -o -q "$j" -d /tmp/mcsrc; done < $OUT/logs/source-jars.txt
  (cd /tmp/mcsrc && while read p; do [ -n "$p" ] && cp -r --parents $p $OUT/vanilla-src/ 2>>$OUT/logs/inspect-missing.txt; done < $ROOT/.github/inspect)
  find ~/.gradle -name 'fabric-*.jar' 2>/dev/null | sort > $OUT/logs/fabric-jars.txt
fi

# Optional runtime tests.
if [ -f .github/test.sh ]; then
  bash .github/test.sh > $OUT/logs/test.log 2>&1
  rc=$?
  echo "tests exit=$rc" >> $OUT/logs/summary.txt
  [ $rc -ne 0 ] && status=1
fi

for j in $OUT/dist/*.jar; do [ -f "$j" ] && base64 -w0 "$j" > "$j.b64"; done
echo "overall=$status" >> $OUT/logs/summary.txt
exit $status
