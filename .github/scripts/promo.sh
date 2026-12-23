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
for k in v1_show_trip v1_show_date v1_show_temp v1_show_compass; do go "pref:$k=false" 1; done
go nx-noche 6; sleep 70; shot r-libre; adb shell input tap 1000 700; sleep 2
go nav-ir:39.9860,-0.0377,Castellon 25; shot r-ruta0; sleep 70; shot r-ruta
adb logcat -d | grep -i "nav\|LHTrack" | tail -5 > "$OUT/log.txt"
