#!/bin/bash
# Downloads the prebuilt SPICE and GStreamer native libraries into remoteClientLib/src/main/jniLibs.
set -euo pipefail
cd "$(dirname "$0")"

DEPVER=17
ARCHIVE=remote-desktop-clients-libs-${DEPVER}.tar.gz
URL=https://github.com/iiordanov/remote-desktop-clients/releases/download/dependencies/$ARCHIVE

if ! gzip -t "$ARCHIVE" 2>/dev/null
then
  curl -fL --retry 3 --progress-bar "$URL" -o "$ARCHIVE"
fi

# The archive also has FreeRDP and old jars for the other apps, which are not needed here.
tar xzf "$ARCHIVE" remoteClientLib/src/main/jniLibs

echo "Done downloading and extracting dependencies."
