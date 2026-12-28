#!/usr/bin/env bash
# Builds Retro Lens without Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Usage: ANDROID_SDK=/path/to/sdk KEYSTORE=/path/to/your.keystore ./build.sh 1.9.7
# Needs JDK 17+ on PATH, Android build-tools 36 and platform android-36 or newer.
set -e
V=${1:?version}; SDK=${ANDROID_SDK:?set ANDROID_SDK}; BT="$SDK/build-tools/36.0.0"
AJ=$(ls -d "$SDK"/platforms/android-3*/android.jar | sort -V | tail -1)
rm -rf build; mkdir -p build/res build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml build/res/res.zip --java build/gen
python3 - <<'PY'
import zipfile, os
z = zipfile.ZipFile('build/base.apk', 'a')
for f in sorted(os.listdir('assets/previews')):
    z.write('assets/previews/' + f, 'assets/previews/' + f, compress_type=zipfile.ZIP_STORED)
z.close()
PY
javac -encoding UTF-8 --release 11 -nowarn -cp "$AJ" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --min-api 30 --lib "$AJ" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && jar uf ../base.apk classes.dex)
"$BT/zipalign" -f 4 build/base.apk build/aligned.apk
"$BT/apksigner" sign --ks "${KEYSTORE:?set KEYSTORE}" --out "RetroLens-$V.apk" build/aligned.apk
echo "Built RetroLens-$V.apk"
