const scrollCorners='<span class="scroll-corners" aria-hidden="true"><i></i><i></i><i></i><i></i></span>';
const starterPositions=[[12,57],[37,46],[55,72],[58,29],[31,82],[85,51]];
const layouts = [
  [[14,54],[34,45],[50,29],[48,70],[68,45],[65,76],[85,50]],
  [[15,57],[38,34],[43,69],[62,48],[61,26],[66,72],[84,46]],
  [[15,61],[36,50],[51,26],[49,77],[67,48],[69,72],[86,57]]
];
function currentMap(){
 const path=paths[state.path], chapter=path.tiers[state.stage], cluster=layouts[chapter.layout];
 const starter=state.path===0&&state.stage===0;
 const groups=[...chapter.steps,chapter.ending].map((step,i)=>{
  const [x,y]=starter?starterPositions[i]:i===chapter.steps.length?cluster.at(-1):cluster[i];
  return {...step,x,y,final:i===chapter.steps.length};
 });
 return {path,chapter,groups,starter};
}
function nodeConnections(nodes,pathIndex,stageIndex){
 const last=nodes.length-1;
 if(pathIndex===0&&stageIndex===0)return [[0,1],[0,2],[0,3],[1,last],[2,last],[3,last],[0,4,true]];
 if(pathIndex===5&&stageIndex===0)return [[0,1],[1,2],[2,3],[2,4],[3,last],[4,last]];
 if(pathIndex===5&&stageIndex===2)return [[0,1,true],[0,2,true],[0,last]];
 const links=[[0,1],[1,last]];
 for(let i=2;i<last;i++)links.push([0,i,true],[i,last,true]);
 return links;
}
function atlas(){
 const {path,chapter,groups,starter}=currentMap(), current=groups[state.node]||groups[0];
 const role=state.path<2, category=starter?'水系示例 · 材料路线':role?'职业进阶':'独立进阶';
 const names={item:'取得物品',trial:'晋升试炼 · 待制作',checked:'已有物品 · 需接数据判定',gap:'待补设计',material:'升级材料 · 提案',optional:'可选饰品',upgrade:'收集齐备 · 交付升阶'};
 const pathTabs=paths.map((r,i)=>'<button data-path="'+i+'" class="'+(i===state.path?'on':'')+'">'+icon(r.icon)+r.name+'</button>').join('');
 const rankTabs=path.tiers.map((r,i)=>'<button data-stage="'+i+'" class="'+(i===state.stage?'on':'')+'"><span class="dot"></span>'+r.title+'</button>').join('');
 const level=state.obtained.size;
 const nodes=groups.map((n,i)=>{
   const mark=state.obtained.has(n.name)?'ticked ':'';
   return '<button data-node="'+i+'" data-kind="'+n.kind+'" class="path-node '+(n.final?'end ':i===0?'first ':'')+(n.kind==='optional'?'optional ':'')+mark+(i===state.node?'on':'')+'" style="left:'+n.x+'%;top:'+n.y+'%;'+(n.color?'--node-color:'+n.color+';--node-glow:'+n.glow:'')+'" aria-label="'+n.name+'"><span class="orb">'+icon(n.key)+'<span class="ready-mark" aria-label="已收集">✓</span></span><b>'+n.name+'</b>'+(n.source?'<small>'+n.source+'</small>':n.final?'<small>'+(starter?'二阶成品 · 待晋升':role?'本章结尾':'阶段成果')+'</small>':'')+'</button>';
 }).join('');
 let detail='';
 if(current.kind==='material'){
   detail='<div class="item-parchment">'+current.source+'</div><button class="btn" data-obtain="'+current.name+'">'+(state.obtained.has(current.name)?'撤回收集预览':'模拟收集')+'</button>';
 }else if(current.kind==='upgrade'){
   detail='<div class="item-parchment" aria-live="polite">'+(level===3?'3 / 3 · 可回制杖屋交付':'已收集 '+level+' / 3 类材料')+'</div><div class="material-list">'+groups.filter(n=>n.kind==='material').map(n=>'<span>'+icon(n.key)+n.name+'<strong'+(state.obtained.has(n.name)?' aria-label="已收集">✓':'>待收集')+'</strong></span>').join('')+'</div><details class="promotion-review"><summary>领杖后 · 申请勇者晋升</summary><p>暂拟任选导师试炼或委托实地见证。带结果回导师处确认职称。</p></details>';
 }else{
   const note=current.kind==='item'?'点开详情查看获取方式。':current.kind==='gap'?'定稿前保留在设计清单。':current.kind==='optional'?'随时可以补做。':'采用服务器判定。';
   detail='<div class="detailtype"><strong>'+(current.final?'章节结尾':current.kind==='item'?'实物里程碑':'实现状态')+'</strong><span>'+note+'</span></div>';
 }
 return '<div style="--accent:'+path.color+'"><div class="career-head"><div><div class="eyebrow">起源奇迹 · FTB</div><h1>成长路线</h1></div><nav class="path-tabs" aria-label="成长路线">'+pathTabs+'</nav></div><nav class="rankrow" aria-label="当前路线阶段">'+rankTabs+'</nav><div class="mapwrap"><div class="map-scroll"><div class="career-map '+(starter?'mage-preview':'')+'" style="--map-picture:url('+DATA.art[path.art]+')"><div class="mapart"></div><canvas class="lattice" aria-hidden="true"></canvas><div class="mapintro"><div class="eyebrow">'+category+'</div><h2>'+chapter.title+'</h2><div class="small">'+chapter.subtitle+'</div></div>'+nodes+'<div class="maplegend">'+(starter?'金 · 委托　　青 · 探索　　紫 · 地下城　　┄ 饰品支线':'◆ 阶段主路　┄ 可选准备　　虚线框 · 待补设计')+'</div></div></div><aside class="mapdetail"><div class="eyebrow">'+names[current.kind]+'</div><div style="margin-top:17px">'+icon(current.key)+'</div><h2>'+current.name+'</h2><p>'+current.detail+'</p>'+detail+'</aside></div></div>';
}
function mesh(canvas){
 const {path,groups}=currentMap(), [c,w,h]=canvasContext(canvas);
 const origin=canvas.getBoundingClientRect();
 const orbs=Array.from(canvas.parentElement.querySelectorAll('.path-node .orb'), orb=>{
   const r=orb.getBoundingClientRect();
   return [r.left-origin.left+r.width/2,r.top-origin.top+r.height/2];
 });
 const point=n=>orbs[groups.indexOf(n)];
 const [ex,ey]=point(groups.at(-1)), glow=c.createRadialGradient(ex,ey,18,ex,ey,180);
 glow.addColorStop(0,'#e8ca8155');glow.addColorStop(1,'#e8ca8100');
 c.fillStyle=glow;c.fillRect(0,0,w,h);
 for(const r of [58,65,88]){
  c.beginPath();c.strokeStyle='#e8d29c4d';c.lineWidth=.7;c.setLineDash(r===88?[5,8]:[]);c.arc(ex,ey,r,0,Math.PI*2);c.stroke();
 }
 for(let i=0;i<28;i++){
  const a=i*Math.PI/14, r=i%7===0?100:92;
  c.setLineDash([]);c.beginPath();c.moveTo(ex+Math.cos(a)*87,ey+Math.sin(a)*87);c.lineTo(ex+Math.cos(a)*r,ey+Math.sin(a)*r);c.stroke();
 }
 for(const [a,b,optional] of nodeConnections(groups,state.path,state.stage)){
  const [x,y]=point(groups[a]), [u,v]=point(groups[b]), dx=u-x;
  const branch=groups[b].color||groups[a].color;
  c.beginPath();c.moveTo(x,y);c.bezierCurveTo(x+dx*.43,y,x+dx*.6,v,u,v);
  c.setLineDash(optional?[4,6]:[]);c.strokeStyle=optional?'#d7aed095':branch?branch+'cf':'#dec58f';c.lineWidth=optional?1:1.65;c.stroke();
  if(!optional){c.save();c.translate((x+u)/2,(y+v)/2);c.rotate(Math.PI/4);c.fillStyle=branch||'#f4d99e';c.fillRect(-2,-2,4,4);c.restore();}
 }
}
const commissionPreview=[
 ['iron_sword','路灯下的脚步','酒馆委托栏 · 已接取','清理路边的僵尸','让晚归的人安心。','云溪界 · 酒馆委托栏','75 铜 · 80 经验',{done:3,total:6,status:'进行中'}],
 ['map','黄沙勘路','酒馆委托栏 · 已达成','回酒馆交付勘路记录','记录黄沙遗庭 3 次真实下层经历。','云溪界 · 酒馆委托栏','120 铜 · 130 经验',{done:3,total:3,status:'待交付'}]
];
function book(){
 const page=journal[state.tab], list=state.tab==='jobs'?commissionPreview:page.list;
 const entry=list[state.line], job=entry[7], active=state.tracked===entry[1];
 const action=state.tab==='titles'?'预览佩戴':state.tab==='rank'?'查看办理地点':job?.done===job?.total&&job?'标记交付地点':'追踪此任务';
 const art=state.tab==='story'?'library':state.tab==='field'?'field':state.tab==='jobs'?'forge':'library';
 const tag={story:'主线剧情',field:'当前引导',jobs:job?.status,rank:'身份与职称',titles:'个人称号'}[state.tab];
 const ink={story:'#704c8a8e',field:'#407c8e98',jobs:'#85734d99',rank:'#7c594a98',titles:'#7053988e'}[state.tab];
 const leftTitle={story:'旅途正文',field:'当前指引',jobs:'已接委托',rank:'协会身份',titles:'已见称号'}[state.tab];
 return '<div class="bookhead"><div><div class="eyebrow">WHISPER · 旅途记录</div><h1>冒险手册</h1></div><nav class="tabs">'+Object.entries(journal).map(([k,v])=>'<button data-tab="'+k+'" class="'+(state.tab===k?'on':'')+'">'+v.label+'</button>').join('')+'</nav></div><div class="book"><aside class="paperleft"><div class="label">'+(state.tab==='field'?'云溪实地研习':page.label)+'</div><h2>'+leftTitle+'</h2>'+list.map((e,i)=>'<button data-line="'+i+'" class="entry '+(i===state.line?'on':'')+'">'+icon(e[0])+'<span>'+e[1]+'</span>'+(e[7]?'<small>'+e[7].done+'/'+e[7].total+'</small>':'<span aria-hidden="true">›</span>')+'</button>').join('')+(job?'<p class="note">显示在酒馆已接取的订单。</p>':'')+'</aside><article class="paperright"><div class="scroll-frame"><div class="scroll-pane"><div class="detail-lead" style="--lead-art:url('+DATA.art[art]+');--magic-glow:'+ink+'">'+scrollCorners+'<div class="overline">'+tag+'　·　'+entry[2].split(' · ')[0]+'</div><h2>'+entry[1]+'</h2><p>'+entry[4]+'</p><span class="seal">'+icon(entry[0])+'</span></div></div></div><div class="detail-sheet"><div class="active-step"><small>'+((job&&job.done===job.total)?'等待交付':'当前目标')+'</small><strong>'+entry[3]+'</strong></div>'+(job?'<div class="job-progress" aria-label="委托进度"><b style="width:'+job.done/job.total*100+'%"></b></div>':'')+'<div class="task-meta"><div><small>地点</small>'+entry[5]+'</div><div><small>'+(job?'报酬':state.tab==='rank'?'条件':'完成记录')+'</small>'+entry[6]+'</div></div><div class="detail-footer"><button class="btn" data-track>'+(active?'取消追踪':action)+'</button><p class="note" aria-live="polite">'+(active?'已选中「'+entry[1]+'」':job&&job.done===job.total?'在委托栏领取报酬。':'')+'</p></div></div></article></div>';
}

