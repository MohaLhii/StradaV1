#!/bin/bash
# LAHLAHI’s Track: capturas del rediseño con el mapa descargado. Uso: nx_capturas.sh APK CARPETA
APK=$1; OUT=$2; PKG=com.lhtrack.app.debug; ACT=$PKG/com.stradaos.launcher.Main; mkdir -p "$OUT"
adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 3; done
sleep 8; adb shell input keyevent 82
adb shell wm size 1024x600; adb shell wm density 160; adb shell settings put system time_12_24 24; sleep 4
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
go() { adb shell am start -n $ACT --es prueba "$1" >/dev/null; sleep "${2:-5}"; }
pos() { for k in 1 2 3; do adb emu geo fix "$1" "$2" >/dev/null 2>&1; sleep 1; done; }
# la app anterior guarda una copia y la nueva, recién instalada, recupera casa y viajes sola
if [ -f anterior/LHs-Track-simulador.apk ]; then
  VIEJA=com.stradaos.launcher.debug; adb install -r -g anterior/LHs-Track-simulador.apk; for x in saltar nx-viajes copia-prueba; do adb shell am start -n $VIEJA/com.stradaos.launcher.Main --es prueba $x >/dev/null; sleep 9; done
  adb shell 'find /sdcard -name "StradaOS-backup*"' > "$OUT/copia.txt" 2>&1
  adb install -r -g "$APK"; adb shell am start -n $ACT >/dev/null; sleep 9; shot 00-datos-recuperados; sleep 5; shot 00b-quitar-anterior; adb logcat -d | grep LHTrack | tail -5 >> "$OUT/copia.txt"; adb uninstall $VIEJA; adb shell am force-stop $PKG
