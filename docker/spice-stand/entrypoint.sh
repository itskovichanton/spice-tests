#!/bin/sh
set -eu
: "${SPICE_PASSWORD:?}" "${SCREEN:=1280x800}" "${CERT_SAN:=DNS:localhost,IP:127.0.0.1}"

# The certificates live in a volume, so the CA stays the same when the container is recreated.
if [ ! -s /certs/server.pem ]; then
    cd /certs
    openssl req -x509 -newkey rsa:2048 -nodes -days 825 -subj "/CN=SPICE stand CA" \
        -addext "keyUsage=critical,keyCertSign,cRLSign" -keyout ca-key.pem -out ca.pem 2>/dev/null
    openssl req -newkey rsa:2048 -nodes -subj "/CN=spice-stand" -keyout server-key.pem -out server.csr 2>/dev/null
    printf 'subjectAltName=%s\nextendedKeyUsage=serverAuth\n' "$CERT_SAN" > server.ext
    openssl x509 -req -in server.csr -CA ca.pem -CAkey ca-key.pem -CAcreateserial -days 825 \
        -extfile server.ext -out server.tmp 2>/dev/null
    mv server.tmp server.pem
    cd "$HOME"
fi

export DISPLAY=:0
rm -f /tmp/.X0-lock /tmp/.X11-unix/X0
Xvfb :0 -screen 0 "${SCREEN}x24" -nolisten tcp &
for _ in $(seq 50); do xdpyinfo >/dev/null 2>&1 && break; sleep 0.1; done

openbox &
sleep 1
xsetroot -solid '#2b5876'
tint2 >/dev/null 2>&1 &
xterm -fa 'DejaVu Sans Mono' -fs 14 -geometry 80x20+120+100 -title 'SPICE stand' &

mkdir -p "$HOME/.config/x11spice"
(umask 077; printf '%s\n' "$SPICE_PASSWORD" > "$HOME/.config/x11spice/password"
cat > "$HOME/.config/x11spice/x11spice.conf" <<CONF
[spice]
listen=0.0.0.0:5901
password-file=$HOME/.config/x11spice/password
allow-control=true
hide=true
[ssl]
enabled=true
ca-cert-file=/certs/ca.pem
certs-file=/certs/server.pem
private-key-file=/certs/server-key.pem
CONF
)
exec x11spice
