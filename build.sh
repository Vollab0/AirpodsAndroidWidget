#!/usr/bin/env bash
# Construit et signe l'APK sur Ubuntu ou Debian, sans Gradle ni Android Studio.
# Variables : KEYSTORE (conserver ce fichier : les mises à jour exigent la même clé), KEYPASS
set -euo pipefail
cd "$(dirname "$0")"
: "${KEYSTORE:?}" "${KEYPASS:?}"; export KEYPASS
SRC=app/src/main; B=build
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
RES=/usr/share/android-framework-res/framework-res.apk
rm -rf $B; mkdir -p $B/gen $B/classes
aapt package -f -m -0 arsc -I $RES -M $SRC/AndroidManifest.xml -S $SRC/res -A $SRC/assets -J $B/gen -F $B/app.apk
javac -nowarn -Xlint:-options -encoding UTF-8 -source 8 -target 8 -bootclasspath $JAR -d $B/classes $(find $SRC/java $B/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=$B/classes.dex $B/classes
(cd $B && zip -q app.apk classes.dex)
zipalign -f -p 4 $B/app.apk $B/aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYPASS --out $B/AirpodsAndroidWidget.apk $B/aligned.apk
apksigner verify --min-sdk-version 26 --print-certs $B/AirpodsAndroidWidget.apk
