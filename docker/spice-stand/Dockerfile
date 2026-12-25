# A small X desktop served over SPICE with TLS, for testing the clients. Works on arm64 and amd64.
FROM debian:bookworm-slim AS build
RUN apt-get update && apt-get install -y --no-install-recommends \
        autoconf automake build-essential ca-certificates git pkg-config \
        libaudit-dev libglib2.0-dev libgtk-3-dev libpixman-1-dev libspice-protocol-dev \
        libspice-server-dev libxcb-damage0-dev libxcb-shm0-dev libxcb-util-dev \
        libxcb-xfixes0-dev libxcb-xkb-dev libxcb-xtest0-dev
ARG X11SPICE_COMMIT=33a9af7e326aa2544364a9b79a16570570f1934f
RUN git clone https://gitlab.freedesktop.org/spice/x11spice.git /src \
    && cd /src && git checkout "$X11SPICE_COMMIT" \
    && sed -i "/AC_CONFIG_SUBDIRS/d" configure.ac && autoreconf --install \
    && ./configure && make -j4 -C src x11spice \
    && install -s src/x11spice /usr/local/bin/x11spice

FROM debian:bookworm-slim
RUN apt-get update && apt-get install -y --no-install-recommends \
        fonts-dejavu-core libaudit1 libgtk-3-0 libspice-server1 libxcb-damage0 libxcb-shm0 \
        libxcb-util1 libxcb-xfixes0 libxcb-xkb1 libxcb-xtest0 \
        openbox openssl tini tint2 x11-utils x11-xkb-utils xkb-data x11-xserver-utils xterm xvfb \
    && rm -rf /var/lib/apt/lists/* \
    && useradd -m spice && install -d -o spice /certs \
    && install -d -m 1777 /tmp/.X11-unix
COPY --from=build /usr/local/bin/x11spice /usr/local/bin/
COPY entrypoint.sh /usr/local/bin/entrypoint.sh
USER spice
WORKDIR /home/spice
VOLUME /certs
EXPOSE 5901
ENTRYPOINT ["tini", "-g", "--", "sh", "/usr/local/bin/entrypoint.sh"]
