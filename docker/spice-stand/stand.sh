#!/bin/bash
# SPICE test stand: a TLS SPICE server in Docker plus the free aSPICE app in an Android emulator.
#   ./stand.sh up                   build and start the server
#   ./stand.sh link    [ca|insecure]  print the rbi:// link (ca: verify the certificate, the default)
#   ./stand.sh connect [ca|insecure]  open that link in the running emulator, installing the app if missing
#   ./stand.sh install              (re)install the app from the last debug build
#   ./stand.sh down                 stop the server; the certificates are kept
#   ./stand.sh check                check that Docker works
set -euo pipefail
cd "$(dirname "$0")"
. ../../scripts/sdk.sh

PKG=com.iiordanov.freeaSPICE
APKS=$ROOT/freeaSPICE-app/build/outputs/apk/debug
ADB=${ADB:-$(find_sdk)/platform-tools/adb}
NAME=spice-stand
PASSWORD=${SPICE_PASSWORD:-stand-test}
PORT=${SPICE_TLS_PORT:-5901}

encode() {
    tr -d '\n' | sed "s/%/%25/g; s/&/%26/g; s/#/%23/g; s/+/%2B/g; s/ /%20/g; s,/,%2F,g; s/=/%3D/g; s/?/%3F/g; s/'/%27/g"
}

link() {
    local tail ca
    case "${1:-ca}" in
        ca)
            ca=$(docker exec "$NAME" cat /certs/ca.pem | encode) || die "The stand is not running: run make build-stand"
            tail="insecure=0&ca=$ca" ;;
        insecure) tail="insecure=1" ;;
        *) echo "Expected ca or insecure, got: $1" >&2; exit 2 ;;
    esac
    echo "rbi://open?type=spice&server=10.0.2.2&tls-port=$PORT&password=$(printf %s "$PASSWORD" | encode)&title=SPICE%20stand&$tail"
}

install_app() {
    local abi apk
    abi=$("$ADB" -e shell getprop ro.product.cpu.abi | tr -d '\r')
    apk=$APKS/freeaSPICE-app-$abi-debug.apk
    [ -f "$apk" ] || die "No $abi APK in $APKS: run make build-app"
    echo "Installing $(basename "$apk")"
    "$ADB" -e install -r "$apk"
}

check() {
    command -v docker >/dev/null || die "Docker is not installed, see README.md"
    docker info >/dev/null 2>&1 || {
        docker info 2>&1 | tail -3 >&2
        die "Docker does not answer: start it, or add yourself to the docker group, see README.md"
    }
}

up() {
    check
    docker build -t "$NAME" .
    docker rm -f "$NAME" >/dev/null 2>&1 || true
    # 10.0.2.2 is this computer as seen from the Android emulator.
    docker run -d --name "$NAME" -m 512m -p "127.0.0.1:$PORT:5901" -v spice-stand_certs:/certs \
        -e SPICE_PASSWORD="$PASSWORD" -e SCREEN="${SCREEN:-1280x800}" \
        -e CERT_SAN=IP:10.0.2.2,IP:127.0.0.1,DNS:localhost "$NAME" >/dev/null
    for _ in $(seq 60); do
        if docker exec "$NAME" sh -c 'echo | openssl s_client -connect 127.0.0.1:5901 -CAfile /certs/ca.pem -verify_return_error' >/dev/null 2>&1; then
            cat <<EOF

The stand is running. Connection settings for the Android emulator:
  Connection type  SPICE
  SPICE server     10.0.2.2
  Port             (empty)
  TLS port         $PORT
  Password         $PASSWORD
  Do not verify the server certificate (insecure): on

EOF
            return
        fi
        sleep 1
    done
    docker logs --tail 20 "$NAME" >&2
    die "The SPICE server did not start"
}

case "${1:-}" in
    check) check ;;
    up) up ;;
    down) docker rm -f "$NAME" ;;
    link) link "${2:-ca}" ;;
    install) install_app ;;
    connect)
        url=$(link "${2:-ca}")
        "$ADB" -e shell pm path "$PKG" >/dev/null 2>&1 || install_app
        "$ADB" -e shell "am start -W -a android.intent.action.VIEW -p $PKG -d '$url'"
        ;;
    *) sed -n '2,8s/^# \{0,1\}//p' stand.sh; exit 2 ;;
esac