fi
adb install -r -g "$APK"
adb shell settings put secure location_mode 3; adb shell settings put secure location_providers_allowed +gps
adb push spain.map /sdcard/Download/spain.map 2>&1 | tail -1
adb shell mkdir -p /sdcard/Music/Rock_Golf /sdcard/Music/Viaje_largo
for f in Pista*.mp3; do adb push "$f" "/sdcard/Music/Rock_Golf/" >/dev/null; done; adb push "Pista 1.mp3" /sdcard/Music/Viaje_largo/ >/dev/null
pos -0.0400 39.9860
go saltar 12; go idioma:es 5; go unidad:kmh 3; go mapa-archivo:/sdcard/Download/spain.map 10; go nx-dia 3
# arranque en frío: animación grabada
adb shell am force-stop $PKG
adb shell screenrecord --time-limit 12 --bit-rate 8000000 /sdcard/arranque.mp4 & sleep 1.5
adb shell am start -n $ACT >/dev/null; wait; adb pull /sdcard/arranque.mp4 "$OUT/arranque.mp4" >/dev/null
pos -0.0400 39.9860; sleep 4; shot 01-dia
go musica-demo 5; shot 02-dia-musica
go nx-noche 5; shot 03-noche
go limite-demo:120:134 5; shot 04-velocidad; go limite-demo:0:0 2
go nx-viajes 4; shot 05-viaje-fin; go nx-cerrar 2
go nx-temp:8 2; shot 03b-frio; go nx-recorrido 5; shot 50-viaje-recorrido; go nx-lista 4; shot 51-lista; adb shell input swipe 300 480 300 250 300; sleep 2; shot 51b-lista-abajo; adb shell input tap 848 531; sleep 3; shot 52-precio; go nx-cerrar 2
go limite-demo:90:62 3; go nx-reposo 4; shot 53-reposo-noche; adb shell input tap 500 300; sleep 2; go limite-demo:0:0 1
go nx-casa 4; shot 54-casa; go nx-paso:2 5; shot 55-casa-mapa; adb shell input swipe 500 250 560 200 400; sleep 3; shot 55b-casa-movida; adb shell input tap 626 534; sleep 4; shot 56-casa-guardada; go nx-paso:9 3; shot 56b-despues
adb shell screenrecord --time-limit 8 --bit-rate 8000000 /sdcard/intro.mp4 & sleep 1; go nx-intro 1; wait; adb pull /sdcard/intro.mp4 "$OUT/intro.mp4" >/dev/null
go nx-surtidor 4; shot 06-surtidor; go nx-cerrar 2
go musica-elegir 6; shot 07-musica; go nx-cerrar 2
for n in 0 2 3 5 6 7 8; do go ajustes:$n 3; shot 60-ajustes-$n; done; adb shell input keyevent 4; sleep 1; go ajustes:4 4; shot 08-ajustes; adb shell input keyevent 4; sleep 2
adb shell input tap 876 555; sleep 4; shot 09-apps; adb shell input keyevent 4; sleep 2; adb shell input swipe 740 450 740 450 900; sleep 3; shot 09b-ventana; adb shell input keyevent 4; sleep 2
go nx-dia 4; go nx-viajes 4; shot 10-viaje-dia; go nx-cerrar 2; go ajustes:1 4; shot 11-ajustes-dia; adb shell input keyevent 4; sleep 2
go nav-ir:39.9700,-0.0500,Burriana 14; shot 12-ruta; go nx-noche 4; shot 12b-ruta-noche; go nx-reposo 4; shot 12c-ruta-reposo; adb shell input tap 500 300; sleep 2; go nx-dia 4; go nav-salir 4; shot 13-tras-ruta
# coche simulado: el servicio contesta con el consumo a cero y los datos solo están en «Driving data», como en el Golf
( set -e; cd .github/coche; BT=$(ls -d $ANDROID_HOME/build-tools/* | sort -V | tail -1); AJ=$(ls -d $ANDROID_HOME/platforms/android-* | sort -V | tail -1)/android.jar
  mkdir -p c; javac -nowarn -source 8 -target 8 -cp $AJ -d c $(find src -name '*.java'); $BT/d8 --lib $AJ --min-api 21 --output . $(find c -name '*.class')
  $BT/aapt2 link -o x.apk -I $AJ --manifest AndroidManifest.xml; zip -q x.apk classes.dex; $BT/zipalign -f 4 x.apk y.apk
  keytool -genkeypair -keystore k.jks -storepass prueba -keypass prueba -alias a -keyalg RSA -dname CN=prueba >/dev/null 2>&1
  $BT/apksigner sign --ks k.jks --ks-pass pass:prueba --out coche.apk y.apk ) > "$OUT/coche.txt" 2>&1
adb install -r .github/coche/coche.apk >> "$OUT/coche.txt" 2>&1
adb shell am force-stop $PKG; go nx-dia 14; shot 15b-suena; go nx-caratula 3; shot 15a-caratula; go nx-caratula 1
adb shell screenrecord --time-limit 5 --bit-rate 8000000 /sdcard/noche.mp4 & sleep 1; go nx-noche 1; wait; adb pull /sdcard/noche.mp4 "$OUT/noche.mp4" >/dev/null; shot 15c-suena-noche; go nx-dia 4
adb shell input tap 784 555; sleep 3; shot 16-fin-aviso; adb shell input tap 639 420; sleep 9; shot 16b-activar; adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
adb shell settings put secure enabled_accessibility_services $PKG/com.stradaos.launcher.V1Read; adb shell settings put secure accessibility_enabled 1; sleep 4
adb shell input tap 784 555; sleep 2.2; shot 17-fin-leyendo; sleep 8; shot 18-fin-coche
adb shell input tap 679 550; sleep 3; shot 19-corregir; adb shell input keyevent 4; sleep 2; go nx-cerrar 3; shot 20-principal
adb shell input swipe 100 27 100 27 1200; sleep 3; sleep 3; shot 21-diagnostico; adb shell input keyevent 4; sleep 2
go nx-pieza:reloj 3; shot 23-pieza-reloj; go nx-pieza:limite 2; go limite-demo:80:60 3; shot 24-pieza-limite; go limite-demo:0:0 2; go nx-pieza:aceite 3; shot 25-pieza-aceite; go nx-pieza:velocidad 2
adb shell input swipe 130 560 130 560 1000; sleep 2; shot 26-elegir; adb shell input keyevent 4; sleep 2
go ajustes:4 4; shot 27-ajustes; adb shell input keyevent 4; sleep 2
adb shell dumpsys gfxinfo $PKG | sed -n 1,30p > "$OUT/fluidez.txt"
sleep 66; shot 14-reposo; adb shell input tap 500 300; sleep 2; shot 15-despierta
curl -s --retry 5 -A lhs-track-check https://overpass-api.de/api/interpreter --data-urlencode 'data=[out:json][timeout:60];way[highway][ref="CV-16"](39.4,-0.6,40.2,0.2);out tags geom;' -o cv16.json || true
if [ -n "$VOZ" ]; then
# voz, dictado y destinos: los paquetes copiados a Download, como si vinieran en un USB
adb shell am force-stop $PKG; go nx-dia 10; go nx-donde 4; shot 30-donde-sin
for z in voz destinos; do adb push LHs-Track-$z.zip /sdcard/Download/ | tail -1; go nx-paquetes 8; [ $z = voz ] && shot 31-instalando; for i in $(seq 1 40); do adb shell ls /sdcard/Download/StradaOS/.$z-nuevo /sdcard/Download/StradaOS/LHs-Track-$z.zip.part 2>/dev/null | grep -q . || break; sleep 4; done; adb shell rm -f /sdcard/Download/LHs-Track-$z.zip; sleep 4; done
adb shell ls -la /sdcard/Download/StradaOS /sdcard/Download/StradaOS/voz/* > "$OUT/paquetes.txt" 2>&1
go nx-cerrar 2; go nx-donde:mercadona 9; shot 32-mercadona
go nx-cerrar 2; go nx-donde:gasolinera 7; shot 33-gasolinera
adb push .github/coche/dictado.wav /sdcard/dictado.wav; go nx-cerrar 2; go nx-donde:/sdcard/dictado.wav 2; shot 34-oyendo; sleep 14; shot 35-dictado
adb shell input tap 600 125; sleep 14; shot 36-ruta; go nx-noche 5; shot 37-ruta-noche; go nx-voz:En_quinientos_metros,_toma_la_salida_hacia_la_CV-16 12
go nav-ir:40.0050,-0.0610,Autovia 14; shot 38-otra-ruta; go nav-salir 4
adb shell input tap 993 188; pos -0.0363790 39.9568184; sleep 8; shot 40-autovia-noche; go nx-dia 5; shot 41-autovia-dia
fi
if [ -n "$VOZ" ]; then
P=$(python3 - <<'P'
import json
d=json.load(open('cv16.json'))['elements']; m=[e for e in d if e['tags'].get('oneway')=='yes']; m.sort(key=lambda e:-len(e['geometry'])); g=m[0]['geometry']; g=g[len(g)//2]; print(g['lon'],g['lat'])
P
) && { echo "CV-16 $P"; pos $P; sleep 9; shot 43-cv16; adb shell input tap 993 188; adb shell input tap 993 188; sleep 6; shot 44-cv16-lejos; }
fi
 go nx-cerrar 1; go nx-casa 3; shot 45-casa; go nx-cerrar 2; go nx-aparcar 7; sleep 5; shot 46-aparcar; go nx-cerrar 2; go ajustes:4 5; adb shell input swipe 700 540 700 200 400; sleep 3; adb shell input swipe 700 540 700 200 400; sleep 3; shot 42-ajustes-voz
adb logcat -d | grep -E "LHTrack|destinos" | tail -40 > "$OUT/voz.txt"
adb logcat -d | grep -E "FATAL EXCEPTION" -A15 > "$OUT/errores.txt" || true
adb logcat -d | grep -iE "StradaOS|Guard" | tail -60 > "$OUT/registro.txt" || true
