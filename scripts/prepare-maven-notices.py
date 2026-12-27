#!/usr/bin/env python3
"""Collect embedded license/NOTICE files from the resolved Maven artifacts."""
import hashlib
import io
import json
import pathlib
import re
import sys
import xml.etree.ElementTree as ET
import zipfile

root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else ".")
out = root / "foss-notices" / "open-source" / "maven"
out.mkdir(parents=True, exist_ok=True)
records = json.loads((root / "runtime-artifacts.json").read_text())
notice_name = re.compile(r"^(?:license|notice|copying|copyright)(?:[._-].*)?$", re.I)
manifest = []
for item in records:
    coordinate = ":".join(item[k] for k in ("group", "name", "version"))
    path = pathlib.Path(item["artifactPath"])
    with path.open("rb") as f:
        assert hashlib.file_digest(f, "sha256").hexdigest() == item["sha256"], coordinate
    captured = []
    seen = set()
    skipped = []
    def scan(z, prefix="", nested=False):
        for info in z.infolist():
            if info.is_dir():
                continue
            name = info.filename
            if notice_name.fullmatch(name.rsplit("/",1)[-1]):
                if info.file_size > 2_000_000:
                    skipped.append(prefix+name+": oversized")
                    continue
                data = z.read(info)
                if b"\x00" in data:
                    skipped.append(prefix+name+": binary")
                    continue
                try:
                    data.decode("utf-8")
                except UnicodeDecodeError:
                    skipped.append(prefix+name+": non-UTF8")
                    continue
                digest = hashlib.sha256(data).hexdigest()
                if digest not in seen:
                    seen.add(digest)
                    captured.append((prefix + name, digest, data))
            if not nested and (name == "classes.jar" or (name.startswith("libs/") and name.endswith(".jar"))):
                if info.file_size <= 100_000_000:
                    with zipfile.ZipFile(io.BytesIO(z.read(info))) as inner:
                        scan(inner, name+"!", True)
                else:
                    skipped.append(name+": oversized nested jar")
    if zipfile.is_zipfile(path):
        with zipfile.ZipFile(path) as z:
            scan(z)
    else:
        skipped.append("not a zip artifact")
    declarations = []
    for pom in item["pomFiles"]:
        try:
            doc = ET.fromstring(pom["content"])
            for tag in doc.iter():
                tag.tag = tag.tag.split("}")[-1]
            for lic in doc.findall("./licenses/license"):
                declarations.append((lic.findtext("name") or "", lic.findtext("url") or ""))
        except ET.ParseError:
            pass
    name = re.sub(r"[^A-Za-z0-9._-]", "_", coordinate + "-" + item["artifact"]) + ".txt"
    text = bytearray((coordinate+"\nArtifact: "+item["artifact"]+"\n\n").encode())
    for label,url in declarations:
        text.extend(("POM declaration: "+label+" "+url+"\n").encode())
    if not captured:
        text.extend(b"\nNo embedded text license/notice found by this extraction. Consult upstream license and corresponding source; POM declarations alone are not clearance.\n")
    for original,digest,data in captured:
        text.extend(("\n===== "+original+" =====\n").encode())
        text.extend(data)
        text.extend(b"\n")
    (out/name).write_bytes(text)
    manifest.append({"coordinate":coordinate,"artifact":item["artifact"],"file":name,"embedded":[{"path":n,"sha256":h} for n,h,_ in captured],"skipped":skipped,"pom_declarations":declarations})
(out/"manifest.json").write_text(json.dumps(manifest,indent=2)+"\n")
print("Maven notice records:",len(manifest),"; embedded text found:",sum(bool(x["embedded"]) for x in manifest))
