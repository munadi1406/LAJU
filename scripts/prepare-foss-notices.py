#!/usr/bin/env python3
"""Bundle original license files from the exact native source archives."""
import hashlib
import json
import pathlib
import sys
import tarfile

root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else ".")
source = root / "foss-source-record"
dest = root / "foss-notices" / "open-source" / "native"
dest.mkdir(parents=True, exist_ok=True)
selection = {
    "cpu-features": ["LICENSE"],
    "dav1d": ["COPYING"],
    "ffmpeg": ["LICENSE.md", "COPYING.GPLv3", "COPYING.GPLv2", "COPYING.LGPLv2.1", "COPYING.LGPLv3"],
    "ffmpegkit": ["LICENSE", "android-7.1-lts/LICENSE", "android-7.1-lts/tools/license/LICENSE.GPLv3"],
    "lame": ["lame/LICENSE", "lame/COPYING"],
    "libiconv": ["COPYING.LIB", "COPYING"],
    "libogg": ["COPYING"],
    "libvorbis": ["COPYING"],
    "libvpx": ["LICENSE", "PATENTS"],
    "openh264": ["LICENSE"],
    "opus": ["COPYING", "LICENSE_PLEASE_READ.txt"],
}
records = []
for component, files in selection.items():
    with tarfile.open(source / (component + "-source.tar.gz")) as archive:
        output = bytearray()
        for name in files:
            member = archive.getmember(name)
            if not member.isfile() or member.size > 2_000_000:
                raise ValueError("Invalid notice: " + name)
            data = archive.extractfile(member).read()
            data.decode("utf-8")  # fail rather than silently change original license bytes
            output.extend(("\n===== " + component + " / " + name + " =====\n\n").encode())
            output.extend(data)
            output.extend(b"\n")
            records.append({"component": component, "source_path": name, "sha256": hashlib.sha256(data).hexdigest()})
        (dest / (component + ".txt")).write_bytes(output)
(dest / "manifest.json").write_text(json.dumps(records, indent=2) + "\n")
print("Native notice files captured:", len(records), "from", len(selection), "components")
