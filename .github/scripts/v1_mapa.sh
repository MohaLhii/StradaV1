#!/bin/bash
# LAHLAHI’s Track: capturas del MAPA DESCARGADO (spain.map), como se ve en el Golf. Uso: v1_mapa.sh API APK CARPETA
API=$1; APK=$2; OUT=$3
PKG=com.stradaos.launcher.debug
ACT=$PKG/com.stradaos.launcher.Main
mkdir -p "$OUT"
adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 3; done
sleep 10
adb shell input keyevent 82 || true
adb shell wm size 1024x600; adb shell wm density 160
sleep 5
shot() { adb shell screencap -p /data/local/tmp/s.png >/dev/null 2>&1 && adb pull /data/local/tmp/s.png "$OUT/$1.png" >/dev/null 2>&1; }
go() { adb shell am start -n $ACT --es prueba "$1" >/dev/null; sleep "${2:-6}"; }
pos() { for k in 1 2 3; do adb emu geo fix "$1" "$2" >/dev/null 2>&1; sleep 1; done; }   # lon lat

adb install -r -g "$APK"
adb shell pm grant $PKG android.permission.ACCESS_FINE_LOCATION >/dev/null 2>&1 || true
adb shell pm grant $PKG android.permission.READ_EXTERNAL_STORAGE >/dev/null 2>&1 || true
adb shell appops set $PKG MANAGE_EXTERNAL_STORAGE allow >/dev/null 2>&1 || true
adb shell settings put secure location_mode 3 >/dev/null 2>&1 || true
adb shell df -h /data | tail -1
adb push spain.map /sdcard/Download/spain.map 2>&1 | tail -1
adb shell ls -la /sdcard/Download/ | tee "$OUT/archivos.txt"
pos -0.2004 40.0663
adb shell am start -n $ACT --es prueba saltar >/dev/null; sleep 15
go idioma:es 8
go unidad:auto 4
go mapa-archivo:/sdcard/Download/spain.map 12
go inicio 8
lugar() {   # nombre lon lat
  pos "$2" "$3"; go inicio 10; shot "$1"
  go explorar-zoom:-1 6; shot "$1-lejos"
  go explorar:0 3
}
go pantalla-info 8; shot 00-pantalla-info; adb shell input keyevent 4; sleep 2
go viaje-demo 6; shot 12-fin-viaje; adb shell input keyevent 4; sleep 2
lugar 01-alcora -0.2004 40.0663
lugar 02-castellon -0.0400 39.9860
lugar 03-vilareal -0.1006 39.9383
lugar 04-autovia-cv10 -0.0745 40.0470
adb shell cmd uimode night yes >/dev/null 2>&1 || true
sleep 6
lugar 05-castellon-noche -0.0400 39.9860
adb shell cmd uimode night no >/dev/null 2>&1 || true
# reproductor interno
if ls pista*.mp3 >/dev/null 2>&1; then
  adb shell mkdir -p "/sdcard/Music/Rock_Golf"
  for f in pista*.mp3; do adb push "$f" "/sdcard/Music/Rock_Golf/$f" >/dev/null; done
  pos -0.0400 39.9860
  go inicio 8;                 shot 08-reproductor-vacio
  go musica-demo 8; go inicio 6; shot 09-reproductor-sonando
  go musica-elegir 10;         shot 10-musica-carpetas
  adb shell input keyevent 4; sleep 2
  go ajustes:4 6;              shot 11-personalizar
  adb shell input keyevent 4; sleep 2
fi
adb logcat -d | grep -E "FATAL EXCEPTION" -A15 > "$OUT/errores.txt" || true
adb logcat -d | grep -iE "mapa-archivo|OfflineMap|LiveMap" | tail -40 > "$OUT/mapa.txt" || true
