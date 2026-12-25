#!/bin/bash
# SPICE test stand: a TLS SPICE server in Docker plus the free aSPICE app in an Android emulator.
#   ./stand.sh up                   start the server
#   ./stand.sh link    [ca|insecure]  print the rbi:// link (ca: verify the certificate, the default)
#   ./stand.sh connect [ca|insecure]  open that link in the running emulator, installing the app if missing
#   ./stand.sh install              (re)install the app from the last debug build
#   ./stand.sh down                 stop the server; the certificates are kept
set -euo pipefail
cd "$(dirname "$0")"

PKG=com.iiordanov.freeaSPICE
APKS=../../freeaSPICE-app/build/outputs/apk/debug
ADB=${ADB:-${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb}
export SPICE_PASSWORD=${SPICE_PASSWORD:-stand-test}
export SPICE_TLS_PORT=${SPICE_TLS_PORT:-5901}

encode() {
    tr -d '\n' | sed "s/%/%25/g; s/&/%26/g; s/#/%23/g; s/+/%2B/g; s/ /%20/g; s,/,%2F,g; s/=/%3D/g; s/?/%3F/g; s/'/%27/g"
}

link() {
    local tail
    case "${1:-ca}" in
        ca) tail="insecure=0&ca=$(docker compose exec -T spice cat /certs/ca.pem | encode)" ;;
        insecure) tail="insecure=1" ;;
        *) echo "Expected ca or insecure, got: $1" >&2; exit 2 ;;
    esac
    echo "rbi://open?type=spice&server=10.0.2.2&tls-port=$SPICE_TLS_PORT&password=$(printf %s "$SPICE_PASSWORD" | encode)&title=SPICE%20stand&$tail"
}

install_app() {
    local abi apk
    abi=$("$ADB" -e shell getprop ro.product.cpu.abi | tr -d '\r')
    apk=$APKS/freeaSPICE-app-$abi-debug.apk
    [ -f "$apk" ] || { echo "No $abi APK in $APKS: build freeaSPICE-app first" >&2; exit 1; }
    echo "Installing $(basename "$apk")"
    "$ADB" -e install -r "$apk"
}

case "${1:-}" in
    up) docker compose up -d --build --wait ;;
    down) docker compose down ;;
    link) link "${2:-ca}" ;;
    install) install_app ;;
    connect)
        url=$(link "${2:-ca}")
        "$ADB" -e shell pm path "$PKG" >/dev/null 2>&1 || install_app
        "$ADB" -e shell "am start -W -a android.intent.action.VIEW -p $PKG -d '$url'"
        ;;
    *) sed -n '2,7s/^# \{0,1\}//p' "$0"; exit 2 ;;
esac
