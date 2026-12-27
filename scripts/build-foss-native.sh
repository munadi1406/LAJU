#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
: "${ANDROID_SDK_ROOT:?Set ANDROID_SDK_ROOT}"
: "${ANDROID_NDK_ROOT:?Set ANDROID_NDK_ROOT to NDK r27c}"
pin=32dfb2eb9b4ba48ee07e2e0876775bd20d152c0b
work="${RUNNER_TEMP:-/tmp}/laju-foss-native-${pin:0:8}"
# Refuse reuse of any prebuilt or modified checkout.
test ! -e "$work" || { echo "Fresh build directory required: $work"; exit 1; }
git init "$work"
git -C "$work" remote add origin https://github.com/ffmpegkit-maintained/ffmpeg.git
git -C "$work" fetch --depth=1 origin "$pin"
git -C "$work" checkout --detach FETCH_HEAD
test "$(git -C "$work" rev-parse HEAD)" = "$pin"
cd "$work/android-7.1-lts"
# Disable an unused decoder at native compile time as defense in depth.
test "$(grep -c 'CONFIGURE_POSTFIX+=" --disable-decoder=sanm"' scripts/android/ffmpeg.sh)" = 1
sed -i 's/--disable-decoder=sanm"/--disable-decoder=sanm --disable-decoder=magicyuv"/' scripts/android/ffmpeg.sh
# Upgrade the three native codecs to independently identified upstream commits.
# Preserve FFmpegKit's build integration, but never overwrite the new libvpx
# toolchain script with the obsolete 1.13 version.
python3 - <<'PY_UPGRADE'
from pathlib import Path
p = Path("scripts/source.sh")
s = p.read_text()
updates = {
    ("https://github.com/arthenica/libvpx", "v1.13.0"): ("https://github.com/webmproject/libvpx", "6df3ec34557879fff673706f4a1d9fbd0f3a6f0e"),
    ("https://github.com/arthenica/openh264", "v2.3.1"): ("https://github.com/cisco/openh264", "1bca62311e447fd9c39fc93de2c4b96cd5ce971c"),
    ("https://github.com/arthenica/dav1d", "1.2.1"): ("https://github.com/videolan/dav1d", "6c7bee685677fd997a431302be4fea8ea4017606"),
}
for (old_url, old_tag), (url, rev) in updates.items():
    old = f'SOURCE_REPO_URL="{old_url}"\n    SOURCE_ID="{old_tag}"\n    SOURCE_TYPE="TAG"'
    new = f'SOURCE_REPO_URL="{url}"\n    SOURCE_ID="{rev}"\n    SOURCE_TYPE="COMMIT"'
    assert s.count(old) == 1, old_url
    s = s.replace(old, new)
