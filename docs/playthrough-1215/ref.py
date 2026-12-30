from pathlib import Path
import re,json
out=[]
def get(r,s,default=''):
 m=re.search(r,s,re.M);return m[1] if m else default
def clean(t):return re.sub('[&§][a-fA-F0-9klmnor]','',t)
for pack,path in [('愚者','D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions/愚者'),('落幕曲 1.6.4','D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions/Closing Song1.6.4'),('香草纪元 2.6.0','D:/龙之冒险/PCL/香草纪元：食旅纪行 Release2.6.0/overrides')]:
 d=Path(path)/'config/ftbquests/quests'
 groups=dict(re.findall(r'id: "(\w+)", title: "([^"]+)"',(d/'chapter_groups.snbt').read_text('utf8')))
 for f in (d/'chapters').glob('*.snbt'):
  s=f.read_text('utf8');g=clean(groups.get(get(r'^\tgroup: "(\w+)"',s),'未分组'))
  if pack.startswith('香草') or g=='主线':
   a=[];q=get(r'^\tquests: \[([\s\S]*?)\n\t\}?\]',s)
   for t in re.split(r'\n\t\t\{\s*\n',q):
    def prop(k):return get('^\\t+'+k+r': "?([^"\n]+)',t)
    id=get(r'^\t{2,3}id: "(\w+)"',t)
    if not id:continue
    title=clean(get(r'^\t{2,3}title: "(.+)"',t) or get(r'(?:item|entity|structure|id|icon): "([\w.-]+:[^"]+)"',t) or prop('type') or id)
    a.append([id,title,float(prop('x').rstrip('d') or 0),float(prop('y').rstrip('d') or 0),re.findall(r'"(\w{16})"',get(r'dependencies: \[([^\]]*)',t))])
   out.append([pack,g,int(get(r'order_index: (\d+)',s,'0')),clean(get(r'^\ttitle: "(.*)"',s,f.stem)),a,str(f)])
   if not a or g in ('主线','冒险之旅'):print(g,out[-1][3],len(a),s.count('\tx: '),sum(len(n[4]) for n in a))
out.sort(key=lambda p:(p[0],0 if p[1] in ('主线','冒险之旅') else 1,p[1],p[2]))
print(len(out))
D=Path('docs/playthrough-1215')
(D/'三包主线对照.html').write_text((D/'对照模板.html').read_text('utf8').replace('DATASET',json.dumps(out,ensure_ascii=False).replace('</','<\\/')),'utf8')
