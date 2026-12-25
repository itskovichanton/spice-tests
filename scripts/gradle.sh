#!/bin/bash
# Runs Gradle after making sure that JDK 21, the Android SDK and the native libraries are there.
# Whatever is missing is downloaded; nothing is installed system-wide.
set -euo pipefail
. "$(dirname "${BASH_SOURCE[0]}")/sdk.sh"

JDK_VERSION=21.0.13.1+2
SDK_TOOLS=17093898
SDK_PACKAGES="platform-tools platforms;android-36 build-tools;36.0.0"

for cmd in curl tar gzip; do
    command -v $cmd >/dev/null || die "$cmd is not installed, see README.md"
done

case "$(uname -s)-$(uname -m)" in
    Linux-x86_64)
        JDK_OS=x64_linux JDK_SHA=bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e
        SDK_OS=linux SDK_SHA=004febf4fc1c08a429c3a8bb9811ce5b48c69652 ;;
    Darwin-x86_64)
        JDK_OS=x64_mac JDK_SHA=1b5eff1741bb83d32e2e19aade71452bb42e40f047c01d3e178d438304c9a26d
        SDK_OS=mac_x86_64 SDK_SHA=cb496b3939f2e07eb999cf766d5201641c485d2f ;;
    Darwin-arm64)
        JDK_OS=aarch64_mac JDK_SHA=48067f2b7c958ed104a9d8a5749be7d25220b0a356b4d2d1bcfaab3e16ad0b14
        SDK_OS=mac_arm64 SDK_SHA=5b48dd166df0f8c1fd468a2420f1b763df069a9c ;;
    Linux-*) die "Google publishes the Android build tools for Linux only for x86_64" ;;
    *) die "Unsupported system: $(uname -sm). On Windows run this in WSL, see README.md" ;;
esac

# download <url> <file> <sha algorithm> <checksum>
download() {
    echo "Downloading $(basename "$2")"
    mkdir -p "$(dirname "$2")"
    curl -fL --retry 3 --progress-bar "$1" -o "$2.part"
    local sum
    if command -v sha256sum >/dev/null; then sum=$("sha$3sum" "$2.part"); else sum=$(shasum -a "$3" "$2.part"); fi
    [ "${sum%% *}" = "$4" ] || { rm -f "$2.part"; die "Wrong checksum of $1"; }
    mv "$2.part" "$2"
}

java_ok() {
    local major
    [ -x "$1/bin/javac" ] || return 1
    major=$("$1/bin/javac" -version 2>&1 | sed -n 's/^javac \([0-9]*\).*/\1/p')
    [ "${major:-0}" -ge 21 ] && [ "$major" -le 25 ]
}

setup_java() {
    local dir home
    for dir in "${JAVA_HOME:-}" "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
            /usr/lib/jvm/java-21-openjdk-amd64 /usr/lib/jvm/java-21-openjdk "$TOOLS/jdk"; do
        if [ -n "$dir" ] && java_ok "$dir"; then export JAVA_HOME=$dir; return; fi
    done
    download "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-${JDK_VERSION/+/%2B}/OpenJDK21U-jdk_${JDK_OS}_hotspot_${JDK_VERSION/+/_}.tar.gz" \
        "$TOOLS/jdk.tar.gz" 256 $JDK_SHA
    rm -rf "$TOOLS/jdk" "$TOOLS/jdk.tmp"
    mkdir "$TOOLS/jdk.tmp"
    tar xzf "$TOOLS/jdk.tar.gz" -C "$TOOLS/jdk.tmp"
    home=$(echo "$TOOLS/jdk.tmp"/*)
    [ "${JDK_OS#*_}" != mac ] || home=$home/Contents/Home
    mv "$home" "$TOOLS/jdk"
    rm -rf "$TOOLS/jdk.tmp" "$TOOLS/jdk.tar.gz"
    export JAVA_HOME=$TOOLS/jdk
}

setup_sdk() {
    local package missing="" manager
    ANDROID_HOME=$(find_sdk)
    export ANDROID_HOME
    unset ANDROID_SDK_ROOT
    for package in $SDK_PACKAGES; do
        [ -f "$ANDROID_HOME/${package//;//}/package.xml" ] || missing="$missing $package"
    done
    [ -n "$missing" ] || return 0

    manager=$TOOLS/cmdline-tools/bin/sdkmanager
    if [ ! -f "$manager" ]; then
        download "https://dl.google.com/android/repository/commandlinetools-$SDK_OS-${SDK_TOOLS}_latest.zip" \
            "$TOOLS/cmdline-tools.zip" 1 $SDK_SHA
        (cd "$TOOLS" && "$JAVA_HOME/bin/jar" xf cmdline-tools.zip && rm cmdline-tools.zip)
        chmod +x "$TOOLS"/cmdline-tools/bin/*
    fi
    mkdir -p "$ANDROID_HOME"
    if [ ! -f "$ANDROID_HOME/licenses/android-sdk-license" ]; then
        if [ "${ACCEPT_ANDROID_LICENSES:-}" = yes ]; then
            (yes || true) | "$manager" --sdk_root="$ANDROID_HOME" --licenses >/dev/null
        elif [ -t 0 ]; then
            echo "Google asks to accept the Android SDK licenses."
            "$manager" --sdk_root="$ANDROID_HOME" --licenses
        fi
        [ -f "$ANDROID_HOME/licenses/android-sdk-license" ] ||
            die "The Android SDK licenses are not accepted. Run make in a terminal, or with ACCEPT_ANDROID_LICENSES=yes if you accept them"
    fi
    echo "Installing the Android SDK packages:$missing"
    # shellcheck disable=SC2086
    "$manager" --sdk_root="$ANDROID_HOME" $missing </dev/null
}

setup_libs() {
    local abi
    for abi in armeabi-v7a arm64-v8a x86 x86_64; do
        [ -f "$ROOT/remoteClientLib/src/main/jniLibs/$abi/libspice.so" ] || { "$ROOT/download-prebuilt-dependencies.sh"; return; }
    done
}

setup_java
setup_sdk
setup_libs
echo "JDK: $JAVA_HOME"
echo "Android SDK: $ANDROID_HOME"
cd "$ROOT"
exec ./gradlew "$@"
