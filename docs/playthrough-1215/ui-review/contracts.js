function contracts(){
 const tiers=['全部','初级','中级','高级','特级'];
 const kinds=['全部',...new Set(DATA.orders.map(row=>row['类型']))];
 const shown=DATA.orders.filter(o=>(state.contractTier==='全部'||state.contractTier===o['档位'])&&(state.contractKind==='全部'||state.contractKind===o['类型']));
 const current=shown.find(o=>o['编号']===state.contractId)||shown[0];
 const line=(str)=>escapeHTML(str);
 const list=shown.map(row=>{
   const selected=row===current;
   return '<button class="order-row '+(selected?'on':'')+'" data-contract-id="'+row['编号']+'"><span class="order-sigil">'+icon(row['图标'])+'</span><span class="order-names"><strong>'+line(row['委托'])+'</strong><small>'+line(row['地点'])+'</small></span><span class="order-kind">'+line(row['类型'])+'</span></button>';
 }).join('');
 const detail=current?'<article class="order-paper"><div class="scroll-frame"><div class="scroll-pane"><div class="detail-lead" style="--lead-art:url('+DATA.art[current['类型']==='首领'?'forge':'library']+');--magic-glow:#845e3895">'+scrollCorners+'<div class="overline">'+line(current['档位'])+' · '+line(current['类型'])+'　/　委托人 '+line(current['委托人'])+'</div><h2>'+line(current['委托'])+'</h2><p>'+line(current['地点'])+'　·　'+line(current['节奏'])+'</p><span class="seal">'+icon(current['图标'])+'</span></div></div></div><div class="order-objective"><span>要做的事</span><p>'+line(current['目标'])+'</p></div><div class="order-stats">'+[['冒险经验','冒险经验'],['协会声望','协会声望'],['铜','铜币']].map(([field,label])=>'<div><strong>'+line(current[field])+'</strong><span>'+label+'</span></div>').join('')+'</div><div class="order-drops"><span>酒馆另付</span><strong>'+line(current['物品报酬'])+'</strong></div><div class="order-origin"><span>设计备注</span><p>'+line(current['来源与备注'])+'</p></div></article>':'<article class="order-paper order-empty">当前筛选下没有委托。</article>';
 return '<section class="board"><header class="boardhead"><div><div class="eyebrow">云溪界 · 冒险者协会</div><h1>酒馆委托目录</h1></div><div class="board-switch"><button data-go="bosses">查看 Boss 分级 →</button></div></header><div class="boardfilter"><span class="boardlabel">档位</span>'+tiers.map(t=>'<button data-contract-tier="'+t+'" class="'+(t===state.contractTier?'on':'')+'">'+t+'</button>').join('')+'</div><div class="boardfilter secondary"><span class="boardlabel">工作</span>'+kinds.map(k=>'<button data-contract-kind="'+k+'" class="'+(k===state.contractKind?'on':'')+'">'+k+'</button>').join('')+'</div><div class="boardbody"><aside class="boardlist"><div class="board-count">'+shown.length+' 份委托</div>'+list+'</aside>'+detail+'</div></section>';
}


function bossRoster(){
 const tiers=['全部','初级','中级','高级','特级','剧情与场景'];
 const rankCount=r=>DATA.bosses.filter(o=>o['档位']===r&&o['入口建议']!=='剧情与场景').length;
 const sceneCount=DATA.bosses.filter(o=>o['入口建议']==='剧情与场景').length;
 const show=DATA.bosses.filter(o=>state.bossTier==='全部'||(state.bossTier==='剧情与场景'?o['入口建议']===state.bossTier:o['档位']===state.bossTier&&o['入口建议']!=='剧情与场景'));
 const rankOrder=o=>tiers.indexOf(o['入口建议']==='剧情与场景'?'剧情与场景':o['档位']);
 const tr=show.sort((a,b)=>rankOrder(a)-rankOrder(b)).map(o=>'<tr><td><strong>'+escapeHTML(o['名称'])+'</strong><small>'+escapeHTML(o['实体ID'])+'</small></td><td>'+escapeHTML(o['档位'])+'</td><td>'+escapeHTML(o['入口建议'])+'</td><td>'+escapeHTML(o['地点与考核'])+'</td></tr>').join('');
 return '<section class="board"><header class="boardhead"><div><div class="eyebrow">协会 · 讨伐档案</div><h1>Boss 分级</h1></div><div class="board-switch"><button data-go="contracts">← 返回委托目录</button></div></header><div class="boardfilter secondary"><span class="boardlabel">档位</span>'+tiers.map(t=>'<button data-boss-tier="'+t+'" class="'+(t===state.bossTier?'on':'')+'">'+t+' '+(t==='全部'?DATA.bosses.length:t==='剧情与场景'?sceneCount:rankCount(t))+'</button>').join('')+'</div><div class="boss-scroll"><table class="boss-table"><thead><tr><th>首领</th><th>档位</th><th>入口</th><th>委托设计</th></tr></thead><tbody>'+tr+'</tbody></table></div></section>';
}
