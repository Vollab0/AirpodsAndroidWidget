#!/usr/bin/env bash
# Teste le décodage du signal, puis redessine les images du README avec le code du widget. Demande un JDK 11 ou plus.
set -euo pipefail
cd "$(dirname "$0")"
J=app/src/main/java/app/ecouteurs/batterie; R=app/src/main/res/drawable-nodpi; A=app/src/main/assets
rm -rf build/preview; mkdir -p build/preview
javac -encoding UTF-8 -d build/preview $J/{Pen,Pods,Words,State,Face,Look}.java tools/app/ecouteurs/batterie/Apercu.java
java -Djava.awt.headless=true -cp build/preview app.ecouteurs.batterie.Apercu $A/rubik-regular.ttf $A/rubik-medium.ttf $R docs/screenshots build/preview/languages.png
