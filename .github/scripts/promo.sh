#!/bin/bash
# Capturas a doble resolución para la imagen promocional. Uso: promo.sh APK CARPETA
APK=$1; OUT=$2; PKG=com.stradaos.launcher.debug; ACT=$PKG/com.stradaos.launcher.Main; mkdir -p "$OUT"
adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 3; done
sleep 8; adb shell input keyevent 82
adb shell wm size 2048x1200; adb shell wm density 320; adb shell settings put system time_12_24 24; sleep 4
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
go() { adb shell am start -n $ACT --es prueba "$1" >/dev/null; sleep "${2:-5}"; }
pos() { for k in 1 2 3; do adb emu geo fix "$1" "$2" >/dev/null 2>&1; sleep 1; done; }
adb install -r -g "$APK"
adb shell settings put secure location_mode 3; adb shell settings put secure location_providers_allowed +gps
adb push spain.map /sdcard/Download/spain.map 2>&1 | tail -1
pos -0.21180 40.07630
go saltar 12; go idioma:es 5; go unidad:kmh 3; go mapa-archivo:/sdcard/Download/spain.map 12; go demo-aceite 4; adb shell input keyevent 4; sleep 2; go nx-dia 3
# coche simulado: el servicio contesta con el consumo a cero y los datos solo están en «Driving data», como en el Golf
( set -e; cd .github/coche; BT=$(ls -d $ANDROID_HOME/build-tools/* | sort -V | tail -1); AJ=$(ls -d $ANDROID_HOME/platforms/android-* | sort -V | tail -1)/android.jar
  mkdir -p c; javac -nowarn -source 8 -target 8 -cp $AJ -d c $(find src -name '*.java'); $BT/d8 --lib $AJ --min-api 21 --output . $(find c -name '*.class')
  $BT/aapt2 link -o x.apk -I $AJ --manifest AndroidManifest.xml; zip -q x.apk classes.dex; $BT/zipalign -f 4 x.apk y.apk
  keytool -genkeypair -keystore k.jks -storepass prueba -keypass prueba -alias a -keyalg RSA -dname CN=prueba >/dev/null 2>&1
  $BT/apksigner sign --ks k.jks --ks-pass pass:prueba --out coche.apk y.apk ) > "$OUT/coche.txt" 2>&1
adb install -r .github/coche/coche.apk >> "$OUT/coche.txt" 2>&1
adb shell am force-stop $PKG; go nx-dia 16; pos -0.21180 40.07630; sleep 6; shot 1-dia
adb shell input tap 1986 376; sleep 8; shot 1-dia-lejos; adb shell input tap 1986 264; sleep 6
go nx-noche 7; shot 1-noche; adb shell input tap 1986 376; sleep 8; shot 1-noche-lejos
go nx-surtidor 5; shot 2-noche; go nx-cerrar 3; go nx-viajes 6; shot 3-noche; go nx-cerrar 3
go nx-dia 6; go nx-surtidor 5; shot 2-dia; go nx-cerrar 3; go nx-viajes 6; shot 3-dia