p.write_text(s)
p = Path("scripts/android/libvpx.sh")
s = p.read_text()
lines = s.splitlines()
assert sum(x.startswith('overwrite_file ') for x in lines) == 1
p.write_text("\n".join('export AS="$CC"' if x.startswith('overwrite_file ') else x for x in lines) + "\n")
# The reported CVEs are in the separate vorbisfile library, not the codec.
# Exclude the vulnerable archive before FFmpeg can link; retain libvorbis/enc.
p = Path("scripts/android/libvorbis.sh")
s = p.read_text()
assert s.count('create_libvorbis_package_config "1.3.7" || return 1') == 1
p.write_text(s + """
# LAJU: CVE-2026-137078 / 137079 affect libvorbisfile; do not ship or link it.
test -f "${LIB_INSTALL_PREFIX}/lib/libvorbisfile.a" || return 1
rm -f "${LIB_INSTALL_PREFIX}/lib/libvorbisfile.a" "${LIB_INSTALL_PREFIX}/lib/libvorbisfile.la" "${LIB_INSTALL_PREFIX}/lib/pkgconfig/vorbisfile.pc" || return 1
test ! -e "${LIB_INSTALL_PREFIX}/lib/libvorbisfile.a" || return 1
test -f "${LIB_INSTALL_PREFIX}/lib/libvorbis.a" || return 1
test -f "${LIB_INSTALL_PREFIX}/lib/libvorbisenc.a" || return 1
echo "LAJU: excluded libvorbisfile from FFmpeg link inputs" >> "${BASEDIR}/build.log"
""")
PY_UPGRADE
# Keep the exact output encoders used by MediaTools; common additional decoders.
# ARM64 preview, not an ARMv7 or x86 distribution.
flags=(--enable-gpl --enable-lame --enable-libvorbis --enable-libvpx --enable-openh264 --enable-opus --enable-dav1d --enable-android-media-codec --enable-android-zlib --disable-arm-v7a --disable-arm-v7a-neon --disable-x86 --disable-x86-64)
printf '%s\n' "${flags[@]}" | tee "$root/foss-build-flags.txt"
if ! bash ./android.sh "${flags[@]}"; then tail -150 build.log >&2; exit 1; fi
aar=prebuilt/bundle-android-aar/ffmpeg-kit/ffmpeg-kit.aar
test -s "$aar"
grep -Fq "LAJU: excluded libvorbisfile from FFmpeg link inputs" build.log
# The codec archives are retained; the affected library must not exist in prebuilt inputs.
if find prebuilt -type f -name "libvorbisfile.*" | grep -q .; then echo "Unexpected vorbisfile link input" >&2; exit 1; fi
python3 ../tools/check-elf-16kb.py "$aar"
python3 ../tools/check-security-patches.py
mkdir -p "$root/foss-libs" "$root/foss-source-record"
cp "$aar" "$root/foss-libs/ffmpeg-kit.aar"
sha256sum "$root/foss-libs/ffmpeg-kit.aar" > "$root/foss-source-record/aar.sha256"
cp build.log scripts/source.sh "$root/foss-source-record/"
if test -f prebuilt/.security-patches; then cp prebuilt/.security-patches "$root/foss-source-record/security-patches.tsv"; fi
# Capture exact source commits and changes; source snapshots retain build scripts and licenses.
git -C "$work" archive --format=tar.gz --output="$root/foss-source-record/ffmpegkit-source.tar.gz" "$pin"
git -C "$work" diff --binary HEAD > "$root/foss-source-record/ffmpegkit-build.patch"
for d in src/*; do
  test -d "$d/.git" || continue
  name="${d##*/}"
  rev="$(git -C "$d" rev-parse HEAD)"
  printf '%s\t%s\t%s\n' "$name" "$(git -C "$d" remote get-url origin)" "$rev" >> "$root/foss-source-record/source-revisions.tsv"
  git -C "$d" archive --format=tar.gz --output="$root/foss-source-record/$name-source.tar.gz" HEAD
  git -C "$d" diff --binary HEAD > "$root/foss-source-record/$name-build.patch"
done
test -s "$root/foss-source-record/source-revisions.tsv"
python3 - "$root/audit/foss-rc3/approved-native-source-revisions.tsv" "$root/foss-source-record/source-revisions.tsv" <<'PY_CHECK'
import pathlib,sys
def load(path):
    return {parts[0]:tuple(parts[1:]) for parts in (line.split("\t") for line in pathlib.Path(path).read_text().splitlines())}
approved, actual = map(load,sys.argv[1:])
assert all(approved.get(name) == info for name,info in actual.items()), "Native source revision drift"
required = {"cpu-features","dav1d","ffmpeg","lame","libiconv","libogg","libvorbis","libvpx","openh264","opus"}
assert required <= actual.keys(), "Missing required native source records"
assert not {"libwebp","libaom"} & actual.keys(), "Unexpected removed native dependency"
print("Native source revisions match approved baseline")
PY_CHECK
cp "$root/foss-build-flags.txt" "$root/foss-source-record/"
cp "$ANDROID_NDK_ROOT/source.properties" "$root/foss-source-record/ndk-source.properties"

# Notices are generated from the precise source snapshots used by this build.
python3 "$root/scripts/prepare-foss-notices.py" "$root"
