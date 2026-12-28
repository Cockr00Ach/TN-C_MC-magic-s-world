from pathlib import Path
import json,base64
A=Path('src/main/resources/assets/tnc')
O=Path('questbook/dawn/vineway')
src=(O/'ports.html').read_text(encoding='utf8')
parts={};tex={}
names='jaw_crusher thermal_pitcher root_vat sap_still digest_pool mana_spring life_tree'.split()
for k in names+['jaw_crusher_head','thermal_pitcher_lid']:
 m=json.loads((A/'models/block'/(k+'.json')).read_text())
 for e in m['elements']:
  for f in e['faces'].values():
   t=m['textures'][f['texture'][1:]].split(':')[1]
   f['texture']=t
   tex[t]=base64.b64encode((A/'textures'/(t+'.png')).read_bytes()).decode()
 parts[k]=m['elements']
js=src[src.index('const T=THREE,canvas'):src.index('function turn()')]
doc=src[:src.index('const parts=')].replace('工坊重构 · 机身校样','生根的工坊 · 第二阶段').replace('晶纤仅供比例对照，端口待适配','独立模型展示 · 非游戏截图').replace('静态模型校样','点击暂停动作')
doc+='const parts='+json.dumps(parts)+',pics='+json.dumps(tex)+'\n'+js+"""
let run=true,clock=0,last=0
let labels=['裂颚粉碎机','地热猪笼草','灵质调和釜','药性分馏器','魔力消化池','回魔温泉']
Object.keys(parts).slice(0,6).forEach((name,i)=>{
 let g=new T.Group();roots.push(g);s.add(g);g.position.set((i%3-1)*40,i<3?17:-18,0);g.scale.setScalar(1.38)
 build(g,name,[0,0,0])
 let l=document.createElement('span');l.textContent=labels[i];l.style.left=((i%3+.5)*100/3)+'%';l.style.top=(i<3?46:95)+'%';canvas.parentElement.append(l)
})
let jaw=new T.Group(),lid=new T.Group()
roots[0].add(jaw);roots[1].add(lid)
build(jaw,'jaw_crusher_head',[0,1,4]);jaw.position.set(0,-1,-4);build(lid,'thermal_pitcher_lid',[0,-4,4]);lid.position.set(0,4,-4)
rx=.29;ry=-.47
canvas.onpointerdown=e=>canvas.setPointerCapture(e.pointerId)
canvas.onpointermove=e=>{if(e.buttons){ry+=e.movementX*.012;rx+=e.movementY*.012}}
let button=document.createElement('button');button.textContent='暂停动作';document.querySelector('header').append(button)
button.onclick=()=>{run=!run;button.textContent=run?'暂停动作':'继续演示'}
function frame(t){
 if(run)clock+=(t-last)/1000;last=t
 for(let g of roots)g.rotation.set(rx,ry,0)
 const time=clock%6
 jaw.rotation.x=-.60+.55*(Math.max(0,1-Math.abs(time-2.4)*2.3)+Math.max(0,1-Math.abs(time-4.2)*2.3))
 lid.rotation.x=-.34*(1-Math.min(1,clock%12,12-clock%12))
 draw();requestAnimationFrame(frame)
}
frame(0)
</script>"""
(O/'roots.html').write_text(doc,encoding='utf8')

pair=doc.replace('Object.keys(parts).slice(0,6)','Object.keys(parts).slice(0,2)').replace('(i%3-1)*40,i<3?17:-18','(i-.5)*56,0').replace('setScalar(1.38)','setScalar(2.85)').replace('(i%3+.5)*100/3','(i+.5)*50').replace('i<3?46:95','90').replace('rx=.29;ry=-.47','rx=.25;ry=.46').replace('生根的工坊 · 第二阶段','裂颚与酸囊 · 传动校样')
(O/'pair.html').write_text(pair,encoding='utf8')

garden=doc.replace('Object.keys(parts).slice(0,6)',";['root_vat','sap_still','life_tree','digest_pool','mana_spring']").replace("labels[i]","['灵质调和釜','药性分馏器','生命之树','魔力消化池','回魔温泉'][i]").replace('(i%3-1)*40','i<3?(i-1)*40:(i-3.5)*42').replace('(i%3+.5)*100/3','i<3?(i+.5)*100/3:50+(i-3.5)*35').replace('roots[0].add(jaw);roots[1].add(lid)','').replace("document.querySelector('header').append(button)","").replace('点击暂停动作','机身校样').replace('rx=.29;ry=-.47','rx=.29;ry=.51').replace('setScalar(1.38)','setScalar(1.57)')
(O/'garden.html').write_text(garden,encoding='utf8')

