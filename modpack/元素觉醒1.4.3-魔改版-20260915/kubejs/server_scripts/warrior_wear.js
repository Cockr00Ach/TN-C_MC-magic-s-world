var TncSpecialCap=Java.loadClass('io.wispforest.accessories.api.AccessoriesCapability')
var TncSpecialWeapon=Java.loadClass('com.tnc.tnc.warrior.WarriorWeapons')
var TncSpecialEnemy=Java.loadClass('net.minecraft.world.entity.monster.Enemy')
var TncSpecialBox=Java.loadClass('net.minecraft.world.phys.AABB')
var tncSpecialMap={}
global.tncSpecials.forEach(function(r){tncSpecialMap[r.id]=r})
ServerEvents.tags('item',function(e){
  global.tncSpecials.forEach(function(r){e.add('accessories:'+r.slot,r.id)})
})
ServerEvents.recipes(function(e){
  global.tncSpecials.forEach(function(r){
    var frame=['','minecraft:iron_ingot','minecraft:gold_ingot','minecraft:diamond','minecraft:netherite_scrap'][r.stars]
    var symbols={S:'minecraft:string',F:frame,M:r.material}
    var layout=[' S ','FMF',' F ']
    if (r.stars>=2) {
      symbols.B=global.tncWarStocks[r.stars-1]
      layout=r.stars===2 ? [' S ','FMF','BF '] : [' S ','FMF','BFB']
    }
    if (r.stars===4) {
      symbols.P='kubejs:war_stock_epic'
      layout=[' S ','FMF','BPB']
    }
    e.shaped(r.id,layout,symbols).id(r.id)
  })
})
function tncSpecialAround(p,c,r,ally,act){
  var x=c.x,y=c.y,z=c.z
  var list=p.level.getEntitiesWithin(new TncSpecialBox(x-r,y-r,z-r,x+r,y+r,z+r)), group=[]
  for(var i=0;i<list.size();i++){
    var m=list.get(i)
    if(!m.isLiving() || !m.isAlive() || c.distanceToSqr(m)>r*r) continue
    if(ally ? m.isPlayer() && (p.equals(m)||p.isAlliedTo(m)) : m instanceof TncSpecialEnemy && !p.isAlliedTo(m)) group.push(m)
  }
  group.forEach(function(m){act(m,group.length)})
  return group.length
}
function tncSpecialProc(p,m,mode,e){
  if(!p || !p.isPlayer() || p.isCreative() || p.isSpectator() || !(m instanceof TncSpecialEnemy) || p.isAlliedTo(m)) return
  var cap=TncSpecialCap.get(p)
  if(!cap)return
  var items=cap.getAllEquipped(false), data=p.persistentData, now=p.level.getGameTime(), seen={}
  for(var i=0;i<items.size();i++){
    var r=tncSpecialMap[String(items.get(i).stack().id)]
    if(!r || seen[r.key] || !global.tncWearOk(p,r.id)) continue
    seen[r.key]=true
    var key='tncSpecial_'+r.key
    if(data.getLong(key)>now)continue
    if(!tncSpecialAction(r.key,p,m,mode,e,now,data))continue
    data.putLong(key,now+r.cd*20)
  }
}
function tncSpecialAction(k,p,m,mode,e,now,data){
  function buff(t,id,seconds,amp){t.potionEffects.add('minecraft:'+id,seconds*20,amp)}
  function wave(t){
    var x=t.x-p.x,z=t.z-p.z,d=Math.max(0.1,Math.sqrt(x*x+z*z))
    t.push(x/d,0.22,z/d)
  }
  if(mode==='death' && k==='ember'){
    e.cancel()
    p.setHealth(2)
    buff(p,'fire_resistance',5,0)
  }else if(mode==='kill' && k==='wolf')buff(p,'speed',5,1)
  else if(mode==='hurt'){
    if(k==='snow' && p.isSprinting())tncSpecialAround(p,p,4,false,function(t){buff(t,'slowness',4,2)})
    else if(String(p.getOffhandItem().id)!=='minecraft:shield')return false
    else if(k==='bastion')buff(m,'weakness',4,1)
    else if(k==='banner'||k==='tortoise')tncSpecialAround(p,p,5,true,function(t){
      if(k==='banner')buff(t,'absorption',8,0)
      else buff(t,'resistance',5,1)
    })
    else return false
  }else if(mode==='hit'){
    var w=p.getMainHandItem(), family=TncSpecialWeapon.family(w), f=family?String(family.name()):''
    var direct=e.source.getDirectEntity()
    if(k==='falcon' && direct && String(direct.type)==='minecraft:arrow' && p.distanceToSqr(m)>=144)buff(m,'glowing',8,0)
    else if(!p.equals(direct) || !f || f==='BOW')return false
    else if(k==='swallow' && f==='LONGSWORD')buff(p,'speed',3,1)
    else if(k==='peak' && f==='GREATSWORD')buff(p,'resistance',3,1)
    else if(k==='forge' && f==='HAMMER'){
      var uuid=String(m.getUUID())
      if(data.getLong('tncHammerUntil')<now || String(data.getString('tncHammerMob'))!==uuid){
        data.putLong('tncHammerUntil',now+60)
        data.putString('tncHammerMob',uuid)
        return false
      }
      tncSpecialAround(p,m,4,false,wave)
    }else if(k==='cloud' && f==='SPEAR' && p.distanceToSqr(m)>=9)buff(p,'speed',4,1)
    else if(k==='crescent' && String(w.id)==='tnc:crescent_guandao'){
      if(tncSpecialAround(p,m,4,false,function(t,n){if(n>=3)buff(t,'weakness',5,1)})<3)return false
    }else if(k==='owl'){
      var v=m.getLookAngle()
      if((p.x-m.x)*v.x+(p.z-m.z)*v.z>=0)return false
      buff(m,'blindness',4,0)
    }else if(k==='dragon' && f==='SPEAR')tncSpecialAround(p,m,4,false,wave)
    else if(k==='phoenix' && m.isOnFire())tncSpecialAround(p,m,3,false,function(t){if(!t.equals(m))t.setSecondsOnFire(4)})
    else if(k==='tiger' && (f==='GREATSWORD'||f==='HAMMER')){
      buff(m,'weakness',6,2)
      buff(m,'slowness',6,1)
    }else return false
  }else return false
  return true
}
EntityEvents.hurt(function(e){
  if(e.damage<=0)return
  var a=e.source.getEntity(),t=e.entity
  tncSpecialProc(a,t,'hit',e)
  tncSpecialProc(t,a,'hurt',e)
})
EntityEvents.death(function(e){
  var a=e.source.getEntity(),t=e.entity
  tncSpecialProc(a,t,'kill',e)
  tncSpecialProc(t,a,'death',e)
})
