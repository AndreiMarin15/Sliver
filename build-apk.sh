#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
bt="${ANDROID_BUILD_TOOLS:-${sdk:+$sdk/build-tools/35.0.1}}"
platform="${ANDROID_PLATFORM_JAR:-${sdk:+$sdk/platforms/android-35/android.jar}}"
ecj="${ECJ_JAR:-}"
if [[ ! -x "$bt/aapt2" || ! -f "$platform" || ! -f "$ecj" ]]; then
    echo "Set ANDROID_SDK_ROOT and ECJ_JAR. See README.md for the required tools." >&2
    exit 1
fi

out=build
mkdir -p "$out" "$out/signing"
work="$(mktemp -d "$out/work.XXXXXXXX")"
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/"{classes,dex,gen}
"$bt/aapt2" compile --dir app/src/main/res -o "$work/res.zip"
"$bt/aapt2" link -I "$platform" --java "$work/gen" --manifest app/src/main/AndroidManifest.xml -A app/src/main/assets -o "$work/base.apk" "$work/res.zip"
# Include all feature packages, preserving paths as individual arguments.
sources=()
while IFS= read -r -d '' source; do sources+=("$source"); done < <(find app/src/main/java -name '*.java' -print0)
java -jar "$ecj" -encoding UTF-8 -source 1.8 -target 1.8 -bootclasspath "$platform:$bt/core-lambda-stubs.jar" -d "$work/classes" "${sources[@]}" "$work/gen/me/arc/sliver/R.java"
(cd "$work/classes" && zip -q -r ../classes.jar .)
"$bt/d8" --min-api 26 --lib "$platform" --output "$work/dex" "$work/classes.jar"
(cd "$work/dex" && zip -q -0 ../base.apk classes*.dex)
"$bt/zipalign" -p -f 4 "$work/base.apk" "$work/aligned.apk"

# Local debug builds use a disposable key. For the private release, supply
# the existing key and matching alias/password file explicitly. Never commit
# the key or its credentials, and never sign a release with a generated debug key.
key="${SLIVER_SIGNING_KEY:-$out/signing/debug.p12}"
alias="${SLIVER_SIGNING_ALIAS:-androiddebugkey}"
if [[ -n "${SLIVER_SIGNING_KEY:-}" ]]; then
    test -f "$key"
    : "${SLIVER_SIGNING_PASSWORD_FILE:?Specify the existing private key password file}"
    test -f "$SLIVER_SIGNING_PASSWORD_FILE"
    password="file:$SLIVER_SIGNING_PASSWORD_FILE"
else
    password="pass:android"
    if [[ ! -f "$key" ]]; then
        (umask 077 && keytool -genkeypair -storetype PKCS12 -keystore "$key" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Sliver Local Debug' >/dev/null)
    fi
fi
"$bt/apksigner" sign --ks "$key" --ks-pass "$password" --key-pass "$password" --ks-key-alias "$alias" --out "$out/Sliver-6.46.apk" "$work/aligned.apk"
"$bt/apksigner" verify --verbose --print-certs "$out/Sliver-6.46.apk"
"$bt/zipalign" -c -p 4 "$out/Sliver-6.46.apk"
echo "Built $out/Sliver-6.46.apk"
