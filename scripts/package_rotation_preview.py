# SPDX-License-Identifier: GPL-3.0-only
from pathlib import Path
import argparse
from zipfile import ZipFile
import hashlib,struct,zlib
parser=argparse.ArgumentParser(description="Create an unsigned isolated rotation-test APK from the exact Beta06 ARM build")
parser.add_argument('beta06_apk',type=Path)
parser.add_argument('unsigned_preview_apk',type=Path)
args=parser.parse_args(); base=args.beta06_apk
assert base.resolve()!=args.unsigned_preview_apk.resolve()
assert hashlib.file_digest(base.open('rb'),'sha256').hexdigest()=='a88355441f6eca9b9e2346d2b3f00ed344e86ae710930a40e794b26fb96c5b1b'
old='id.munadi.laju.axelia.v21.beta'; new='id.munadi.laju.axelia.v21.b007'
def replace(d,a,b,encoding,n):
 a,b=a.encode(encoding),b.encode(encoding); assert len(a)==len(b) and d.count(a)==n,(a,d.count(a)); return d.replace(a,b)
def patch_dex(d):
 d=bytearray(d); p=0x02a684
 orig=bytes.fromhex('55303e02334003000e005c343e0238041f006e10810603000a0059304b027010890603006e10820603000c006e10ab0000000c0012316e20aa0010000a0039000c0012606e20ee060300280652304b026e20ee060300')
 assert d[p:p+len(orig)]==orig
 # Preserve early return, fullscreen flag, hideKeyboard, and all system UI logic.
 # On exit jump directly to UI update. On entry execute only hideKeyboard.
 d[p+7*2:p+9*2]=bytes.fromhex('38042400')
 d[p+9*2:p+15*2]=bytes(12)
 d[p+18*2:p+43*2]=bytes(50)
 d=bytearray(replace(bytes(d),'25.0-beta06','25.0-beta07','utf-8',1))
 d[12:32]=hashlib.sha1(d[32:]).digest(); struct.pack_into('<I',d,8,zlib.adler32(d[12:])&0xffffffff)
 return bytes(d)
def patch_manifest(d):
 d=bytearray(replace(d,old,new,'utf-16le',4)); d=bytearray(replace(bytes(d),'25.0-beta06','25.0-beta07','utf-16le',1)); d=bytearray(replace(bytes(d),'Laju Beta by Axelia','Laju B007 by Axelia','utf-16le',1))
 pos=8; ids=[]; changed=0
 while pos<len(d):
  typ,hdr,sz=struct.unpack_from('<HHI',d,pos); assert sz>=hdr>=8 and pos+sz<=len(d)
  if typ==0x0180: ids=list(struct.unpack_from('<'+'I'*((sz-hdr)//4),d,pos+hdr))
  if typ==0x0102:
   start,size,count=struct.unpack_from('<HHH',d,pos+24)
   for i in range(count):
    a=pos+16+start+i*size; ns,name,raw,ts,res0,dt,v=struct.unpack_from('<IIIHBBI',d,a)
    if name<len(ids) and ids[name]==0x0101021b:
     assert ts==8 and dt==0x10 and v==38; struct.pack_into('<I',d,a+16,39); changed+=1
  pos+=sz
 assert pos==len(d) and changed==1
 return bytes(d)
modified=[]
with ZipFile(base) as inp, ZipFile(args.unsigned_preview_apk,'w') as out:
 for entry in inp.infolist():
  n=entry.filename
  if n.upper().startswith('META-INF/') and (n.upper().endswith(('.SF','.RSA','.DSA','.EC')) or n.upper()=='META-INF/MANIFEST.MF'): continue
  d=inp.read(entry)
  if n=='classes3.dex': d=patch_dex(d); modified.append(n)
  elif n=='AndroidManifest.xml': d=patch_manifest(d); modified.append(n)
  elif n=='resources.arsc': d=replace(d,old,new,'utf-16le',1);modified.append(n)
  out.writestr(entry,d)
assert len(modified)==3
print('Modified:',modified)
