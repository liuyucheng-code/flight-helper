#!/bin/bash
# 航班助手 · 手工构建脚本（aapt2 + javac + d8 + zipalign + apksigner）
set -e

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

JDK="$ROOT/sdk/jdk-17.0.2"
BT="sdk/build-tools/34.0.0"
AJAR="sdk/platforms/android-35/android.jar"
KS="keys/flightlog.jks"
KS_ALIAS="${FLIGHTLOG_KS_ALIAS:-flightlog}"
KS_PASS="${FLIGHTLOG_KS_PASS:-flightlog2026}"

export JAVA_HOME="$(cygpath -w "$JDK")"
export PATH="$JDK/bin:$ROOT/$BT:$PATH"

echo "[1/7] 清理"
rm -rf build/gen build/classes build/dex build/base.apk build/aligned.apk build/res.zip
mkdir -p build/gen build/classes build/dex keys

echo "[2/7] 编译资源"
$BT/aapt2.exe compile --dir app/res -o build/res.zip

echo "[3/7] 链接资源 + 生成 R.java"
$BT/aapt2.exe link -o build/base.apk -I "$AJAR" \
  --manifest app/AndroidManifest.xml -R build/res.zip \
  --java build/gen --auto-add-overlay \
  --min-sdk-version 26 --target-sdk-version 34

echo "[4/7] 编译 Java"
javac -encoding UTF-8 -source 1.8 -target 1.8 \
  -bootclasspath "$AJAR" -cp "$AJAR" -d build/classes \
  $(find app/src build/gen -name "*.java")

echo "[5/7] dex"
$BT/d8.bat --lib "$AJAR" --min-api 26 --output build/dex \
  $(find build/classes -name "*.class")

echo "[6/7] 打包 + 对齐"
(cd build && jar uf base.apk -C dex classes.dex)
$BT/zipalign.exe -f -p 4 build/base.apk build/aligned.apk

echo "[7/7] 签名"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -alias "$KS_ALIAS" \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=FlightLog, O=Laoxu, C=CN" \
    -keyalg RSA -keysize 2048 -validity 10950
fi
$BT/apksigner.bat sign --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --v2-signing-enabled true --v3-signing-enabled true \
  --out build/app-release.apk build/aligned.apk

echo "构建完成：build/app-release.apk"
ls -la build/app-release.apk
