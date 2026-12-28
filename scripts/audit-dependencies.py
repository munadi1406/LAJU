#!/usr/bin/env python3
"""Produce observed CycloneDX SBOM, license evidence and OSV results, not a clearance."""
import hashlib, json, pathlib, sys, tarfile, urllib.request, urllib.error
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from urllib.parse import quote
root=pathlib.Path(sys.argv[1] if len(sys.argv)>1 else '.')
dest=root/'foss-dependency-audit'
dest.mkdir(exist_ok=True)
components=[]; queries=[]; evidence=[]
def add(comp, query, note):
    components.append(comp); queries.append(query); evidence.append(note)
def sha(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()
def license_files(path):
    if not path.is_file(): return []
    out=[]
    with tarfile.open(path) as tar:
        for m in tar.getmembers():
            if m.isfile() and len(pathlib.PurePosixPath(m.name).parts) <= 2 and pathlib.PurePosixPath(m.name).name.upper().startswith(('LICENSE','COPYING','NOTICE','PATENTS','COPYRIGHT')):
                data=tar.extractfile(m).read()
                out.append({'path':m.name,'sha256':hashlib.sha256(data).hexdigest(),'text':data.decode('utf-8','replace')})
    return out
native=root/'foss-source-record'
rows=[line.split('\t') for line in (native/'source-revisions.tsv').read_text().splitlines()]
rows.append(['ffmpegkit','https://github.com/ffmpegkit-maintained/ffmpeg','32dfb2eb9b4ba48ee07e2e0876775bd20d152c0b'])
versions={'libvpx':'1.17.0','openh264':'2.7.0','dav1d':'1.5.5','ffmpeg':'7.1.6','cpu-features':'0.8.0','lame':'3.100','libiconv':'1.17','libogg':'1.3.5','libvorbis':'1.3.7','opus':'1.4'}
for name,url,revision in rows:
    archive=native/(name+'-source.tar.gz')
    ref=name+'@'+revision
    comp={'type':'library','bom-ref':ref,'name':name,'version':versions.get(name,revision),
          'externalReferences':[{'type':'vcs','url':url+'/tree/'+revision}],
          'properties':[{'name':'laju:source-commit','value':revision}]}
    if archive.exists(): comp['hashes']=[{'alg':'SHA-256','content':sha(archive)}]
    add(comp,{'commit':revision},{'component':ref,'source':url,'version':versions.get(name),
        'license_files':license_files(archive),'license_review':'source evidence; manual classification required'})
maven=json.loads((root/'runtime-artifacts.json').read_text())
groups={}
for a in maven:
    key=(a['group'],a['name'],a['version'])
    groups.setdefault(key,[]).append(a)
for (group,name,version),items in sorted(groups.items()):
    ref=f'pkg:maven/{quote(group,safe=".")}/{quote(name)}@{quote(version)}'
    declarations=[]; poms={}
    for a in items:
        for p in a['pomFiles']:
            poms[p['sha256']]=p
            try:
                x=ET.fromstring(p['content'])
                for elem in x.iter(): elem.tag=elem.tag.split('}')[-1]
                for lic in x.findall('./licenses/license'):
                    d={'name':lic.findtext('name') or '', 'url':lic.findtext('url') or ''}
                    if d not in declarations: declarations.append(d)
            except ET.ParseError: pass
    comp={'type':'library','bom-ref':ref,'group':group,'name':name,'version':version,'purl':ref,
          'hashes':[{'alg':'SHA-256','content':a['sha256']} for a in items]}
    if declarations: comp['licenses']=[{'license':{'name':d['name'] or d['url'],**({'url':d['url']} if d['url'] else {})}} for d in declarations if d['name'] or d['url']]
    add(comp,{'package':{'ecosystem':'Maven','name':group+':'+name},'version':version},
        {'component':ref,'artifacts':[{k:a[k] for k in ('artifact','sha256')} for a in items],
         'declared_licenses':declarations,'poms':list(poms.values()),
         'license_review':'POM declaration only' if declarations else 'UNKNOWN/inherited; manual resolution required'})
bom={'bomFormat':'CycloneDX','specVersion':'1.5','version':1,
     'metadata':{'timestamp':datetime.now(timezone.utc).isoformat(),'component':{'type':'application','name':'Laju FOSS','version':'26.0-FOSS-browser-beta1'}},
     'components':components}
(dest/'sbom.cdx.json').write_text(json.dumps(bom,indent=2))
(dest/'license-evidence.json').write_text(json.dumps(evidence,indent=2))
# Query each exact native Git revision and Maven coordinate. Absence of a match
# does not establish coverage (especially Gecko internal/native code).
results=[]
for i in range(0,len(queries),20):
    batch=queries[i:i+20]
    try:
        req=urllib.request.Request('https://api.osv.dev/v1/querybatch',data=json.dumps({'queries':batch}).encode(),headers={'Content-Type':'application/json'})
        with urllib.request.urlopen(req,timeout=45) as resp: response=json.load(resp)
        entries=response['results']
        if len(entries)!=len(batch): raise ValueError('Unexpected OSV response length')
        for j,e in enumerate(entries):
            results.append({'component':components[i+j]['bom-ref'],'query':batch[j],'status':'findings' if e.get('vulns') else 'no_known_matches','vulnerabilities':e.get('vulns',[])})
    except (OSError,ValueError,KeyError) as e:
        for j,q in enumerate(batch): results.append({'component':components[i+j]['bom-ref'],'query':q,'status':'query_failed','error':str(e)})
report={'status':'manual_review_required','note':'No known matches does not guarantee safety. Native git hashes may be outside OSV coverage; Gecko embedded libraries require Mozilla-specific review. No stable release authorization.','results':results}
(dest/'osv-results.json').write_text(json.dumps(report,indent=2))
(dest/'maven-notice-manifest.json').write_bytes((root/'foss-notices/open-source/maven/manifest.json').read_bytes())
(dest/'native-notice-manifest.json').write_bytes((root/'foss-notices/open-source/native/manifest.json').read_bytes())
print('Audit evidence:',len(components),'components;',sum(x['status']=='findings' for x in results),'with findings;',sum(x['status']=='query_failed' for x in results),'query failures')

