import pathlib, re, sys, zipfile, hashlib, io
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
    # Assert the license material generated from actual source is in the APK.
    notice_root = pathlib.Path("foss-notices")
    native = notice_root / "open-source/native"
    maven = notice_root / "open-source/maven"
    assert len(list(native.glob("*.txt"))) == 11, "Missing native notices"
    assert len(list(maven.glob("*.txt"))) >= 50, "Missing Maven notice inventory"
    notice_files = sorted(notice_root.rglob("*.txt")) + sorted(notice_root.rglob("manifest.json"))
    for p in notice_files:
        dest = "assets/" + p.relative_to(notice_root).as_posix()
        assert p.read_bytes() == z.read(dest), "APK notice differs: " + dest
    assert z.read("assets/Guava-LICENSE.txt")
    with zipfile.ZipFile(io.BytesIO(z.read("assets/omni.ja"))) as omni:
        gecko_license = omni.read("chrome/toolkit/content/global/license.html")
        assert len(gecko_license) > 10000
        gecko_config = omni.read("modules/AppConstants.sys.mjs").decode()
        for key in ["MOZ_APP_VERSION", "MOZ_BUILDID", "SOURCE_REVISION_URL"]:
            m = re.search(r'\b' + key + r': "([^"]+)"', gecko_config)
            assert m, key
            print("Gecko", key, m.group(1))
        assert 'MOZ_APP_VERSION: "162.0.2"' in gecko_config
        assert 'MOZ_BUILDID: "20261218144139"' in gecko_config
        assert 'b9752a64d66f3a56ba7c6ae2811da23650f41a50' in gecko_config
        print("Gecko license SHA256:", hashlib.sha256(gecko_license).hexdigest())
    print("Source-derived native notices, Maven notice inventory and embedded Gecko license: PASS")
    print("FFmpeg config:", flags)
    print("AAR native library correspondence: PASS")
print("Proprietary Google dependency exclusion, required codecs and vorbisfile checks: PASS")
print("APK SHA256:", hashlib.sha256(apk.read_bytes()).hexdigest())
