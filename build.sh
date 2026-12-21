#!/bin/bash
# Needs: KEYSTORE (path), KEYSTORE_PASSWORD. Optional: VERSION, REPO (owner/name)
set -euo pipefail
J=/usr/lib/android-sdk/platforms/android-23/android.jar
V=${VERSION:-1}
rm -rf out; mkdir -p out/obj out/assets
echo "${REPO:-}" > out/assets/repo.txt
javac --release 8 -cp $J -d out/obj src/com/example/teradl/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/obj
aapt package -f -M AndroidManifest.xml -I $J -A out/assets --replace-version --version-code $V --version-name $V -F out/u.apk
(cd out && aapt add u.apk classes.dex)
zipalign -f 4 out/u.apk out/a.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASSWORD --out out/TeraSaver.apk out/a.apk
apksigner verify out/TeraSaver.apk
