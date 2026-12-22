#!/usr/bin/env bash
# All build + test logic lives here so it can change without editing the workflow file.
set +e
ROOT=$(pwd)
OUT=$ROOT/out
mkdir -p $OUT/logs $OUT/dist
status=0

# Trimmable Tools: files not in this repo (textures and unchanged sources) come from Apollo's
# original MIT-licensed repository at a pinned commit. Files in this repo always win.
if [ -d trimmable-tools ]; then
  git clone -q https://github.com/Apollounknowndev/trimmable-tools.git /tmp/tt-orig && git -C /tmp/tt-orig checkout -q 80b27439ffde49a5b9264469856b37e043dd37aa
  mkdir -p trimmable-tools/src/main
  (cd /tmp/tt-orig/src/common/main && find java resources -type f ! -path '*datapatched*') | while read f; do
    grep -qxF "$f" .github/tt-exclude 2>/dev/null && continue
    [ -e "trimmable-tools/src/main/$f" ] || { mkdir -p "$(dirname trimmable-tools/src/main/$f)"; cp "/tmp/tt-orig/src/common/main/$f" "trimmable-tools/src/main/$f"; }
  done
fi

for m in merge-enchantments trimmable-tools survival-fly; do
  if [ -f "$m/build.gradle" ]; then
    (cd $m && gradle build --stacktrace --no-configuration-cache) > $OUT/logs/$m.log 2>&1
    rc=$?
    echo "$m build exit=$rc" >> $OUT/logs/summary.txt
    grep -E -A4 "error:|warning: \[|FAILED|Exception" $OUT/logs/$m.log | head -300 > $OUT/logs/$m.errors.txt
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
  # Locate classes by name (one name per line in .github/find).
  if [ -f .github/find ]; then
    while read n; do [ -n "$n" ] && (cd /tmp/mcsrc && find . -name "$n.java") ; done < .github/find > $OUT/logs/find.txt
  fi
fi

# Resource packs (built before the tests so the client test can load them).
if [ -f resource-packs/build_packs.sh ]; then
  bash resource-packs/build_packs.sh /tmp/rp > $OUT/logs/packs.log 2>&1
  rc=$?
  echo "packs build exit=$rc" >> $OUT/logs/summary.txt
  [ $rc -ne 0 ] && status=1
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

# When everything passes, keep the ready-to-use jars in one folder on main.
if [ $status -eq 0 ]; then
  mkdir -p mod-jars
  rm -f mod-jars/*.jar
  cp $OUT/dist/merge-enchantments-fabric-*.jar mod-jars/merge-enchantments-fabric-26.4.1.jar
  cp $OUT/dist/trimmable-tools-fabric-*.jar mod-jars/trimmable-tools-fabric-2.1.1-26.4.1.jar
  cp $OUT/dist/survival-fly-fabric-*.jar mod-jars/survival-fly-fabric-26.4.1.jar
  # Ready-to-use resource packs built above.
  rm -f mod-jars/*.zip
  cp /tmp/rp/*.zip mod-jars/ 2>/dev/null
  git config user.name "build-bot"
  git config user.email "build-bot@users.noreply.github.com"
  git add mod-jars
  if ! git diff --cached --quiet; then
    git commit -q -m "Update mod jars" && git push -q origin HEAD:main >> $OUT/logs/summary.txt 2>&1
    echo "mod-jars updated" >> $OUT/logs/summary.txt
  fi
fi
exit $status
