function chart(p){
const xy=t=>[500+p.pos[t][0]*55,350+p.pos[t][1]*55];
let s='<svg viewBox="0 0 1000 720" style="width:100%;display:block" text-anchor="middle">';
if(p.id.startsWith('M')&&p.pos['主4'][0]==-4||p.id==='M7'){
for(const r of [115,175,190,202])s+='<circle cx="280" cy="350" r="'+r+'" fill="none" stroke="#caa669" opacity=".43"/>';
for(let i=0;i<8;i++)s+='<path d="M280 162 L413 483 L92 350 Z M273 140 L280 123 L287 140 Z" transform="rotate('+i*45+' 280 350)" fill="none" stroke="#ccaf77" opacity=".25"/>'
}
for(let [a,b] of p.edges){let [x,y]=xy(a),[u,v]=xy(b);s+='<path d="M'+x+' '+y+' L'+u+' '+v+'" stroke="#bb995a" opacity=".72" stroke-width="2" stroke-dasharray="5 4"/>'}
p.nodes.forEach(([a,b,c],i)=>{let [x,y]=xy(a),col=a[0]==='旁'?'#97e6dd':a[0]==='材'?'#ffbd89':'#f8d38a';
s+='<g transform="translate('+x+' '+y+')" style="cursor:pointer" onclick="showNode('+i+')"><title>'+esc(b)+'</title><circle r="22" fill="#0c2029" stroke="'+col+'"/><path d="M0 -27L27 0 0 27 -27 0Z" stroke="'+col+'" fill="none"/><text y="5" fill="'+col+'">'+a+'</text><text y="44" fill="'+col+'" font-size="15" stroke="#10252d" stroke-width="4" paint-order="stroke">'+esc(b.length>7?b.slice(0,6)+'…':b)+'</text></g>'})
return s+'</svg>'}
