"""Bake arc-length skin weights and sparse light strokes for the actual Panlong mesh."""
import struct
import numpy as np
from ink_panlong import Carving, Spine, TARGET, body, mask, paws, norm, UP

TARGET_RIG = TARGET.with_suffix('.rig')
COUNT = 513


def skin(d, path):
    # Match InkDragonTopology's first-use vertex weld (xyz + tone). Never guess
    # which turn of the coil a vertex belongs to by projecting it onto an axis.
    weights = {}
    for group, name, xyz, faces, tone in d.parts:
        if group != 'body':
            continue
        packed = np.empty(len(xyz),dtype=[('p','>f4',3),('c','u1')])
        packed['p'],packed['c'] = xyz,tone
        keys = [p.tobytes() for p in packed]
        ids = np.rint(d.stations[name].clip(0,path.length)*(COUNT-1)/path.length).astype(int)
        for i in faces.flat:
            weights.setdefault(keys[i],ids[i])
    return np.asarray(list(weights.values()),dtype='>u2')


def strokes(d,path):
    # group, bone, ink width, silver width, phase, stroke xyz + pressure
    for group,name,v,_,_ in d.parts:
        bone = -1
        if name.startswith('wave crest '):
            i = int(name.split()[-1])
            bone = round(d.stations[name][0]*(COUNT-1)/path.length)
            line = v[:-2].reshape(-1,4,3).mean(1)
            line = line[[1,3,4,5]]
            tip = line[-1]+(line[-1]-line[-2])*.84
            line = np.vstack((line,tip))
            size = np.linalg.norm(line[-2]-line[0])*.63
            yield group,bone,1.31*size,.145*size,i*.44,line,[.18,1,.85,.57,0]
        elif name.startswith('lamella '):
            row = int(name[-3:])
            if row%2 or row<4: continue
            # A broken thread of silver on the two flanks, not glowing hoops.
            for i in (2,8):
                rim = v.reshape(10,3,4,3)[i,-1]
                s = d.stations[name].reshape(10,3,4)[i,-1]
                bones = np.rint(s*(COUNT-1)/path.length).clip(0,COUNT-1)
                centers = path.sample(s)[0]
                yield group,bones,0,.145,row*.23,rim+.065*norm(rim-centers),[0,1,1,0]
        elif name.startswith('silver eye'):
            side = np.sign(v[:,2].mean())
            q = np.array([-6.19,5.84,1.83*side])
            for axis,span,width in [([1,.31,.035*side],1.78,.59),([-.16,1,0],.71,.19)]:
                line = q+span*np.outer([-.73,-.16,0,.24,1],axis)
                yield group,bone,0,width,0,line,[0,.73,1,.58,0]
        else:
            # Shaft, underglow, highlight and how far to let the ink lick past the tip.
            features = [('antler',8,2.12,.52,1.39),('hook tine',5,1.23,.32,.85),
                        ('lower tine',5,1.02,.26,.48),('brow pinstripe',5,.38,.29,0),
                        ('imperial keel',5,1.05,.37,.58),('tusk',7,0,.51,0),
                        ('lower fang',5,0,.39,0),('whisker',5,.34,.21,0),
                        ('silvering',3,1.37,.26,1.46),('flying silk ',4,1.55,.33,1.74),
                        ('hook ',5,0,.31,0),('beard',5,.78,.21,.67)]
            for key,sides,dark,white,plume in features:
                if not name.startswith(key): continue
                if key=='silvering' and int(name[9])%2: break
                if key=='flying silk ' and int(name.split()[-1])%2: break
                if key=='beard' and int(name[5])%2: break
                section = v[:-2].reshape(-1,sides,3)
                line = section.mean(1)
                if key in ('antler','hook tine','lower tine','tusk','lower fang','hook ','imperial keel'):
                    radius = np.linalg.norm(section[:,0]-line,axis=1)
                    outside = np.array([-.52,.44,np.sign(line[0,2])])
                    line += radius[:,None]*norm(outside)*1.045
                if key in ('whisker','flying silk '): line = line[::2]
                pressure = np.interp(np.linspace(0,1,len(line)),[0,.24,.72,1],[.04,1,.85,.48 if plume else .05])
                if plume:
                    tangent = norm(line[-1]-line[-2])
                    curl = norm(np.cross(tangent,[0,0,1]))
                    line = np.vstack((line,line[-1]+plume*(.41*tangent+.12*curl),
                                      line[-1]+plume*(.78*tangent+.37*UP-.13*curl)))
                    pressure = np.r_[pressure,.34,0]
                yield group,bone,dark,white,float(line[0,1]*1.78),line,pressure
                break


def bake():
    path = Spine()
    p,_,t,n,b = path.sample(np.linspace(0,path.length,COUNT))
    data = bytearray(struct.pack('>4sif',b'IDR1',COUNT,path.length))
    data.extend(np.column_stack((p,t,n,b)).astype('>f4').tobytes())
    for lod in range(3):
        d = Carving(lod)
        body(d,path)
        weights = skin(d,path)
        data.extend(struct.pack('>i',len(weights))+weights.tobytes())
    mask(d)
    paws(d,path)
    lights = list(strokes(d,path))
    data.extend(struct.pack('>i',len(lights)))
    for group,bone,dark,white,phase,line,pressure in lights:
        data.extend(struct.pack('>H',len(group))+group.encode())
        data.extend(struct.pack('>fffi',dark,white,phase,len(line)))
        for point,width,joint in zip(line,pressure,np.broadcast_to(bone,len(line))):
            data.extend(struct.pack('>hffff',int(joint),*point,width))
    TARGET_RIG.write_bytes(data)
    print('Rig:',COUNT,'stations,',len(lights),'light strokes,',len(data),'bytes')


if __name__=='__main__':
    bake()
