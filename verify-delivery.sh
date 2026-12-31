#!/usr/bin/env bash
set -euo pipefail

project_dir=$(cd -- "$(dirname -- "$0")" && pwd)
version=$(sed -n "s/.*versionName '\([^']*\)'.*/\1/p" "$project_dir/app/build.gradle")
output_dir="$project_dir/outputs/museful-$version"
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
    :app:assembleDebugAndroidTest \
    :app:lintDebug \
    :app:lintRelease \
    --console=plain

for apk in "$output_dir/Museful-$version.apk" "$output_dir/Museful-device-checks.apk"; do
    apksigner verify --verbose "$apk" >/dev/null
    zipalign -c -P 16 4 "$apk"
done

# El APK entregado tiene que ser de esta versión, no uno anterior con el nombre cambiado.
badging=$(aapt dump badging "$output_dir/Museful-$version.apk")
grep -m1 "versionName='$version'" <<<"$badging"
printf '%s\n' 'PASS: checksums, host tests, Gradle, lint, APK signatures and alignment'
