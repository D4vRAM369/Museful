#!/usr/bin/env bash
set -euo pipefail

project_dir=$(cd -- "$(dirname -- "$0")" && pwd)
output_dir="$project_dir/outputs/museful-alpha"
sdk_dir="${ANDROID_HOME:-$HOME/Android/Sdk}"
tools_dir="$sdk_dir/build-tools/36.0.0"

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
export PATH="$JAVA_HOME/bin:$tools_dir:$PATH"

(
    cd "$output_dir"
    sha256sum --check SHA256SUMS
)

bash "$project_dir/test-host.sh"
python3 "$project_dir/tests/colors_check.py"
"$project_dir/gradlew" --offline \
    :app:assembleRelease \
    :app:assembleBasic \
    :app:assembleDebugAndroidTest \
    :app:lintDebug \
    :app:lintRelease \
    :app:lintBasic \
    --console=plain

for apk in "$output_dir/Museful-0.3.0-alpha.apk" "$output_dir/Museful-0.3.0-alpha-basic.apk" "$output_dir/Museful-device-checks.apk"; do
    apksigner verify --verbose "$apk" >/dev/null
    zipalign -c -P 16 4 "$apk"
done

# La variante basic no puede contener rastro del servicio de accesibilidad.
basic="$output_dir/Museful-0.3.0-alpha-basic.apk"
basic_manifest=$(aapt dump xmltree "$basic" AndroidManifest.xml)
[[ $basic_manifest == *HomeActivity* && $basic_manifest != *[Aa]ccessibility* && $basic_manifest != *ACCESSIBILITY* ]]
basic_classes=$(dexdump "$basic")
[[ $basic_classes == *museful/HomeActivity* && $basic_classes != *museful/MuseService* && $basic_classes != *android/accessibilityservice* ]]

aapt dump badging "$output_dir/Museful-0.3.0-alpha.apk" | head -n 1
printf '%s\n' 'PASS: checksums, host tests, Gradle, lint, APK signatures and alignment'
