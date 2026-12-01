#!/bin/bash
set -e

echo "[*] Searching for NDK compiler and android.jar..."
NDK_CLANG=$(find "$HOME/ndk" -name "aarch64-linux-android*-clang++" | sort -V | tail -n 1)
ANDROID_JAR=$(find "$PREFIX" -name "android.jar" | head -n 1)

if [ -z "$NDK_CLANG" ]; then
    echo "ERROR: clang++ not found in $HOME/ndk!"
    exit 1
fi

if [ -z "$ANDROID_JAR" ]; then
    echo "ERROR: android.jar not found in $PREFIX! Install 'aapt' package."
    exit 1
fi

echo "Using NDK: $NDK_CLANG"
echo "Using SDK: $ANDROID_JAR"

rm -rf build obj RE2_Native_Port.apk
mkdir -p build obj

echo "[1/5] Compiling Android resources..."
aapt package -f -m -J src -M AndroidManifest.xml -S res -I "$ANDROID_JAR"

echo "[2/5] Compiling Java sources..."
javac -d obj -classpath "$ANDROID_JAR" -sourcepath src src/com/vanfug/re2/*.java

echo "[3/5] Converting Java classes to DEX..."
dx --dex --output=build/classes.dex obj

echo "[4/5] Compiling C++ JNI Core (libre2port.so)..."
mkdir -p build/lib/arm64-v8a
"$NDK_CLANG" -shared -fPIC jni/re2_core.cpp -o build/lib/arm64-v8a/libre2port.so -llog

echo "[5/5] Packaging and signing APK..."
aapt package -f -M AndroidManifest.xml -S res -I "$ANDROID_JAR" -F build/app.unsigned.apk build
cd build
aapt add app.unsigned.apk lib/arm64-v8a/libre2port.so
cd ..

if [ ! -f debug.keystore ]; then
    keytool -genkey -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=VanFug,O=Android,C=US"
fi

apksigner sign --ks debug.keystore --ks-pass pass:android --out RE2_Native_Port.apk build/app.unsigned.apk
cp RE2_Native_Port.apk /sdcard/Download/
echo "=========================================="
echo "SUCCESS! APK saved to /sdcard/Download/RE2_Native_Port.apk"
echo "=========================================="
