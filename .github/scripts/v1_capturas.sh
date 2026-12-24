#!/bin/bash
# Prueba de humo en un emulador: instala la versión de prueba, abre cada pantalla, toma capturas y revisa
# que no haya cierres. Uso: smoke.sh API APK CARPETA
API=$1; APK=$2; OUT=$3
PKG=com.stradaos.launcher.debug
ACT=$PKG/com.stradaos.launcher.Main
mkdir -p "$OUT"
adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 3; done
sleep 10
adb shell input keyevent 82 || true

# Pantalla de carro: 1024x600, densidad 160
if [ "$API" -ge 18 ]; then adb shell wm size 1024x600; adb shell wm density 160
else adb shell am display-size 1024x600; adb shell am display-density 160; fi
sleep 5

shot() {
  # screencap en /data/local/tmp (en Android 4.4–5 la /sdcard del emulador es de solo lectura). Si sale en blanco
  # (pasa en emuladores de Android 4.1 con GPU por software), se usa la captura del propio emulador.
  rm -f /tmp/shot.png; rm -rf /tmp/emushot; mkdir -p /tmp/emushot
  adb shell screencap -p /data/local/tmp/s.png >/dev/null 2>&1 && adb pull /data/local/tmp/s.png /tmp/shot.png >/dev/null 2>&1
  if [ ! -s /tmp/shot.png ] || [ "$(stat -c %s /tmp/shot.png)" -lt 15000 ]; then
    adb emu screenrecord screenshot /tmp/emushot >/dev/null 2>&1; sleep 2
    f=$(ls -t /tmp/emushot/*.png 2>/dev/null | head -1)
    [ -n "$f" ] && cp "$f" /tmp/shot.png
  fi
  [ -s /tmp/shot.png ] && cp /tmp/shot.png "$OUT/$1.png"
}
go() {  # abre StradaOS con un valor de prueba y espera
  adb shell am start -n $ACT --es prueba "$1" >/dev/null
  sleep "${2:-6}"
}
back() { adb shell input keyevent 4; sleep 2; }

# ── LAHLAHI’s Track: capturas de la interfaz (1024x600, como la pantalla del Golf) ──
if [ "$API" -ge 23 ]; then adb install -r -g "$APK"; else adb install -r "$APK"; fi
adb shell pm grant $PKG android.permission.ACCESS_FINE_LOCATION >/dev/null 2>&1 || true
adb shell settings put secure location_mode 3 >/dev/null 2>&1 || true
pos() { adb emu geo fix "$1" "$2" >/dev/null 2>&1; }   # lon lat
for k in 1 2 3; do pos -0.2004 40.0663; sleep 1; done   # l'Alcora
adb shell am start -n $ACT --es prueba saltar >/dev/null; sleep 15
go idioma:es 8
go unidad:auto 4
for k in 1 2 3; do pos -0.2004 40.0663; sleep 1; done
go inicio 10;                          shot 01-inicio-dia
go ajustes:0 5;                        shot 02-ajustes
go ajustes:10 5;                       shot 03-acerca-de
back; go inicio 5
# navegación hacia Castellón, moviendo el coche por la CV-16
go "nav-ir:39.9864,-0.0513,Castellon" 25
lon=-0.2004; lat=40.0663
for k in $(seq 1 15); do lon=$(awk "BEGIN{print $lon + 0.0010}"); lat=$(awk "BEGIN{print $lat - 0.0005}"); pos $lon $lat; sleep 1.5; done
sleep 4;                               shot 04-navegando
adb shell cmd uimode night yes >/dev/null 2>&1 || true
sleep 8;                               shot 05-navegando-noche
go nav-salir 4
go inicio 6;                           shot 06-inicio-noche
# 2 min sin tocar: solo el mapa
sleep 128;                             shot 07-solo-mapa
adb shell cmd uimode night no >/dev/null 2>&1 || true
adb logcat -d | grep -E "FATAL EXCEPTION" -A15 > "$OUT/errores.txt" || true
adb logcat -d | grep -iE "StradaNav|Nav:" | tail -40 > "$OUT/nav.txt" || true
