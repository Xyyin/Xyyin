#!/usr/bin/env bash
# 永夜安卓版 —— 无 Gradle 的极简打包脚本（aapt2 + javac + d8 + zipalign + apksigner）
set -euo pipefail

cd "$(dirname "$0")"

export JAVA_HOME="${JAVA_HOME:-/root/.local/share/mise/installs/java/17}"
export PATH="$JAVA_HOME/bin:$PATH"

SDK="${ANDROID_SDK_ROOT:-/root/android-sdk}"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
OUT_DIR="build"

rm -rf "$OUT_DIR/classes" "$OUT_DIR/dex" "$OUT_DIR/base.apk" "$OUT_DIR/aligned.apk" "$OUT_DIR/res.zip"
mkdir -p "$OUT_DIR/classes" "$OUT_DIR/dex"

echo "==> 编译资源"
"$BT/aapt2" compile --dir res -o "$OUT_DIR/res.zip"

echo "==> 链接资源与 assets"
"$BT/aapt2" link \
  -o "$OUT_DIR/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  -R "$OUT_DIR/res.zip" \
  -A assets \
  --min-sdk-version 23 \
  --target-sdk-version 34 \
  --version-code 1 \
  --version-name 1.0.0 \
  --auto-add-overlay

echo "==> 编译 Java"
find src -name '*.java' > "$OUT_DIR/sources.txt"
javac -encoding UTF-8 -source 11 -target 11 -classpath "$ANDROID_JAR" \
  -d "$OUT_DIR/classes" @"$OUT_DIR/sources.txt"

echo "==> 生成 dex"
find "$OUT_DIR/classes" -name '*.class' > "$OUT_DIR/classes.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 23 --release \
  --output "$OUT_DIR/dex" @"$OUT_DIR/classes.txt"

echo "==> 合并 dex 到 APK"
( cd "$OUT_DIR/dex" && zip -q -X ../base.apk classes.dex )

echo "==> 对齐"
"$BT/zipalign" -f -p 4 "$OUT_DIR/base.apk" "$OUT_DIR/aligned.apk"

echo "==> 签名"
if [ ! -f "$OUT_DIR/yongye.jks" ]; then
  keytool -genkeypair -v \
    -keystore "$OUT_DIR/yongye.jks" \
    -alias yongye \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass yongye123 -keypass yongye123 \
    -dname "CN=Yongye, OU=App, O=Yongye, L=CN, ST=CN, C=CN" >/dev/null 2>&1
fi

"$BT/apksigner" sign \
  --ks "$OUT_DIR/yongye.jks" \
  --ks-key-alias yongye \
  --ks-pass pass:yongye123 \
  --key-pass pass:yongye123 \
  --out yongye.apk \
  "$OUT_DIR/aligned.apk"

"$BT/apksigner" verify --print-certs yongye.apk | head -5

echo "==> 完成: $(pwd)/yongye.apk"
ls -lh yongye.apk
