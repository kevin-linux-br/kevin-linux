#!/bin/bash
# Kevin Linux - build manual sem Gradle: Capacitor 7.6.11 oficial +
# AndroidX/Cordova oficiais, javac + d8 + aapt2 + zipalign + apksigner,
# pouca memoria. Antes de compilar, rode ./fetch-deps.sh e
# ./fetch-native.sh para baixar bibliotecas e binarios nativos.
#
# Variaveis (todas opcionais):
#   JAVA_HOME            JDK 17+ (padrao: o java do sistema)
#   ANDROID_SDK_ROOT     Android SDK (ou ANDROID_HOME)
#   KEYSTORE             chave de assinatura
#   KEY_ALIAS            alias da chave (padrao: debug)
#   KEYSTORE_PASSWORD    senha da chave (padrao: android, chave de debug)
#   KEY_PASSWORD         senha do alias (padrao: igual a da chave)
# Sem KEYSTORE, usa ~/.android/debug.keystore (gerada se nao existir):
# boa para testar, nao para distribuir.
set -e
cd "$(dirname "$0")"

# Ambiente de desenvolvimento original, se existir nesta maquina.
if [ -z "$JAVA_HOME" ] && [ -d ~/workspace/tools/jdk-21.0.13.1+2 ]; then
  JAVA_HOME=~/workspace/tools/jdk-21.0.13.1+2
fi
if [ -n "$JAVA_HOME" ]; then
  export JAVA_HOME
  export PATH="$JAVA_HOME/bin:$PATH"
fi
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -z "$SDK" ] && [ -d ~/workspace/tools/android-sdk ]; then
  SDK=~/workspace/tools/android-sdk
fi
if [ -z "$SDK" ]; then
  echo "ERRO: defina ANDROID_SDK_ROOT (ou ANDROID_HOME) para o Android SDK." >&2
  exit 1
fi
BT="$SDK/build-tools/35.0.0"
AJAR="$SDK/platforms/android-35/android.jar"
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:--Xmx512m}"

KEYSTORE="${KEYSTORE:-}"
if [ -z "$KEYSTORE" ] && [ -f ~/workspace/kevin-apk/debug.keystore ]; then
  KEYSTORE=~/workspace/kevin-apk/debug.keystore
fi
if [ -z "$KEYSTORE" ]; then
  KEYSTORE="$HOME/.android/debug.keystore"
  if [ ! -f "$KEYSTORE" ]; then
    mkdir -p "$HOME/.android"
    keytool -genkeypair -v -keystore "$KEYSTORE" -storepass android \
      -keypass android -alias debug -keyalg RSA -keysize 2048 \
      -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
  fi
fi
KEY_ALIAS="${KEY_ALIAS:-debug}"
KEYSTORE_PASSWORD="${KEYSTORE_PASSWORD:-android}"
KEY_PASSWORD="${KEY_PASSWORD:-$KEYSTORE_PASSWORD}"

rm -rf out && mkdir -p out/classes out/gen out/aar out/jars

EXTRA_PKGS="com.getcapacitor.android"
RES_ZIPS=""
for f in vendor/deps/*.aar; do
  n=$(basename "$f" .aar)
  mkdir -p "out/aar/$n"
  unzip -oq "$f" -d "out/aar/$n"
  [ -f "out/aar/$n/classes.jar" ] && cp "out/aar/$n/classes.jar" "out/jars/$n.jar"
  for j in out/aar/$n/libs/*.jar; do
    [ -f "$j" ] && cp "$j" "out/jars/$n-$(basename "$j")"
  done
  pkg=$(grep -o 'package="[^"]*"' "out/aar/$n/AndroidManifest.xml" | head -1 | cut -d'"' -f2)
  [ -n "$pkg" ] && EXTRA_PKGS="$EXTRA_PKGS:$pkg"
  if [ -d "out/aar/$n/res" ]; then
    $BT/aapt2 compile --dir "out/aar/$n/res" -o "out/res-$n.zip"
    RES_ZIPS="$RES_ZIPS out/res-$n.zip"
  fi
done
cp vendor/deps/*.jar out/jars/

$BT/aapt2 compile --dir res -o out/res-app.zip
$BT/aapt2 compile --dir vendor/capacitor/src/main/res -o out/res-capacitor.zip

$BT/aapt2 link -o out/unsigned.apk -I $AJAR \
  --manifest AndroidManifest.xml \
  -A assets \
  --java out/gen \
  --extra-packages "$EXTRA_PKGS" \
  --auto-add-overlay \
  --min-sdk-version 23 --target-sdk-version 35 \
  --version-code 8 --version-name 8.0 \
  out/res-app.zip out/res-capacitor.zip $RES_ZIPS

CP=$AJAR:$(ls out/jars/*.jar | tr '\n' ':')
find vendor/capacitor/src/main/java src out/gen -name '*.java' > out/sources.txt
javac -source 17 -target 17 -nowarn -cp "$CP" -d out/classes @out/sources.txt

DEX_JARS=$(ls out/jars/*.jar | grep -v -E 'kotlin-stdlib-(jdk7|jdk8|common)-')
$BT/d8 --lib $AJAR --min-api 23 --output out \
  $(find out/classes -name '*.class') $DEX_JARS

cd out && zip -q unsigned.apk classes*.dex && cd ..
zip -q out/unsigned.apk lib/arm64-v8a/*.so
$BT/zipalign -f -p 4 out/unsigned.apk out/aligned.apk
$BT/apksigner sign --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" --ks-pass "pass:$KEYSTORE_PASSWORD" \
  --key-pass "pass:$KEY_PASSWORD" \
  --out kevin-linux.apk out/aligned.apk
$BT/apksigner verify --verbose kevin-linux.apk
$BT/aapt2 dump badging kevin-linux.apk | head -5
$BT/aapt2 dump permissions kevin-linux.apk
ls -lh kevin-linux.apk
