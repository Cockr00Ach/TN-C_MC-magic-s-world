"""Bake the same validated block changes into new Skyhaven worlds before first join."""
import hashlib
import io
import json
import os
import subprocess
import uuid
import zipfile
from collections import defaultdict

import nbtlib as n
from stoneanvil_settlements import ROOT, anvil, block_state, packed


def content_digest(z):
    digest=hashlib.sha256()
    for name in sorted(z.namelist()):
        data=z.read(name)
        if name=='manifest.json':
            manifest=json.loads(data)
            manifest.get('stoneanvil_kingdom',{}).pop('content_sha256',None)
            data=json.dumps(manifest,sort_keys=True,ensure_ascii=False).encode()
        digest.update(name.encode()+b'\0'+hashlib.sha256(data).digest())
    return digest.hexdigest()


def source_archive(target,source=None):
    with zipfile.ZipFile(target) as z:
        feature = json.loads(z.read('manifest.json')).get('stoneanvil_kingdom')
        if feature and content_digest(z)!=feature.get('content_sha256'):
            raise ValueError('The baked island has other edits. Integrate them into the source terrain before rebaking.')
    if feature:
        if source:
            original=source.read_bytes()
        else:
            original = subprocess.check_output(['git','cat-file','blob',feature['source_blob']],cwd=ROOT)
    else:
        original = target.read_bytes()
        if source and source.read_bytes()!=original:raise ValueError('Explicit source differs from unbaked target.')
    blob = hashlib.sha1(b'blob '+str(len(original)).encode()+b'\0'+original).hexdigest()
    if feature and feature['source_blob']!=blob:raise ValueError('Wrong input terrain for this kingdom.')
    if not source and subprocess.run(['git','cat-file','-e',blob],cwd=ROOT,capture_output=True).returncode:
        raise ValueError('Baseline terrain is not in Git. Supply an archived input with --source.')
    return original,blob


def villager(role,pos,bed,work):
    x,y,z=pos
    key = ('tnc:stoneanvil:'+str(packed(pos))).encode('utf8')
    uid=uuid.UUID(bytes=hashlib.md5(key).digest(),version=3)
    ids=[int.from_bytes(uid.bytes[i:i+4],'big',signed=True) for i in range(0,16,4)]
    return n.Compound({'id':n.String('tnc:'+role),'UUID':n.IntArray(ids),'ClanBed':n.Long(packed(bed)),
        'ClanWork':n.Long(packed(work)),'Health':n.Float(20),'OnGround':n.Byte(1),'PersistenceRequired':n.Byte(1),
        'Motion':n.List[n.Double]([0,0,0]),'Rotation':n.List[n.Float]([0,0]),'Pos':n.List[n.Double]([x+.5,y,z+.5])})


def block_entity(state,pos,signs):
    name=state.split('[')[0].split(':')[-1]
    kind='bed' if name.endswith('_bed') else 'sign' if name.endswith('_sign') else name
    if kind not in {'bed','sign','barrel','smoker','blast_furnace'}:return None
    tag=n.Compound({'id':n.String('minecraft:'+kind),'x':n.Int(pos[0]),'y':n.Int(pos[1]),'z':n.Int(pos[2])})
    if kind=='sign':
        lines=signs[pos]
        tag['front_text']=n.Compound({'messages':n.List[n.String]([json.dumps({'text':l},ensure_ascii=False) for l in lines]),
                                      'color':n.String('black'),'has_glowing_text':n.Byte(0)})
    return tag


def bake_starter(target,blob,survey,city):
    bychunk=defaultdict(list)
    for p,b in city.blocks.items():bychunk[p[0]//16,p[2]//16].append((p,b))
    regions={}; originals={}
    def region(kind,cx,cz):
        name=f'realm/{kind}/r.{cx//32}.{cz//32}.mca'
        if name not in regions:
            originals[name]=survey.archive.read(name) if name in survey.archive.namelist() else bytes(8192)
            regions[name]=anvil.region_chunks(originals[name])
        return regions[name],cx%32+32*(cz%32)
    for (cx,cz),points in bychunk.items():
        records,slot=region('region',cx,cz)
        chunk=anvil.read_chunk(records[slot]);sections={int(s['Y']):s for s in chunk['sections']}
        decoded={};bes=chunk['block_entities']
        occupied={(int(t['x']),int(t['y']),int(t['z'])) for t in bes}
        for (x,y,z),state in points:
            sy=y//16
            if sy not in decoded:
                palette,values=survey.section(cx,sy,cz)
                pal=list(palette)
                decoded[sy]=(pal,values.copy(),{anvil.state_key(v):i for i,v in enumerate(pal)})
            pal,arr,ids=decoded[sy]
            t=block_state(state);key=anvil.state_key(t)
            if key not in ids: ids[key]=len(pal);pal.append(t)
            if int(arr[y%16,z%16,x%16])==ids[key]:continue
            if (x,y,z) in occupied:raise ValueError(('existing authored block entity',x,y,z))
            arr[y%16,z%16,x%16]=ids[key]
            be=block_entity(state,(x,y,z),city.signs)
            if be is not None:bes.append(be)
        for sy,(pal,arr,_) in decoded.items():
            sec=sections[sy]
            sec['block_states']=anvil.encode(pal,arr.reshape(-1))
            sec.pop('SkyLight',None);sec.pop('BlockLight',None)
        chunk.pop('Heightmaps',None);chunk['isLightOn']=n.Byte(0)
        records[slot]=anvil.serialize(chunk)
    for role,pos,bed,work in city.residents:
        cx,cz=pos[0]//16,pos[2]//16
        records,slot=region('entities',cx,cz)
        if slot in records:chunk=anvil.read_chunk(records[slot])
        else:chunk=n.File({'Position':n.IntArray([cx,cz]),'DataVersion':n.Int(3465),'Entities':n.List[n.Compound]()})
        chunk['Entities'].append(villager(role,pos,bed,work));records[slot]=anvil.serialize(chunk)

    replacements={name:anvil.pack_region(originals[name],data) for name,data in regions.items()}
    manifest=json.loads(survey.archive.read('manifest.json'))
    manifest['stoneanvil_kingdom']={'revision':2,'source_blob':blob,'gate':[-137,survey.bounds(-137,76)[1]+1,76],
                                    'households':len(city.residents),'chunks':len(bychunk)}
    replacements['manifest.json']=json.dumps(manifest,ensure_ascii=False).encode('utf8')
    temporary=target.with_suffix('.staging')
    buffer=io.BytesIO()
    with zipfile.ZipFile(buffer,'w',zipfile.ZIP_DEFLATED) as out:
        for info in survey.archive.infolist():
            data=replacements.pop(info.filename,None)
            out.writestr(info,data if data is not None else survey.archive.read(info.filename))
        for name,data in replacements.items():out.writestr(name,data)
    buffer.seek(0)
    with zipfile.ZipFile(buffer) as first,zipfile.ZipFile(temporary,'w',zipfile.ZIP_DEFLATED) as out:
        manifest['stoneanvil_kingdom']['content_sha256']=content_digest(first)
        for info in first.infolist():
            data=json.dumps(manifest,ensure_ascii=False).encode() if info.filename=='manifest.json' else first.read(info)
            out.writestr(info,data)
    with zipfile.ZipFile(temporary) as z:
        if z.testzip():raise ValueError('invalid baked starter ZIP')
    os.replace(temporary,target)
