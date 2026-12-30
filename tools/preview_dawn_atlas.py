from PIL import Image,ImageDraw
from pathlib import Path as P
import sys,re,json,io,zipfile,nbtlib
g=P(sys.argv[1]);archive=zipfile.ZipFile(g/'mods/tnc-1.0.0.jar');a=P('questbook/dawn')
def get(key):
 for root in [a/'tech',g/'kubejs']:
  if (root/key).exists():return (root/key).read_bytes()
 return archive.read(key)
im=Image.open(a/'tech/assets/tnc/textures/quest/dawn/atlas.png').convert('RGBA')
s=(a/'om_mage_atlas.snbt').read_text('utf8')
for q in nbtlib.parse_nbt(re.sub(r'(?<=[}\]"ebdLf0-9])\n(?=\s*[^}\]\s])',',\n',s))['quests']:
 name=q['icon'][4:];p='item/'+name
 for _ in range(6):
  m=json.loads(get('assets/tnc/models/'+p+'.json'))
  if 'perspectives' in m:m=m['perspectives']['gui']
  if 'layer0' in m.get('textures',{}):break
  p=m.get('parent','').split(':')[-1]
  if not p:break
 if 'elements' in m:
  icon=Image.new("RGBA",(128,128));d=ImageDraw.Draw(icon)
  colors=dict(ceramic='#322f33',wood='#723a1c',bronze='#e3a246',glow='#57ffd3',plate='#e8c497',trim='#dc9241',leaf='#91cb4a',berry='#ba3260',root='#ff8140',pepper='#d63729',cream='#ffdf76',water='#49aafe')
  def point(x,y,z):return (64+4*(x-z),74+2*(x+z-16)-5*(y-6))
  faces=[]
  for e in m['elements']:
   x,y,z=e['from'];u,v,w=e['to']
   for face,pts in [('east',[(u,y,z),(u,v,z),(u,v,w),(u,y,w)]),('south',[(x,y,w),(x,v,w),(u,v,w),(u,y,w)]),('up',[(x,v,z),(u,v,z),(u,v,w),(x,v,w)])]:
    if face in e['faces']:faces.append((sum(map(sum,pts)),[point(*p) for p in pts],colors.get(e['faces'][face]['texture'][1:],'#aa7035')))
  for _,pts,c in sorted(faces):d.polygon(pts,c,'#372021')
  icon=icon.crop(icon.getbbox())
 else:
  icon=Image.open(io.BytesIO(get('assets/tnc/textures/'+m['textures']['layer0'][4:]+'.png'))).convert('RGBA')
 size=round(q['size']*56);x=round(960+80*q['x']);y=round(540+80*q['y'])
 im.alpha_composite(icon.resize((size,size),0),(x-size//2,y-size//2))
im.resize((1152,648),1).save(a/'atlas-preview.png')

