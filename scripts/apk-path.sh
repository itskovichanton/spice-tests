#!/bin/bash
# Prints the paths of the debug APKs.
set -euo pipefail
. "$(dirname "${BASH_SOURCE[0]}")/sdk.sh"
DIR=$ROOT/freeaSPICE-app/build/outputs/apk/debug

show() {
    local apk=$DIR/freeaSPICE-app-$1-debug.apk
    [ -f "$apk" ] || die "No $apk: run make build-app"
    echo "  $2 $apk"
    if grep -qi microsoft /proc/version 2>/dev/null && command -v wslpath >/dev/null; then
        echo "                        $(wslpath -w "$apk")"
    fi
}
echo "APK:"
show universal   "any device           "
show arm64-v8a   "phone, Mac emulator  "
show x86_64      "PC emulator          "
