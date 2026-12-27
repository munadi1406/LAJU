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
# Keep the exact output encoders used by MediaTools; common additional decoders.
# ARM64 preview, not an ARMv7 or x86 distribution.
flags=(--enable-gpl --enable-lame --enable-libvorbis --enable-libvpx --enable-openh264 --enable-opus --enable-dav1d --enable-libaom --enable-android-media-codec --enable-android-zlib --disable-arm-v7a --disable-arm-v7a-neon --disable-x86 --disable-x86-64)
printf '%s\n' "${flags[@]}" | tee "$root/foss-build-flags.txt"
if ! bash ./android.sh "${flags[@]}"; then tail -150 build.log >&2; exit 1; fi
aar=prebuilt/bundle-android-aar/ffmpeg-kit/ffmpeg-kit.aar
test -s "$aar"
python3 ../tools/check-elf-16kb.py "$aar"
python3 ../tools/check-security-patches.py
mkdir -p "$root/foss-libs" "$root/foss-source-record"
cp "$aar" "$root/foss-libs/ffmpeg-kit.aar"
sha256sum "$root/foss-libs/ffmpeg-kit.aar" > "$root/foss-source-record/aar.sha256"
cp build.log scripts/source.sh "$root/foss-source-record/"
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
python3 - "$root/audit/foss-rc2/approved-native-source-revisions.tsv" "$root/foss-source-record/source-revisions.tsv" <<'PY_CHECK'
import pathlib,sys
def load(path):
    return {parts[0]:tuple(parts[1:]) for parts in (line.split("\t") for line in pathlib.Path(path).read_text().splitlines())}
approved, actual = map(load,sys.argv[1:])
assert all(approved.get(name) == info for name,info in actual.items()), "Native source revision drift"
required = {"cpu-features","dav1d","ffmpeg","lame","libaom","libiconv","libogg","libvorbis","libvpx","openh264","opus"}
assert required <= actual.keys(), "Missing required native source records"
assert "libwebp" not in actual, "Unexpected optional WebP native dependency"
print("Native source revisions match approved baseline")
PY_CHECK
cp "$root/foss-build-flags.txt" "$root/foss-source-record/"
cp "$ANDROID_NDK_ROOT/source.properties" "$root/foss-source-record/ndk-source.properties"
