#!/bin/bash
# LAHLAHI’s Track: biblioteca de voz (sherpa-onnx, Apache-2.0) para las arquitecturas pedidas. Uso: voz_libs.sh arm64-v8a armeabi-v7a
set -e
V=2.0.4; A=/tmp/sherpa-$V.aar
[ -s $A ] || curl -sSfL -o $A https://github.com/k2-fsa/sherpa-onnx/releases/download/v$V/sherpa-onnx-static-link-onnxruntime-$V.aar
rm -rf /tmp/sherpa app/src/main/jniLibs; mkdir -p /tmp/sherpa app/libs app/src/main/jniLibs; unzip -qo $A -d /tmp/sherpa
cp /tmp/sherpa/classes.jar app/libs/sherpa.jar
for a in "$@"; do cp -r /tmp/sherpa/jni/$a app/src/main/jniLibs/; done
