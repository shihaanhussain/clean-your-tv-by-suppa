#!/bin/bash
# Windows (Git Bash) version of build.sh: the same steps, with Windows paths, no zip or python3 needed.
# Needs JAVA_HOME and ANDROID_HOME. "build-win.sh check" also runs the regression checks, side by side.
set -e
cd "$(dirname "$0")"
export PYTHONUTF8=1 MSYS_NO_PATHCONV=1 MSYS2_ARG_CONV_EXCL='*'
BT="$ANDROID_HOME/build-tools/34.0.0"; JAR="$ANDROID_HOME/platforms/android-30/android.jar"; J="$JAVA_HOME/bin"
VN="$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)"
IFS=. read -r A B C <<<"$VN"; VC="${VERSION_CODE:-$(( (10#$A*10000 + 10#$B*100 + 10#${C%%[!0-9]*})*10 ))}"
checks() { # started as soon as the code is compiled, so they run while the app is packed
mkdir -p build/test-classes
"$J/javac" -nowarn -encoding UTF-8 -cp "build/classes;$JAR" -d build/test-classes tests/RefreshRegression.java
pushd .. >/dev/null; P=()
"$J/java" -Dfile.encoding=UTF-8 -cp "launcher/build/test-classes;launcher/build/classes;$JAR" com.vesper.home.RefreshRegression > launcher/build/t_regression.log 2>&1 & P+=("$!:regression")
for t in settings_navigation sleep_timer title_ids settings_pages shelf_stage now_playing; do python launcher/tests/${t}_probe.py > launcher/build/t_$t.log 2>&1 & P+=("$!:$t"); done
popd >/dev/null; }
if [ "$1" != tests ]; then # "tests": only the checks, on the last build
python strings_check.py
rm -rf build; mkdir -p build/res build/classes build/dex build/assets
cp -R assets/. build/assets/; mkdir -p build/assets/licenses; cp ../LICENSE ../NOTICE build/assets/licenses/
"$BT/aapt2.exe" compile --dir res -o build/res/res.zip
L=(); Q=(); for l in $(python strings_check.py --offered | tr -d '\r'); do "$BT/aapt2.exe" compile "translations\\values-$l\\strings.xml" -o build/res/ & Q+=($!); L+=("build/res/values-${l}_strings.arsc.flat"); done; for q in "${Q[@]}"; do wait $q; done
"$BT/aapt2.exe" link -I "$JAR" -A build/assets --manifest AndroidManifest.xml -o build/base.apk build/res/res.zip "${L[@]}" --java build/gen --min-sdk-version 26 --target-sdk-version 35 --version-code "$VC" --version-name "$VN" --replace-version --auto-add-overlay --rename-manifest-package tv.suppa.home
"$BT/aapt2.exe" dump badging build/base.apk > build/res/badging.txt & B1=$!
"$BT/aapt2.exe" dump resources build/base.apk > build/res/resources.txt & B2=$!; wait $B1; wait $B2
python strings_check.py --apk build/res/badging.txt build/res/resources.txt
find src build/gen -name '*.java' > build/src.txt
"$J/javac" -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR" -classpath "$JAR;$BT/core-lambda-stubs.jar" -d build/classes @build/src.txt
python strip_mp.py build/classes
if [ "$1" = check ]; then checks; fi
"$J/jar" cf build/classes.jar -C build/classes .
"$J/java" -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$JAR" --output build/dex build/classes.jar
python -c "import shutil,zipfile;shutil.copy('build/base.apk','build/unsigned.apk');z=zipfile.ZipFile('build/unsigned.apk','a',zipfile.ZIP_DEFLATED);z.write('build/dex/classes.dex','classes.dex');z.close()"
"$BT/zipalign.exe" -f -p 4 build/unsigned.apk build/aligned.apk
K=local.keystore; [ -f $K ] || "$J/keytool" -genkeypair -keystore $K -storepass horizon-local -keypass horizon-local -alias local -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=SuppA TV (local build)" 2>/dev/null
"$J/java" -jar "$BT/lib/apksigner.jar" sign --ks $K --ks-pass pass:horizon-local --key-pass pass:horizon-local --out build/app.apk build/aligned.apk
"$J/java" -jar "$BT/lib/apksigner.jar" verify build/app.apk && ls -la build/app.apk
fi
[ "$1" = check ] || [ "$1" = tests ] || exit 0
if [ "$1" = tests ]; then checks; fi
F=0; for p in "${P[@]}"; do if wait "${p%%:*}"; then echo "PASS ${p#*:}"; else echo "FAIL ${p#*:}"; tail -4 "build/t_${p#*:}.log"; F=1; fi; done; exit $F
