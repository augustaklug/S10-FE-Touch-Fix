#!/usr/bin/env bash
set -euo pipefail
: "${JAVA_HOME_17_X64:?JDK 17 is missing on runner}"
: "${ANDROID_HOME:?Android SDK is missing on runner}"
printf 'JAVA_HOME=%s\n' "$JAVA_HOME_17_X64" >> "$GITHUB_ENV"
printf '%s\n' "$JAVA_HOME_17_X64/bin" >> "$GITHUB_PATH"
export JAVA_HOME="$JAVA_HOME_17_X64"
export PATH="$JAVA_HOME/bin:$PATH"
sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
"$sdkmanager" 'platforms;android-35' 'build-tools;35.0.0'
cd "$RUNNER_TEMP"
curl --fail --location --silent --show-error --retry 3 https://services.gradle.org/distributions/gradle-8.9-bin.zip -o gradle-8.9-bin.zip
printf '%s  %s\n' d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab gradle-8.9-bin.zip | sha256sum --check
unzip -q gradle-8.9-bin.zip
printf '%s\n' "$RUNNER_TEMP/gradle-8.9/bin" >> "$GITHUB_PATH"
