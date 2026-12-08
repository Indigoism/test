#!/bin/bash
# Construit tagalog.apk à partir de ../tagalog/index.html (outils : apt install aapt zipalign apksigner android-sdk-platform-23 dalvik-exchange default-jdk-headless)
set -e; cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar; KS=${KEYSTORE:-.keystore}
rm -rf gen obj bin; mkdir -p gen obj bin assets
{ echo '<!doctype html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><style>:root{padding-top:env(safe-area-inset-top,0px);padding-bottom:env(safe-area-inset-bottom,0px)}body{margin:0}img{max-width:100%}[hidden]{display:none!important}</style></head><body>'
  cat ../tagalog/index.html; echo '</body></html>'; } > assets/index.html
rm -rf assets/audio; [ -d ../tagalog/audio ] && cp -r ../tagalog/audio assets/audio
aapt package -f -m -J gen -M AndroidManifest.xml -S res -I $JAR
javac -nowarn --release 8 -cp $JAR -d obj $(find src gen -name '*.java') 2>&1 | grep -v "JAVA_TOOL_OPTIONS\|_JAVA_OPTIONS\|warning" || true
dalvik-exchange --dex --output=bin/classes.dex obj
aapt package -f -0 mp3 -0 json -M AndroidManifest.xml -S res -A assets -I $JAR -F bin/unsigned.apk
(cd bin && aapt add unsigned.apk classes.dex)
zipalign -f 4 bin/unsigned.apk bin/aligned.apk
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -alias tagalog -keyalg RSA -keysize 2048 -validity 10000 -storepass tagalog -keypass tagalog -dname "CN=Tagalog" 2>/dev/null
apksigner sign --ks "$KS" --ks-pass pass:tagalog --key-pass pass:tagalog --out tagalog.apk bin/aligned.apk
apksigner verify tagalog.apk && ls -la tagalog.apk
