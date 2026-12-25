# aSPICE (free) and a Docker test stand

An Android SPICE client and a SPICE server in Docker to test it against. This is a cut-down
copy of [iiordanov/remote-desktop-clients](https://github.com/iiordanov/remote-desktop-clients):
the VNC, RDP and oVirt/Proxmox clients are removed. See LICENSE and the COPYRIGHT files for
the license.

| Directory | Contents |
| --- | --- |
| `freeaSPICE-app` | the application: manifest and packaging |
| `bVNC` | screens, settings, connection code, SSH tunnel, TLS checks, unit tests |
| `remoteClientLib` | the bridge to the native SPICE library |
| `pubkeyGenerator` | the SSH key screen |
| `common` | database helpers |
| `docker/spice-stand` | the SPICE server for tests |

Package names such as `com.iiordanov.bVNC` and `com.undatech.opaque` are historical. The
prebuilt native library looks up `com.undatech.opaque.SpiceCommunicator` by name, so it must
not be renamed.

## Build

Download the prebuilt native libraries once, then build in Android Studio (module
`freeaSPICE-app`) or on the command line:

```bash
./download-prebuilt-dependencies.sh
```

```bash
./gradlew :freeaSPICE-app:assembleDebug :bVNC:testDebugUnitTest
```

The APKs are written to `freeaSPICE-app/build/outputs/apk/debug`.

## Test stand

Needs Docker and a running Android emulator. The server listens with TLS on 127.0.0.1:5901,
which the emulator sees as 10.0.2.2:5901.

```bash
docker/spice-stand/stand.sh up
```

```bash
docker/spice-stand/stand.sh connect
```

`connect` installs the app if it is missing and opens the connection, verifying the
certificate; `connect insecure` skips the verification. After a new build, run
`stand.sh install`. `stand.sh link` prints the link and `stand.sh down` stops the server.

## Links

`rbi://open?...` opens the app, saves the connection (opening the same link again updates it
instead of adding another) and connects. All values must be URL-encoded.

| Parameter | Meaning |
| --- | --- |
| `type` | `spice` or `spice-ssh` |
| `server`, `tls-port`, `password`, `title` | the connection |
| `ca` | the CA certificate, PEM |
| `insecure` | `1` accepts any certificate |

The full list is in `bVNC/src/main/java/com/iiordanov/util/RbiUri.java`.

## Keyboard layouts

`bVNC/layouts/convert.py` generates the files in `bVNC/src/main/assets/layouts` from the QEMU
keymaps (`sudo apt install qemu-keymaps`, then run it from `bVNC/layouts`).
