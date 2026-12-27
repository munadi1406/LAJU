import pathlib, re, sys, zipfile, hashlib
apk, aar, graph = map(pathlib.Path, sys.argv[1:4])
deps = graph.read_text()
assert not re.search(r'com\.google\.android\.gms:', deps), "Proprietary Play Services in resolved dependency graph"
assert "org.microg.gms:play-services-fido:0.3.14.250932" in deps, "microG FIDO not resolved"
assert "com.moizhassan.ffmpeg" not in deps, "Old prebuilt FFmpegKit dependency"
with zipfile.ZipFile(apk) as z, zipfile.ZipFile(aar) as a:
    libs = [n for n in a.namelist() if n.startswith("jni/arm64-v8a/") and n.endswith(".so")]
    assert any("libffmpegkit.so" in n for n in libs)
    assert not any("libvorbisfile" in n for n in libs), "Unexpected vorbisfile in AAR"
    assert not any("libvorbisfile" in n for n in z.namelist()), "Unexpected vorbisfile in APK"
    # Check FFmpeg ELF strings for exported/imported vorbisfile API names.
    for n in libs:
        data = a.read(n)
        assert not re.search(rb"(?<![A-Za-z0-9_])(?:ov_time_tell|ov_time_seek_lap|ov_pcm_seek_lap|_ov_getlap)\x00", data), f"Unexpected vorbisfile symbol: {n}"
    for n in libs:
        if n.endswith("/libc++_shared.so"):
            continue
        dest = n.replace("jni/", "lib/", 1)
        assert z.read(dest) == a.read(n), f"Shipped FFmpeg native library differs: {dest}"
    flags = next((s.decode() for s in re.findall(rb"[ -~]{30,}", z.read("lib/arm64-v8a/libavutil.so")) if b"--enable-gpl" in s), "")
    for flag in ["--enable-gpl", "--enable-version3", "--enable-libmp3lame", "--enable-libvorbis", "--enable-libvpx", "--enable-libopenh264"]:
        assert flag in flags, "Missing FFmpeg config: " + flag
    assert "--enable-nonfree" not in flags
    assert "--disable-decoder=magicyuv" in flags
    assert "--enable-libwebp" not in flags
    assert "--enable-libaom" not in flags
    assert "--enable-libdav1d" in flags
    assert all(not p.startswith("lib/armeabi-v7a/") and not p.startswith("lib/x86") for p in z.namelist())
    print("FFmpeg config:", flags)
    print("AAR native library correspondence: PASS")
print("Proprietary Google dependency exclusion, required codecs and vorbisfile checks: PASS")
print("APK SHA256:", hashlib.sha256(apk.read_bytes()).hexdigest())
