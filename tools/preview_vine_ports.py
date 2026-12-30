from pathlib import Path
import json,base64
a=Path('src/main/resources/assets/tnc')
out=Path('questbook/dawn/vineway')
lib=Path('art/dawn-machines/index.html').read_text(encoding='utf8').split('<script>',1)[1].split('\nconst models=')[0]
models={}
textures={}
for name in ['mana_sawmill','mana_pulp_press','meal_dryer','mana_extractor','mist_loom']+['fiber_'+tier+'_thread_'+d for tier in ('mana','radiant','star') for d in 'core east west up down south north'.split()]:
 m=json.loads((a/'models/block'/(name+'.json')).read_text())
 if name=='mana_sawmill':m['elements']+=json.loads((a/'models/block/mana_sawmill_blade.json').read_text())['elements']
 for e in m['elements']:

  for f in e['faces'].values():
   t=m['textures'][f['texture'][1:]].split(':')[1]
   f['texture']=t
   textures[t]=base64.b64encode((a/'textures'/(t+'.png')).read_bytes()).decode()
 models[name]=m['elements']
html="""<!doctype html><meta charset=utf-8><title>晶纤 · 端口校样</title>
<style>body{background:radial-gradient(ellipse at center,#213836,#0a1219);color:#f4dba3;text-align:center;margin:0;font:16px serif}header{padding:24px 0 10px;font-size:26px;letter-spacing:5px}button{background:none;color:#a6c3ba;border:1px solid #49605a;padding:7px 15px;cursor:pointer}button.on{color:#172320;background:#dbbd82}canvas{display:block;width:100%;touch-action:none;cursor:grab}section{position:relative}span{position:absolute;transform:translateX(-50%);pointer-events:none}small{color:#91c6be}</style>
<header>工坊重构 · 机身校样</header><div id=tiers></div><div id=dirs></div><section><canvas></canvas></section><small>拖动旋转　·　静态模型校样　·　晶纤仅供比例对照，端口待适配</small>
<script>"""+lib+'\nconst parts='+json.dumps(models)+',pics='+json.dumps(textures)+"""
const T=THREE,canvas=document.querySelector('canvas'),r=new T.WebGLRenderer({canvas,antialias:true,alpha:true}),s=new T.Scene(),cam=new T.OrthographicCamera(-60,60,36,-36,.1,300)
r.setSize(1800,1080,false);cam.position.z=120
s.add(new T.AmbientLight(0xffffff,1.55))
const sun=new T.DirectionalLight(0xfff1dd,2.3);sun.position.set(5,10,6);s.add(sun)
function draw(){r.render(s,cam)}
const mats={},loader=new T.TextureLoader()
for(let [key,data] of Object.entries(pics)){
 let tex=loader.load('data:image/png;base64,'+data,draw);tex.colorSpace=T.SRGBColorSpace;tex.magFilter=tex.minFilter=T.NearestFilter
 mats[key]=new T.MeshLambertMaterial({map:tex,alphaTest:.1})
}
let roots=[],tier=0,dir=0,rx=.40,ry=-.6
const dirsList='east west up down south north'.split(' '),off=new T.MeshBasicMaterial({visible:false})
function build(g,key,shift){
 for(let e of parts[key]){
 let size=e.to.map((v,i)=>v-e.from[i]),box=new T.BoxGeometry(...size),uv=box.attributes.uv
 let materials=dirsList.map((d,i)=>{
 let f=e.faces[d];if(!f)return off
 if(f.rotation===90){let old=Array.from(uv.array.slice(i*8,i*8+8));for(let j=0;j<4;j++)uv.setXY(i*4+j,old[2*j+1],1-old[2*j])}
 let [u,v,x,y]=f.uv||[0,0,16,16]
 for(let j=i*4;j<i*4+4;j++)uv.setXY(j,(u+(x-u)*uv.getX(j))/16,1-(v+(y-v)*(1-uv.getY(j)))/16)
 return mats[f.texture]})
 let mesh=new T.Mesh(box,materials);mesh.position.set(...size.map((v,i)=>e.from[i]+v/2-8+shift[i]));if(e.rotation){mesh.rotation[e.rotation.axis]=e.rotation.angle*Math.PI/180}g.add(mesh)
 }}
function turn(){for(let g of roots)g.rotation.set(rx,ry,0);draw()}
function show(){
 for(let g of roots){s.remove(g);g.children.forEach(m=>m.geometry.dispose())}roots=[]
 let wire='fiber_'+['mana','radiant','star'][tier]+'_thread_',shift=[0,0,0];shift[dir>>1]=dir%2?-16:16
 Object.keys(parts).slice(0,5).forEach((key,i)=>{
 let g=new T.Group();roots.push(g);s.add(g);g.position.set(i<3?40*(i-1):44*(i-3.5),i<3?17:-18,0)
 build(g,key,[0,0,0]);if(wires){build(g,wire+'core',shift);build(g,wire+dirsList[dir^1],shift)}
 });turn()
}
;['魔导锯台','纸皮压机','远行烘食器','魔力剥离台','雾纱织机'].forEach((n,i)=>{let l=document.createElement('span');l.textContent=n;l.style.left=(i<3?(i+.5)*100/3:50+44*(i-3.5)/1.2)+'%';l.style.top=(i<3?46:95)+'%';canvas.parentElement.append(l)})
function menu(id,labels,set){let p=document.getElementById(id);labels.split(' ').forEach((n,i)=>{let b=document.createElement('button');b.textContent=n;p.append(b);b.onclick=()=>{for(let x of p.children)x.className='';b.className='on';set(i);show()};if(!i)b.className='on'})}
let wires=false;menu('tiers','仅机身 青辉 霞金 虹星',i=>{wires=i>0;tier=i-1});menu('dirs','东 西 上 下 南 北',i=>{dir=i;ry=[-.64,.64,-.6,-.6,.7,2.45][i];rx=i===3?-.6:.43})
canvas.onpointerdown=e=>canvas.setPointerCapture(e.pointerId);canvas.onpointermove=e=>{if(e.buttons){ry+=e.movementX*.012;rx+=e.movementY*.012;turn()}};show()
</script>"""
(out/'ports.html').write_text(html,encoding='utf8')



