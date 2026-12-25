# Sourced by the other scripts: where the tools live. Works with the bash 3.2 of macOS.
ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
# Shared by all clones, and outside the repository because WSL is slow on Windows drives.
TOOLS=${SPICE_DEMO_TOOLS:-$HOME/.cache/spice-demo}

die() { echo "ERROR: $*" >&2; exit 1; }

# Prints the Android SDK to use: the one Android Studio wrote to local.properties, the one from
# the environment, one in a standard place, or our own copy (which may not exist yet).
find_sdk() {
    local dir
    dir=$(sed -n 's/^sdk\.dir=//p' "$ROOT/local.properties" 2>/dev/null | tr -d '\r' || true)
    for dir in "$dir" "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Library/Android/sdk" "$HOME/Android/Sdk"; do
        if [ -n "$dir" ] && [ -d "$dir" ] && [ -w "$dir" ]; then echo "$dir"; return; fi
    done
    echo "$TOOLS/android-sdk"
}
