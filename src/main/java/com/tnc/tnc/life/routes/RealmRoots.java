package com.tnc.tnc.life.routes;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.*;
import net.minecraft.world.level.saveddata.SavedData;
import com.tnc.tnc.arcana.ArcanaRealms;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.life.routes.RouteContent.item;

/** A dimension owns its victory. Only loaded anchors can grant a provisional field. */
public final class RealmRoots extends SavedData {
    private boolean restored;
    boolean qualified;
    long sunCharge;
    BlockPos testSite;
    private final Map<BlockPos,Long> fields=new HashMap<>();
    private final Map<BlockPos,Trial> trials=new HashMap<>();
    private static final class Trial {
        final UUID owner;
        long next;
        int input,seconds;
        Trial(UUID owner,long start){this.owner=owner;next=start+20;}
    }
    static RealmRoots get(ServerLevel l){
        return l.getDataStorage().computeIfAbsent(RealmRoots::read,RealmRoots::new,"tnc_realm_roots");
    }
    static RealmRoots read(CompoundTag t){
        var d=new RealmRoots();d.restored=t.getBoolean("Restored");d.qualified=t.getBoolean("Qualified");
            d.sunCharge=Math.max(0,Math.min(StarEngine.LIMIT,t.getLong("SolarCharge")));
            if(t.contains("Site"))d.testSite=BlockPos.of(t.getLong("Site"));return d;
    }
    @Override public CompoundTag save(CompoundTag tag){tag.putBoolean("Restored",restored);tag.putBoolean("Qualified",qualified);
        tag.putLong("SolarCharge",sunCharge);if(testSite!=null)tag.putLong("Site",testSite.asLong());return tag;}
    public static boolean awakened(ServerLevel l){return ArcanaRealms.barren(l)&&get(l).restored;}
    static boolean both(ServerLevel l){
        var s=l.getServer();var nether=s.getLevel(Level.NETHER);var end=s.getLevel(Level.END);
        return nether!=null&&end!=null&&awakened(nether)&&awakened(end);
    }
    public static boolean powered(ServerLevel l,BlockPos b){
        var d=get(l);if(d.restored)return true;
        for(var entry:d.fields.entrySet())if(entry.getValue()>l.getGameTime()&&entry.getKey().distSqr(b)<=16384
                &&l.hasChunkAt(entry.getKey())&&l.getBlockEntity(entry.getKey()) instanceof RouteNodeEntity n&&n.kind()==RouteKind.WORLD_ROOT)return true;
        return false;
    }
    public static boolean isolated(ServerLevel l,BlockPos prism){
        return get(l).trials.keySet().stream().anyMatch(b->b.distSqr(prism)<=176*176);
    }
    public static void born(ServerLevel l,RouteNodeEntity source,int amount,boolean monster){
        if(amount<=0||source.owner==null)return;
        if(!monster&&ArcanaRealms.barren(l)){
            RouteProgress.awardOwner(l,source.owner,"realm/garden");
            if(l.dimension()==Level.END&&ArcanaRealms.prismPowered(l,source.getBlockPos()))RouteProgress.awardOwner(l,source.owner,"realm/first_bud");
        }
        if(ArcanaRealms.barren(l)){
            for(var e:get(l).trials.entrySet()){
                var t=e.getValue();
                if(!source.owner.equals(t.owner)||source.getBlockPos().distSqr(e.getKey())>16384)continue;
                int used=Math.min(16-t.input,amount);
                if(used>0&&source.spend(used)){t.input+=used;amount-=used;}
                break;
            }
        }
        if(!monster||amount<=0)return;
        for(var side:Direction.values()){
            var b=source.getBlockPos().relative(side);
            if(!l.hasChunkAt(b)||!(l.getBlockEntity(b) instanceof RouteNodeEntity press)||press.kind()!=RouteKind.PULSE_PRESS
                ||!press.mayUseOwner(source.owner)||FlowFuse.open(press)||CrownTrial.active(press)||!batch(press))continue;
            var tag=press.getPersistentData();
            int got=Math.min(amount,1500-tag.getInt("MonsterFresh"));
            if(got>0&&source.spend(got)){tag.putInt("MonsterFresh",tag.getInt("MonsterFresh")+got);press.setChanged();break;}
        }
    }
    static boolean batch(RouteNodeEntity n){
        return n.inventory.getItem(0).is(item("star_marrow"))&&n.inventory.getItem(1).is(item("pulse_core"))&&n.inventory.getItem(2).isEmpty();
    }
    static boolean forge(ServerLevel l,RouteNodeEntity n){
        if(!batch(n))return false;
        var t=n.getPersistentData();int stored=t.getInt("MonsterFresh"),paid=t.getInt("MonsterWork");
        var out=n.inventory.getItem(4);
        if(!out.isEmpty()&&(!out.is(item("fiend_core"))||out.hasTag()||out.getCount()>62)){n.status="熔核出口已满";return true;}
        int take=Math.min(4500-paid,Math.min(150,n.mana));
        if(take>0&&n.spend(take)){paid+=take;t.putInt("MonsterWork",paid);t.putLong("LastStroke",l.getGameTime());}
        n.status="魔物新产 "+stored+"/1500 · 工序 "+paid+"/4500 M";
        if(stored>=1500&&paid>=4500){
            n.inventory.getItem(0).shrink(1);n.inventory.getItem(1).shrink(1);
            if(out.isEmpty())n.inventory.setItem(4,new ItemStack(item("fiend_core"),2));else out.grow(2);
            t.remove("MonsterFresh");t.remove("MonsterWork");n.status="魔物熔核 ×2";
        }
        n.setChanged();return true;
    }
    static RouteNodeEntity find(ServerLevel l,BlockPos pos,RouteKind k,UUID owner){
        if(l.hasChunkAt(pos)&&l.getBlockEntity(pos) instanceof RouteNodeEntity n&&n.kind()==k&&n.mayUseOwner(owner))return n;
        return null;
    }
    static RouteNodeEntity junction(ServerLevel l,RouteNodeEntity n){
        for(var dir:Direction.values()){
            var j=find(l,n.getBlockPos().relative(dir),RouteKind.ROOT_JUNCTION,n.owner);
            if(j!=null)return j;
        }
        return null;
    }
    static boolean angle(BlockPos b,BlockPos a,BlockPos c){
        var u=Vec3.atLowerCornerOf(a.subtract(b));var v=Vec3.atLowerCornerOf(c.subtract(b));
        return u.normalize().dot(v.normalize())<=.500001;
    }
    static void meter(ServerPlayer p,RouteNodeEntity n,ItemStack tool){
        var l=p.serverLevel();if(!n.mayUse(p)||!ArcanaRealms.barren(l)){say(p,"仅在下界或末地绑定自己的地脉");return;}
        var tag=tool.getOrCreateTag();String dim=l.dimension().location().toString();
        if(n.kind()==RouteKind.WORLD_ROOT){
            tag.putLong("RootPos",n.getBlockPos().asLong());tag.putString("RootDim",dim);
            say(p,"已记录主锚 · 在64至96格处点选两座副锚，夹角至少60°");return;
        }
        var b=BlockPos.of(tag.getLong("RootPos"));var a=n.getBlockPos();
        if(!dim.equals(tag.getString("RootDim"))||b.distSqr(a)<4096||b.distSqr(a)>9216){say(p,"请在本界主锚64至96格内选址");return;}
        var root=find(l,b,RouteKind.WORLD_ROOT,p.getUUID());if(root==null){say(p,"主锚未加载或无权操作");return;}
        var t=root.getPersistentData();if(get(l).trials.containsKey(b)){say(p,"试炼中不可改线");return;}
        String slot=!t.contains("ArmA")||p.isShiftKeyDown()?"ArmA":"ArmB";
        if(slot.equals("ArmA"))t.remove("ArmB");
        else if(!angle(b,a,BlockPos.of(t.getLong("ArmA")))){say(p,"夹角不足60°");return;}
        t.putLong(slot,a.asLong());n.getPersistentData().putLong("ParentRoot",b.asLong());n.setChanged();root.setChanged();
        say(p,slot.equals("ArmA")?"第一座已配对 · 再选另一方向":"两座已配对 · 保持区块加载并等待蓄能");
    }
    static boolean ready(ServerLevel l,RouteNodeEntity n,boolean charge){
        var t=n.getPersistentData();var b=n.getBlockPos();var j=junction(l,n);
        if(j==null||!t.contains("ArmA")||!t.contains("ArmB"))return false;
        boolean full=true;
        for(String key:List.of("ArmA","ArmB")){
            var a=BlockPos.of(t.getLong(key));var m=find(l,a,RouteKind.ROOT_SATELLITE,n.owner);
            if(m==null||!m.getPersistentData().contains("ParentRoot")||m.getPersistentData().getLong("ParentRoot")!=b.asLong())return false;
            if(charge&&m.mana<12000)com.tnc.tnc.arcana.ArcanaEnergy.move(j,m,128);
            full&=m.mana>=12000;
        }
        return full;
    }
    static void start(ServerPlayer p,RouteNodeEntity n){
        var l=p.serverLevel();var d=get(l);var b=n.getBlockPos();
        if(!ArcanaRealms.barren(l)){say(p,"主世界无需复魔");return;}
        if(d.restored){say(p,"本界地脉已复苏");return;}
        var t=d.trials.get(b);
        if(!p.isShiftKeyDown()||!p.getMainHandItem().isEmpty()){
            say(p,t==null?n.status+" · 潜行空手右击启动":report(t));return;
        }
        if(t!=null){d.trials.remove(b);say(p,"试炼已撤回，恢复跨界供给");return;}
        if(!ArcanaRealms.prismPowered(l,b)||!ready(l,n,false)){say(p,"须在通电棱镜48格内，紧邻枢纽且两副锚各蓄满12000 M");return;}
        if(d.qualified&&b.equals(d.testSite)){say(p,"此锚已通过孤网试炼");return;}
        if(d.qualified&&d.testSite!=null&&!l.hasChunkAt(d.testSite)){say(p,"请先加载已验收的主锚 "+d.testSite.toShortString());return;}
        if(d.qualified&&d.testSite!=null&&l.hasChunkAt(d.testSite)&&l.getBlockEntity(d.testSite) instanceof RouteNodeEntity prev&&prev.kind()==RouteKind.WORLD_ROOT&&!prev.mayUse(p)){say(p,"本界已有通过验收的根锚，请与原建造者协作");return;}
        if(!d.trials.isEmpty()){say(p,"本界已有一处正在验收");return;}
        d.fields.put(b,l.getGameTime()+45);d.trials.put(b,new Trial(n.owner,l.getGameTime()));say(p,"跨界输入已隔离 · 连续180秒保持本地新产16 M/s");
    }
    static String report(Trial t){return "孤网 "+t.seconds+"/180 秒 · 当前 "+t.input+"/16 M";}
    boolean testing(){return !trials.isEmpty();}
    boolean light(BlockPos at){
        if(!qualified||restored||sunCharge<StarEngine.COST||!at.equals(testSite)||testing())return false;
        sunCharge-=StarEngine.COST;restored=true;trials.clear();fields.clear();setDirty();return true;
    }
    void announce(ServerLevel l){
        l.getServer().getPlayerList().broadcastSystemMessage(Component.literal("§6人造太阳升起 · "+(l.dimension()==Level.NETHER?"下界":"末地")+"地脉永久复苏"),false);
    }
    public static void tick(ServerLevel l){
        if(!ArcanaRealms.barren(l))return;
        var d=get(l);long now=l.getGameTime();
        if(now%20==0){
            for(var player:l.players()){
                if(d.sunCharge>=StarEngine.COST||d.restored)RouteProgress.award(player,"realm/charged");
                if(d.qualified){RouteProgress.award(player,"realm/proof");RouteProgress.award(player,"realm/field");}
                if(d.restored)RouteProgress.award(player,"realm/bloom");
                if(d.restored)RouteProgress.award(player,l.dimension()==Level.NETHER?"realm/nether":"realm/end");
                if(both(l))RouteProgress.award(player,"realm/world");
            }
            d.fields.values().removeIf(v->v<=now);
            for(var b:RouteNetwork.positions(l)){
                if(!l.hasChunkAt(b)||!(l.getBlockEntity(b) instanceof RouteNodeEntity n)||n.kind()!=RouteKind.WORLD_ROOT||!n.mayUseOwner(n.owner))continue;
                if(d.restored){n.status="世界已复苏";continue;}
                if(d.trials.containsKey(b))continue;
                if(ArcanaRealms.prismPowered(l,b)&&ready(l,n,true)){
                    d.fields.put(b,now+25);n.status="复苏地脉 · 128格";
                    RouteProgress.awardOwner(l,n.owner,"realm/field");
                }else n.status="等待绿洲、枢纽与两座满能副锚";
            }
        }
        for(var b:List.copyOf(d.trials.keySet())){
            var trial=d.trials.get(b);if(now<trial.next)continue;
            var n=find(l,b,RouteKind.WORLD_ROOT,trial.owner);var owner=l.getServer().getPlayerList().getPlayer(trial.owner);
            if(n==null||!ready(l,n,false)||trial.input<16){
                d.trials.remove(b);if(owner!=null)say(owner,"孤网中断 · 检查加载范围与本地产量 · 可免费重试");continue;
            }
            trial.seconds++;trial.next=now+20;trial.input=0;
            d.fields.put(b,now+25);n.status=report(trial);
            if(owner!=null&&trial.seconds%10==0)say(owner,n.status);
            if(trial.seconds>=180){
                d.qualified=true;d.testSite=b;d.setDirty();d.trials.clear();RouteProgress.awardOwner(l,n.owner,"realm/proof");
                l.getServer().getPlayerList().broadcastSystemMessage(Component.literal("§b"+(l.dimension()==Level.NETHER?"下界":"末地")+"孤网试炼通过 · 现可在这座主锚上方点燃人造太阳"),false);
            }
        }
    }
    static void say(ServerPlayer p,String text){p.displayClientMessage(Component.literal(text),true);}
}