# Single-machine inspection, with the same geometry as the live renderer.
stock=json.loads((a/'models/block/mana_sawmill_stock.json').read_text())['elements']
for e in stock:
 for f in e['faces'].values():f['texture']='block/dawn_foundry'
detail=html[:html.index('function turn()')]+"""
parts.stock="""+json.dumps(stock)+"""
document.querySelector('header').textContent='魔导锯台 · 机身与进料'
document.querySelector('small').textContent='拖动旋转　·　按住暂停　·　实际导出模型离线演示'
let root=new T.Group(),cut=new T.Group(),log=new T.Group()
s.add(root);root.add(cut,log)
parts.disc=parts.mana_sawmill.splice(-21)
build(root,'mana_sawmill',[0,0,0]);build(cut,'disc',[0,-.25,0]);cut.position.y=.25
build(log,'stock',[0,0,0])
for(let k of ['core','south'])build(root,'fiber_mana_thread_'+k,[0,0,-16])
root.scale.setScalar(3.15);root.position.set(-6,-3,0)
rx=.38;ry=-.54
let phase=0,last=0,held=false
canvas.onpointerdown=e=>{held=true;canvas.setPointerCapture(e.pointerId)}
canvas.onlostpointercapture=()=>held=false
canvas.onpointermove=e=>{if(held){ry+=e.movementX*.012;rx+=e.movementY*.012}}
function frame(t){
 if(!held)phase=(phase+t-last)%5000
 last=t;cut.rotation.z=-Math.min(phase,4000)*Math.PI/250
 log.visible=phase<4000;log.position.x=phase*.0026
 root.rotation.set(rx,ry,0);draw();requestAnimationFrame(frame)
}
frame(0)
</script>"""
(out/'saw.html').write_text(detail,encoding='utf8')

strip=html[:html.index('function turn()')]+'''
document.querySelector('header').textContent='三阶晶纤 · 晶芯与绕线轴'
document.querySelector('small').textContent='左侧为线轴，右侧为连续两节晶纤'
let all=[]
;['mana','radiant','star'].forEach((tier,i)=>{
 let key='fiber_'+tier+'_thread_',g=new T.Group(),spool=new T.Group()
 for(let x of [-8,8])for(let d of ['core','east','west'])build(g,key+d,[x,0,0])
 build(spool,'item'+tier,[0,0,0]);s.add(g,spool);all.push(g)
 g.position.set(12,22-i*22,0);g.scale.setScalar(2.25);g.rotation.set(.39,-.23,0)
 spool.position.set(-37,22-i*22,0);spool.scale.setScalar(1.23);spool.rotation.set(.36,.48,-.45)
});draw()
</script>'''
for tier in ('mana','radiant','star'):
 m=json.loads((a/'models/item'/(tier+'_thread.json')).read_text())
 for e in m['elements']:
  for f in e['faces'].values():f['texture']='block/filigree_'+tier
 strip=strip.replace('const parts={','const parts={'+json.dumps('item'+tier)+':'+json.dumps(m['elements'])+',')
(out/'fibers.html').write_text(strip,encoding='utf8')
