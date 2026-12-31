package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.*;
import static com.tnc.tnc.arcana.BloomBreed.*;
import static com.tnc.tnc.arcana.BloomPower.*;
import static com.tnc.tnc.arcana.BloomTrial.*;
import static com.tnc.tnc.arcana.GardenCombat.*;

public final class BloomMortar {
    private BloomMortar(){}
    public record Key(boolean trial){}
    public record Frame(int id,Vec3 base,Vec3 goal,boolean high,int flight,int shots,int remaining){}
    static void register(){
        NET.messageBuilder(Key.class,7,NetworkDirection.PLAY_TO_SERVER)
            .encoder((m,b)->b.writeBoolean(m.trial)).decoder(b->new Key(b.readBoolean()))
            .consumerMainThread((m,c)->{
                var p=c.get().getSender();if(p!=null)toggle(p,m.trial);c.get().setPacketHandled(true);
            }).add();
        NET.messageBuilder(Frame.class,8,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->{
                b.writeInt(m.id);b.writeDouble(m.base.x);b.writeDouble(m.base.y);b.writeDouble(m.base.z);
                b.writeDouble(m.goal.x);b.writeDouble(m.goal.y);b.writeDouble(m.goal.z);
                b.writeBoolean(m.high);b.writeInt(m.flight);b.writeInt(m.shots);b.writeInt(m.remaining);
            }).decoder(b->new Frame(b.readInt(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),
                new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readBoolean(),b.readInt(),b.readInt(),b.readInt()))
            .consumerMainThread((m,c)->{com.tnc.tnc.arcana.client.BloomRootView.receive(m);c.get().setPacketHandled(true);}).add();
    }
    public static void request(boolean trial){NET.sendToServer(new Key(trial));}
    private static final Map<ServerPlayer,Pod> pods=new WeakHashMap<>();
    private static final Map<ServerPlayer,Integer> debounce=new WeakHashMap<>();
    private static class Pod {
        final UUID id;final BlockPos site;final ServerLevel level;final Vec3 base;
        int age,shots,ready,flight=-1;UUID aiming;
        BloomArc arc;
        Pod(ServerPlayer p,UUID id,BlockPos site){
            this.id=id;this.site=site;level=p.serverLevel();base=Vec3.atBottomCenterOf(site);
            arc=new BloomArc(base,base.add(0,1,-6),false);
        }
        void sync(ServerPlayer p,boolean clear){
            NET.send(PacketDistributor.NEAR.with(()->new PacketDistributor.TargetPoint(base.x,base.y,base.z,56,level.dimension())),
                new Frame(p.getId(),base,arc.target(),arc.high(),flight,shots,clear?0:400-age));
        }
    }
    static boolean deployed(ServerPlayer p,ItemStack s){
        var pod=pods.get(p);
        return pod!=null&&s.hasTag()&&s.getTag().hasUUID("PlantID")&&pod.id.equals(s.getTag().getUUID("PlantID"));
    }
    static boolean fit(ServerPlayer p,BlockPos pos){
        var l=p.serverLevel();
        if(!BloomVat.allowed(l,pos.below(),p)||!l.getBlockState(pos.below()).isFaceSturdy(l,pos.below(),Direction.UP))return false;
        for(int i=0;i<2;i++){
            var q=pos.above(i);
            if(!BloomVat.allowed(l,q,p)||!l.isEmptyBlock(q))return false;
        }
        return true;
    }
    static boolean able(ServerPlayer p){
        return p.isAlive()&&!p.isSpectator()&&!p.isRemoved()&&!com.tnc.tnc.combat.DownedCombat.isDowned(p);
    }
    static boolean unique(ServerPlayer p,UUID id){
        int count=0;
        for(var s:p.getInventory().items)
            if(s.hasTag()&&s.getTag().hasUUID("PlantID")&&id.equals(s.getTag().getUUID("PlantID"))){
                if(kind(s)!=41||!owned(p,s))return false;
                count++;
            }
        return count==1;
    }
    private static void toggle(ServerPlayer p,boolean trial){
        if(!able(p)||p.isUsingItem()||debounce.getOrDefault(p,-1)>p.tickCount)return;
        debounce.put(p,p.tickCount+6);
        if(trial){BloomCrown.begin(p);return;}
        if(BloomCrown.runs.containsKey(p)&&!pods.containsKey(p)){message(p,"试炼中不能部署");return;}
        if(pods.containsKey(p)){close(p,"已收回");return;}
        var s=p.getMainHandItem();
        if(kind(s)!=41||!owned(p,s)){message(p,"§e主手持本人钩索豆荚 · 潜行按键开启终花试炼");return;}
        int left=book(p).getInt("PodReady")-clock(p);
        if(left>0){message(p,"根系恢复 "+((left+19)/20)+" 秒");return;}
        if(p.getCooldowns().isOnCooldown(s.getItem())||cycle(p).link.index>=0){message(p,"请等射击或嫁接结束");return;}
        var hit=p.pick(5,0,false);
        if(!(hit instanceof BlockHitResult b)||hit.getType()!=HitResult.Type.BLOCK||b.getDirection()!=Direction.UP){
            message(p,"瞄准 5 格内地面顶面");return;
        }
        var q=b.getBlockPos().above();
        if(!fit(p,q)||!p.mayUseItemAt(q,Direction.UP,s)||pods.values().stream().anyMatch(x->x.level==p.level()&&x.site.distSqr(q)<4)){
            message(p,"需要可建造的坚固地面、两格净空和炮位间距");return;
        }
        if(charge(p)<18){message(p,"部署需要 18 共鸣");return;}
        UUID id=stamp(p,s).getTag().getUUID("PlantID");
        if(!unique(p,id)){message(p,"无法确认唯一原株");return;}
        var pod=new Pod(p,id,q);
        pods.put(p,pod);add(p,-18);pod.sync(p,false);
        book(p).putInt("PodReady",clock(p)+160);
        sound(p,pod.base,SoundEvents.AZALEA_LEAVES_PLACE,1,.72f);
        message(p,"§a荆棘迫击炮已扎根 · 可换主手 · 再按收回");
    }
    static void close(ServerPlayer p,String why){
        var z=pods.remove(p);if(z==null)return;
        book(p).putInt("PodReady",clock(p)+160);
        z.sync(p,true);message(p,"荆棘迫击炮 · "+why);
    }
    private static boolean clear(ServerPlayer p,Vec3 a,Vec3 b){
        var l=p.serverLevel();
        if(!l.hasChunkAt(BlockPos.containing(a))||!l.hasChunkAt(BlockPos.containing(b)))return false;
        BlockPos x=BlockPos.containing(a),y=BlockPos.containing(b);
        if(!l.hasChunkAt(new BlockPos(x.getX(),x.getY(),y.getZ()))||!l.hasChunkAt(new BlockPos(y.getX(),x.getY(),x.getZ())))return false;
        return l.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
    }
    static boolean sameDomain(ServerPlayer p,BlockPos site,BlockPos dest){
        if(!BloomVat.allowed(p.level(),dest,p))return false;
        var a=com.tnc.tnc.home.HousingService.ownedAt(p.serverLevel(),site);
        var b=com.tnc.tnc.home.HousingService.ownedAt(p.serverLevel(),dest);
        return Objects.equals(a,b);
    }
    static boolean regular(ServerPlayer p,Monster m){
        return !m.isNoAi()&&!m.isLeashed()&&!m.isPassenger()&&!m.isVehicle()&&!m.isAlliedTo(p)
            &&!m.getPersistentData().contains("CagePos")&&(!(m instanceof NeutralMob)||m.getTarget()==p)
            &&!m.getClass().getName().startsWith("com.tnc.tnc.boss.")&&!boss(m)&&!m.getType().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
            net.minecraft.resources.ResourceLocation.parse("forge:bosses")))&&!(m instanceof OwnableEntity)
            &&m.getControllingPassenger()==null&&enemy(p,m);
    }
    private static boolean safe(ServerPlayer p,BloomArc a){
        if(a.pitch()<.05||a.pitch()>1.35||!clear(p,a.pivot(),a.muzzle()))return false;
        for(int i=1;i<=a.duration();i++)if(!clear(p,a.at(i-1),a.at(i)))return false;
        return true;
    }
    private static BloomArc acquire(ServerPlayer p,Pod z){
        var from=z.arc.pivot();
        var list=z.level.getEntitiesOfClass(Monster.class,new AABB(z.base,z.base).inflate(14,7,14),
            m->m.distanceToSqr(z.base)>=16&&m.distanceToSqr(z.base)<=196&&regular(p,m)&&sameDomain(p,z.site,m.blockPosition()));
        list.sort(Comparator.comparingDouble(m->m.distanceToSqr(z.base)));
        for(int i=0;i<Math.min(4,list.size());i++){
            var goal=list.get(i).getBoundingBox().getCenter();
            if(!clear(p,from,goal))continue;
            for(boolean high:new boolean[]{false,true}){
                var a=new BloomArc(z.base,goal,high);
                if(safe(p,a)){z.aiming=list.get(i).getUUID();return a;}
            }
        }
        return null;
    }
    static String status(ServerPlayer p){
        var z=pods.get(p);
        if(z==null)return "";
        return "\n§a绯荆花炮 · "+(8-z.shots)+" 发 · "+((419-z.age)/20)+"s"+(z.shots%3==2?" · 金棘就绪":"");
    }
    static boolean artillery;
    private static void land(ServerPlayer p,Pod z){
        Vec3 q=z.arc.target();
        if(!sameDomain(p,z.site,BlockPos.containing(q))||!clear(p,z.arc.pivot(),q))return;
        boolean hook=z.shots%3==0;
        fx(p,q,hook?ParticleTypes.WAX_ON:ParticleTypes.COMPOSTER,18,.44);
        pulse(p,q,2,16,hook?ParticleTypes.CRIT:ParticleTypes.HAPPY_VILLAGER);
        sound(p,q,SoundEvents.SLIME_BLOCK_HIT,.75f,.76f);
        int count=0;
        if(hook)for(int i=0;i<6;i++){
            double angle=i*Math.PI/3;
            for(int step=0;step<4;step++){
                double r=1.35-step*.28;
                fx(p,q.add(r*Math.cos(angle),-.45+.24*step,r*Math.sin(angle)),ParticleTypes.WAX_ON,1,.02);
            }
        }
        for(var m:z.level.getEntitiesOfClass(Monster.class,new AABB(q,q).inflate(2),x->regular(p,x))){
            var v=m.getBoundingBox().getCenter();
            if(!sameDomain(p,z.site,m.blockPosition())||v.distanceToSqr(q)>4||!clear(p,q,v)||!clear(p,z.arc.pivot(),v))continue;
            artillery=true;
            try{
                if(!m.hurt(p.damageSources().indirectMagic(p,p),5))continue;
            }finally{artillery=false;}
            if(hook){
                slow(m,16,2);
                var push=q.subtract(v).multiply(.45,0,.45);m.push(push.x,.13,push.z);
            }
            if(++count==3)break;
        }
    }
    static void tick(ServerPlayer p){
        BloomCrown.tick(p);
        Pod z=pods.get(p);if(z==null)return;
        if(!able(p)||p.level()!=z.level||p.distanceToSqr(z.base)>576||!fit(p,z.site)||!unique(p,z.id)){
            close(p,"原株、距离或炮位失效");return;
        }
        z.age++;
        if(z.flight>=0){
            var a=z.arc;
            if(!clear(p,a.at(z.flight),a.at(z.flight+1)))z.flight=-1;
            else if(++z.flight>=a.duration()){land(p,z);z.flight=-1;}
            if(z.flight<0)z.sync(p,false);
        }
        if(z.age>=400||z.shots>=8&&z.flight<0){close(p,"本轮结束");return;}
        if(z.aiming!=null&&z.age%10==5){
            var target=z.level.getEntity(z.aiming);z.aiming=null;
            if(target instanceof Monster m&&regular(p,m)&&sameDomain(p,z.site,m.blockPosition())&&m.distanceToSqr(z.base)>=16&&m.distanceToSqr(z.base)<=196
               &&clear(p,z.arc.pivot(),m.getBoundingBox().getCenter())&&safe(p,z.arc)){
                if(charge(p)<2){close(p,"共鸣耗尽");return;}
                z.flight=0;z.shots++;z.ready=z.age+45;add(p,-2);
                fx(p,z.arc.pivot().add(z.arc.axis().scale(18./16)),z.shots%3==0?ParticleTypes.WAX_ON:ParticleTypes.COMPOSTER,9,.12);
                sound(p,z.base,SoundEvents.BAMBOO_BREAK,.9f,.55f);
            }
            z.sync(p,false);
        }
        if(z.age%10!=0)return;
        if(z.flight<0&&z.age>=z.ready&&z.age<=370){
            var arc=acquire(p,z);
            if(arc!=null){
                z.arc=arc;
                if(z.shots%3==2)pulse(p,arc.target(),1.55,12,ParticleTypes.WAX_ON);
            }
        }
        z.sync(p,false);
    }
}
