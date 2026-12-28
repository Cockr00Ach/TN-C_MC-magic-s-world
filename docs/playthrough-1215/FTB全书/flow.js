function flow(p){
let a=p.nodes,m=new Map(a.map((n,i)=>[n[0],i])),xy=t=>p.pos[t].map((x,i)=>i?x*44:x*48),pts=Object.keys(p.pos),top=Math.min(...pts.map(t=>xy(t)[1]))-70,bot=Math.max(...pts.map(t=>xy(t)[1]))+68,w=Math.max(...pts.map(t=>xy(t)[0]))+175,rank=new Set([p.end]);
for(let i=0;i<10;i++)for(let [x,y] of p.edges)if(rank.has(y)&&x!==p.hub)rank.add(x);
let svg='<svg style="display:block;width:100%;min-width:870px" viewBox="-70 '+top+' '+w+' '+(bot-top)+'"><defs><marker id="tip" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto"><path d="M0 0L10 5L0 10Z" fill="#c9b587"/></marker></defs>';
if(p.id[0]==='M'){
 let [x,y]=xy(p.hub);
 svg+='<g transform="translate('+x+' '+y+')" fill="none" stroke="#e7c27c" opacity=".6"><circle r="64"/><circle r="59"/><circle r="48" stroke-dasharray="2 4"/>';
 for(let j=0;j<8;j++)svg+='<g transform="rotate('+j*45+')"><path d="M-5 -62L0 -74L5 -62L0 -56Z" fill="#997545"/><path d="M-13 -52H13M-10 -55H10 M0 -58L41 41L-58 0Z" opacity=".42"/></g>';
 svg+='</g>'
}
for(let [a,b] of p.edges){
 let [x,y]=xy(a),[u,v]=xy(b),r=rank.has(a),d=r?'#6cbbb9':'#c29858',s=x===u?Math.sign(v-y):0;
 let path=s?'M'+x+' '+(y+(s>0?40:-20))+' V'+(v-(s>0?23:40)):'M'+(x+21)+' '+y+' C'+(u-48)+' '+y+' '+(u-55)+' '+v+' '+(u-28)+' '+v;
 if(r&&x!==u&&y!==v)path='M'+x+' '+(y+40)+' C'+x+' '+(y+62)+' '+u+' '+(v-44)+' '+u+' '+(v-23);
 if(a===p.hub&&b!==p.end)path='M'+x+' '+(y-25)+' Q'+x+' '+v+' '+(u-25)+' '+v;
 svg+='<path d="'+path+'" stroke="'+d+'" stroke-width="2" fill="none" marker-end="url(#tip)"/>'
}
for(let t of pts){
 let [x,y]=xy(t),i=m.get(t),n=a[i],title=n[1],big=t===p.hub||t===p.end,c=t===p.end?'#ffdd82':rank.has(t)?'#8de1d5':'#e6bc78',icon=t===p.end?'♛':big?'✦':rank.has(t)?'✧':/镐|斧|剑/.test(title)?'⚒':/矿|晶|钻|锭/.test(title)?'◆':/火|炎|焰/.test(title)?'♨':'◇';
 let label=({'学会并施放一项同系术式':'同系施法','同一元素完成一次连续施法':'连续施法','虚镜魔核本体碎裂且本人参战':'真镜碎裂','冒险等级达到25':'冒险 Lv.25','冒险等级达到10':'冒险 Lv.10','完成导师的移动施法考核':'移动施法','从黄沙遗庭或锁钟地牢带回一份通关记录':'地牢任选一','在御风将军或磐岳一战获得参战记录':'任一参战','获得本人选定试场的有效入场凭据':'试场凭据','以同系法术完成一次试场仪式':'同系仪式','阿波罗或火山巨龟有效参战':'任选一战','完成无昼圣堂终战':'圣堂终战'})[title]||title;
 svg+='<g class="gem" transform="translate('+x+' '+y+')" onclick="showNode('+i+')" text-anchor="middle" fill="'+c+'"><title>'+esc(title)+'</title>'+(big?'<circle r="26" fill="none" stroke="'+c+'"/>':'')+'<path d="M0 -20L19 -10V10L0 20L-19 10V-10Z" fill="#112933" stroke="'+c+'"/><text y="7" font-size="21">'+icon+'</text><text y="36" style="paint-order:stroke;stroke:#142933;stroke-width:4px" font-size="14">'+esc(label.length>8?label.slice(0,7)+'…':label)+'</text></g>'
}
if(p.hub&&p.id[0]==='M'&&a[m.get(p.hub)][2]==='任一元素'){
 let [x,y]=xy(p.hub);
 svg+='<g pointer-events="none" transform="translate('+x+' '+y+') rotate(35)"><circle r="19" fill="#102631"/><path d="M0 18V-8 M-5 6L0 1L5 6 M-9 -12L-7 -4L0 0L7 -4L9 -12" stroke="#f5ce7f" stroke-width="2.5" fill="none"/><path d="M0 -20L5 -12L0 -5L-5 -12Z" fill="#87f3e2" stroke="#f5ce7f"/></g>'
}
return '<b>'+p.logic+'</b><p><small>金色从左备料，青色从上验职。沿箭头读，点击节点查看详情。　<button onclick="let s=this.parentElement.parentElement.nextElementSibling.firstChild;s.style.width=s.style.width===\'150%\'?\'100%\':\'150%\'">缩放</button></small></p><div style="overflow:auto">'+svg+'</svg></div><small>附页 · 备战与延伸</small><article>'+p.extras.map(t=>'<button onclick="showNode('+m.get(t)+')">'+esc(a[m.get(t)][1])+'</button>').join('')+'</article>'
}
